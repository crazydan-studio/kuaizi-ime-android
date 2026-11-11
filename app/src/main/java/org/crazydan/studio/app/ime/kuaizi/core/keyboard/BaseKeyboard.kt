/*
 * 筷字输入法 - 高效编辑需要又好又快的输入法
 * Copyright (C) 2025 Crazydan Studio <https://studio.crazydan.org>
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with this program.
 * If not, see <https://www.gnu.org/licenses/lgpl-3.0.en.html#license-text>.
 */

package org.crazydan.studio.app.ime.kuaizi.core.keyboard

import org.crazydan.studio.app.ime.kuaizi.common.Motion
import org.crazydan.studio.app.ime.kuaizi.common.log.Logger
import org.crazydan.studio.app.ime.kuaizi.common.widget.EditorAction
import org.crazydan.studio.app.ime.kuaizi.core.Input
import org.crazydan.studio.app.ime.kuaizi.core.InputList
import org.crazydan.studio.app.ime.kuaizi.core.Key
import org.crazydan.studio.app.ime.kuaizi.core.Keyboard
import org.crazydan.studio.app.ime.kuaizi.core.KeyboardContext
import org.crazydan.studio.app.ime.kuaizi.core.input.CharInput
import org.crazydan.studio.app.ime.kuaizi.core.input.GapInput
import org.crazydan.studio.app.ime.kuaizi.core.input.InputWord
import org.crazydan.studio.app.ime.kuaizi.core.input.MathExprInput
import org.crazydan.studio.app.ime.kuaizi.core.input.completion.InputCompletion
import org.crazydan.studio.app.ime.kuaizi.core.input.completion.InputCompletions
import org.crazydan.studio.app.ime.kuaizi.core.input.word.PinyinWord
import org.crazydan.studio.app.ime.kuaizi.core.key.CharKey
import org.crazydan.studio.app.ime.kuaizi.core.key.CtrlKey
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsg
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgType
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserKeyMsg
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserKeyMsgType
import org.crazydan.studio.app.ime.kuaizi.core.msg.input.EditorCursorMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.input.EditorEditMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.input.InputAudioPlayMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.input.InputCharsInputMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.input.InputCharsInputPopupShowMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.input.InputListCommitMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.input.InputListPairSymbolCommitMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.input.KeyboardHandModeSwitchMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.input.KeyboardStateChangeMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.input.KeyboardSwitchMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.user.UserLongPressTickMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.user.UserSingleTapMsgData
import org.crazydan.studio.app.ime.kuaizi.dict.UserInputData
import org.crazydan.studio.app.ime.kuaizi.dict.UserInputDataDict
import java.util.function.BiConsumer
import java.util.function.BiFunction
import java.util.function.Consumer

/**
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-06-28
 */
abstract class BaseKeyboard : Keyboard {
    protected val log: Logger = Logger.getLogger(javaClass)

    @JvmField
    protected var state: State = State(State.Type.InputChars_Input_Wait_Doing)

    /** 获取键盘初始状态，即，[待输入状态][State.Type.InputChars_Input_Wait_Doing] */
    protected fun getInitState(): State {
        return if (this.state.type == State.Type.InputChars_Input_Wait_Doing) {
            createInitState()
        } else {
            State(State.Type.InputChars_Input_Wait_Doing, this.state)
        }
    }

    protected open fun createInitState(): State {
        return State(State.Type.InputChars_Input_Wait_Doing)
    }

    override fun start(context: KeyboardContext) {
    }

    override fun reset(context: KeyboardContext) {
        if (isMaster()) {
            change_State_to_Init(context)
        }
        // 对于非主键盘，复位的结果便是重启
        else {
            start(context)
        }
    }

    override fun stop(context: KeyboardContext) {
    }

    protected fun createKeyTableConfig(context: KeyboardContext): KeyTableConfig {
        return KeyTableConfig(context)
    }

    // ====================== Start: 对 InputMsg 的处理 ======================

    override fun onMsg(context: KeyboardContext, msg: InputMsg) {
        when (msg.type) {
            InputMsgType.Input_Choose_Doing -> {
                choose_InputList_Input(context, msg.data<InputMsgData>().input!!)
            }
            InputMsgType.InputList_Clean_Done -> {
                play_SingleTick_InputAudio(context)

                change_State_to_Init(context)
            }
            InputMsgType.InputList_Cleaned_Cancel_Done -> {
                play_SingleTick_InputAudio(context)

                val inputList = context.inputList!!
                // 重新选中清空输入列表前的已选中输入，且对于 Gap 待输入不做确认
                val input = inputList.getSelected()
                choose_InputList_Input(context, input, false)
            }
            else -> {}
        }
    }

    // ====================== End: 对 InputMsg 的处理 ======================

    // ======================== Start: 对 UserKeyMsg 的通用处理 ========================

    /**
     * 尝试对 [UserKeyMsg] 做处理
     * <p/>
     * 注意，对于已禁用的按键一般不在该方法内处理，直接返回 false
     *
     * @return 若返回 true，则表示消息已处理，否则，返回 false
     */
    protected open fun try_On_Common_UserKey_Msg(context: KeyboardContext, msg: UserKeyMsg): Boolean {
        val key = context.key
        if (key == null) {
            return true
        }

        // Note: NoOp 控制按键上的消息不能忽略，滑屏输入和翻页等状态下会涉及该类控制按键的消息处理
        if (key is CtrlKey
            && try_On_Common_CtrlKey_Msg(context, msg)
        ) {
            return true
        }

        return try_On_UserKey_Msg_Over_XPad(context, msg)
    }

    /**
     * 是否禁用在 [Commit_InputList][CtrlKey.Type.Commit_InputList] 按键上的消息
     * <p/>
     * 一般用于禁止切换到 [InputList_Commit_Option][Keyboard.Type.InputList_Commit_Option] 键盘上，
     * 忽略 [LongPress_Key_Start][UserKeyMsgType.LongPress_Key_Start] 消息即可
     */
    protected open fun disable_Msg_On_CtrlKey_Commit_InputList(msg: UserKeyMsg): Boolean {
        return false
    }

    /** 尝试处理控制按键消息：已禁用的不做处理 */
    protected open fun try_On_Common_CtrlKey_Msg(context: KeyboardContext, msg: UserKeyMsg): Boolean {
        val key: CtrlKey = context.key()
        if (key.disabled) {
            return false
        }

        if (key.type == CtrlKey.Type.Commit_InputList
            && disable_Msg_On_CtrlKey_Commit_InputList(msg)
        ) {
            return true
        }

        when (msg.type) {
            UserKeyMsgType.LongPress_Key_Tick -> {
                when (key.type) {
                    CtrlKey.Type.Backspace,
                    CtrlKey.Type.Space,
                    CtrlKey.Type.Enter -> {
                        return try_On_LongPress_Tick_as_SingleTap_Msg<Boolean>(context, msg) { ctx, m ->
                            try_On_Common_CtrlKey_Msg(ctx, m)
                        }
                    }
                    else -> {}
                }
            }
            UserKeyMsgType.LongPress_Key_Start -> {
                when (key.type) {
                    // 长按提交按键，均进入提交选项键盘
                    CtrlKey.Type.Commit_InputList -> {
                        play_DoubleTick_InputAudio(context)

                        switch_Keyboard_To(context, Keyboard.Type.InputList_Commit_Option)
                        return true
                    }
                    else -> {}
                }
            }
            UserKeyMsgType.SingleTap_Key -> {
                if (try_On_Common_CtrlKey_for_SingleTap_Msg(context, msg)) {
                    return true
                }
            }
            else -> {}
        }

        return false
    }

    /** 处理控制按键上的 [SingleTap_Key][UserKeyMsgType.SingleTap_Key] 消息 */
    protected fun try_On_Common_CtrlKey_for_SingleTap_Msg(context: KeyboardContext, msg: UserKeyMsg): Boolean {
        val key: CtrlKey = context.key()

        when (key.type) {
            // Note：在任意子键盘中提交输入，都需直接回到初始键盘
            CtrlKey.Type.Commit_InputList -> {
                play_SingleTick_InputAudio(context)
                commit_InputList_and_Goto_Init_State(context)
                return true
            }
            CtrlKey.Type.DropInput -> {
                play_SingleTick_InputAudio(context)
                delete_InputList_Selected(context)

                change_State_to_Init(context)
                return true
            }
            CtrlKey.Type.RevokeInput -> {
                play_SingleTick_InputAudio(context)
                revoke_Committed_InputList(context)
                return true
            }
            CtrlKey.Type.Backspace -> {
                play_SingleTick_InputAudio(context)

                backspace_InputList_or_Editor(context)
                return true
            }
            CtrlKey.Type.Space, CtrlKey.Type.Enter -> {
                play_SingleTick_InputAudio(context)
                show_InputChars_Input_Popup(context)

                confirm_InputList_Input_Enter_or_Space(context)
                return true
            }
            CtrlKey.Type.Exit -> {
                play_SingleTick_InputAudio(context)
                exit_Keyboard(context)
                return true
            }
            CtrlKey.Type.Switch_HandMode -> {
                play_SingleTick_InputAudio(context)
                switch_HandMode(context)
                return true
            }
            CtrlKey.Type.Switch_Keyboard -> {
                play_SingleTick_InputAudio(context)

                val option: CtrlKey.Option<Keyboard.Type> = key.option()
                switch_Keyboard_To(context, option.value)
                return true
            }
            else -> {}
        }

        return false
    }

    /**
     * 将 [LongPress_Key_Tick][UserKeyMsgType.LongPress_Key_Tick] 转换为 [SingleTap_Key][UserKeyMsgType.SingleTap_Key] 消息后再做处理
     * <p/>
     * 也就是将长按 tick 视为连续单击
     */
    protected fun <T> try_On_LongPress_Tick_as_SingleTap_Msg(
        context: KeyboardContext, msg: UserKeyMsg, c: BiFunction<KeyboardContext, UserKeyMsg, T>
    ): T {
        val msgData: UserLongPressTickMsgData = msg.data()
        val newMsgData = UserSingleTapMsgData(msgData.key, msgData.at, 0)
        val newMsg = UserKeyMsg.build { b -> b.type(UserKeyMsgType.SingleTap_Key).data(newMsgData) }

        return c.apply(context, newMsg)
    }

    /** @see #try_On_LongPress_Tick_as_SingleTap_Msg */
    protected fun try_On_LongPress_Tick_as_SingleTap_Msg(
        context: KeyboardContext, msg: UserKeyMsg, c: BiConsumer<KeyboardContext, UserKeyMsg>
    ) {
        try_On_LongPress_Tick_as_SingleTap_Msg(context, msg) { ctx, m ->
            c.accept(ctx, m)
            null
        }
    }

    /** 在 X 型输入中的非控制按键或已禁用的按键不做处理 */
    private fun try_On_UserKey_Msg_Over_XPad(context: KeyboardContext, msg: UserKeyMsg): Boolean {
        val key = context.key
        if (!context.xInputPadEnabled || key !is CtrlKey || key.disabled) {
            return false
        }

        when (msg.type) {
            UserKeyMsgType.Press_Key_Stop -> {
                if (CtrlKey.Type.XPad_Simulation_Terminated.match(key)) {
                    fire_InputMsg(context, InputMsgType.Keyboard_XPad_Simulation_Terminated, InputMsgData())
                    return true
                }
            }
            UserKeyMsgType.FingerMoving -> {
                // 播放输入分区激活和待输入按键切换的提示音
                when ((key as CtrlKey).type) {
                    CtrlKey.Type.XPad_Active_Block -> {
                        play_PingTick_InputAudio(context)
                        return true
                    }
                    CtrlKey.Type.XPad_Char_Key -> {
                        play_ClockTick_InputAudio(context)
                        return true
                    }
                    else -> {}
                }
            }
            else -> {}
        }

        return false
    }

    // ======================== End: 对 UserKeyMsg 的通用处理 ========================

    // ======================== Start: 编辑器处理逻辑 ========================

    /** 对目标编辑器做粘贴、复制等操作 */
    protected fun do_Editor_Editing(context: KeyboardContext, action: EditorAction) {
        val data: InputMsgData = EditorEditMsgData(action)

        fire_InputMsg(context, InputMsgType.Editor_Edit_Doing, data)
    }

    /** 对目标编辑器做光标移动操作 */
    protected fun do_Editor_Cursor_Moving(context: KeyboardContext, anchor: Motion) {
        val key = context.key
        val data: InputMsgData = EditorCursorMsgData(key, anchor)

        fire_InputMsg(context, InputMsgType.Editor_Cursor_Move_Doing, data)
    }

    /** 对目标编辑器做内容选择操作 */
    protected fun do_Editor_Range_Selecting(context: KeyboardContext, anchor: Motion) {
        val key = context.key
        val data: InputMsgData = EditorCursorMsgData(key, anchor)

        fire_InputMsg(context, InputMsgType.Editor_Range_Select_Doing, data)
    }

    // ======================== End: 编辑器处理逻辑 ========================

    // ======================== Start: 单字符输入 ========================

    /**
     * 单字符输入处理
     * <p/>
     * 对于有替代字符的按键，根据连续点击次数确定替代字符并替换前序按键字符
     */
    protected fun start_Single_CharKey_Inputting(
        context: KeyboardContext, data: UserSingleTapMsgData, directInputting: Boolean
    ) {
        play_SingleTick_InputAudio(context)
        show_InputChars_Input_Popup(context)

        val key: CharKey = context.key()
        if (key.hasReplacement() && data.tick > 0) {
            do_Single_CharKey_Replacement_Inputting(context, data.tick, directInputting)
        } else {
            do_Single_CharKey_Inputting(context, directInputting)
        }
    }

    /** 单一字符按键输入 */
    protected fun do_Single_CharKey_Inputting(context: KeyboardContext, directInputting: Boolean) {
        if (directInputting) {
            commit_InputList_with_SingleKey_Only(context, false)
            return
        }

        val key: CharKey = context.key()
        val inputList = context.inputList!!

        // Note: 此处不涉及配对符号的输入，故始终清空配对符号的绑定
        inputList.clearPairOnSelected()

        when (key.type) {
            // 若为标点、表情符号，则直接确认输入，不支持连续输入其他字符
            CharKey.Type.Emoji, CharKey.Type.Symbol -> {
                do_Single_CharKey_Replace_or_NewPending_Inputting(context)
            }
            // 字母、数字可连续输入
            CharKey.Type.Number, CharKey.Type.Alphabet -> {
                var pending = inputList.getPending()
                // Note：非拉丁字符输入不可连续输入，直接对其做替换
                if (!CharInput.isLatin(pending)) {
                    pending = inputList.newCharPending()
                }
                (pending as CharInput).appendKey(key)

                fire_InputChars_Input_Doing_in_TapMode(context, pending)
                do_InputList_Pending_Completion_Creating(context)
            }
            else -> {}
        }
    }

    /** 处理单字符按键的 替换输入 */
    protected fun do_Single_CharKey_Replacement_Inputting(
        context: KeyboardContext, replacementIndex: Int, directInputting: Boolean
    ) {
        if (directInputting) {
            do_Single_CharKey_Replacement_Committing(context, replacementIndex)
            return
        }

        val key: CharKey = context.key()
        val inputList = context.inputList!!

        var input: CharInput? = inputList.getCharPending()
        if (CharKey.Type.Symbol.match(key)) {
            // Note：标点符号是独立输入，故，需替换当前位置的前一个标点符号输入（当前输入必然为 Gap）
            input = inputList.getInputBeforeSelected() as CharInput?

            // 对输入列表为空时的标点符号直输输入进行替换
            if (input == null) {
                do_Single_CharKey_Replacement_Committing(context, replacementIndex)
                return
            }
        }

        val lastKey = input!!.getLastKey()
        if (!key.canReplaceTheKey(lastKey)) {
            // 转为单字符输入
            do_Single_CharKey_Inputting(context, false)
            return
        }

        val lastCharKey = lastKey as CharKey
        // Note: 在 Input 中的按键可能不携带 replacement 信息，只能通过当前按键做判断
        val newKeyText = key.nextReplacement(lastCharKey.value!!)
        val newKey = key.createReplacementKey(newKeyText)

        input.replaceLatestKey(lastCharKey, newKey)

        var newContext = context.copy { b -> b.key(newKey) }

        show_InputChars_Input_Popup(newContext)

        fire_InputChars_Input_Doing_in_TapMode(newContext, input)
        do_InputList_Pending_Completion_Creating(newContext)
    }

    /** 提交单字符按键的替换输入：对编辑框内的输入字符做输入替换 */
    protected fun do_Single_CharKey_Replacement_Committing(context: KeyboardContext, replacementIndex: Int) {
        val key: CharKey = context.key()
        val newKey = key.createReplacementKey(replacementIndex)

        val newContext = context.copy { b -> b.key(newKey) }

        show_InputChars_Input_Popup(newContext)
        commit_InputList_with_SingleKey_Only(newContext, true)
    }

    /**
     * 当前输入做单一字符替换，或者在新的待输入中录入该单一字符
     * <p/>
     * 主要针对符号和表情输入，在当前输入为 Gap 时，先提交其待输入，
     * 再在新的待输入中录入当前按键，而对于已存在的输入，则直接将其替换为当前按键
     */
    protected fun do_Single_CharKey_Replace_or_NewPending_Inputting(context: KeyboardContext) {
        confirm_or_New_InputList_Pending(context)

        confirm_InputList_Input_with_SingleKey_Only(context)
    }

    // ======================== End: 单字符输入 ========================

    // ======================== Start: 输入补全 ========================

    /** 查找以指定 text 开头的最靠前的 top 个拉丁文 */
    protected open fun getTopBestMatchedLatins(context: KeyboardContext, text: String): List<String> {
        return emptyList()
    }

    /** 更新待输入的输入补全 */
    protected open fun do_InputList_Pending_Completion_Creating(context: KeyboardContext) {
        val inputList = context.inputList!!

        val pending = inputList.getCharPending()
        if (Input.isEmpty(pending) || !CharInput.isLatin(pending)) {
            return
        }

        val selected = inputList.getSelected()
        val completions = inputList.newLatinCompletions(selected)

        val text = pending.getText().toString()
        getTopBestMatchedLatins(context, text).forEach { latin ->
            // Note: 对于拉丁文输入的补全，采用逐个字符构建，
            // 以支持在应用补全后，仍然可以从输入中逐个删除
            val keys = CharKey.from(latin)
            if (keys.isEmpty()) {
                return@forEach
            }

            val input = CharInput.from(keys)
            val completion = InputCompletion()
            completion.inputs.add(input)

            completions.add(completion)
        }

        fire_Input_Completion_Create_Done(context)
    }

    // ======================== End: 输入补全 ========================

    // ======================== Start: 操作输入列表 ========================

    /** 选中输入列表中的已选择输入，用于再次触发对输入的[选中处理][choose_InputList_Input] */
    protected fun choose_InputList_Selected_Input(context: KeyboardContext) {
        val inputList = context.inputList!!
        val selected = inputList.getSelected()

        choose_InputList_Input(context, selected)
    }

    /** @see #choose_InputList_Input */
    protected fun choose_InputList_Input(context: KeyboardContext, input: Input) {
        choose_InputList_Input(context, input, true)
    }

    /** 选中输入列表中的指定输入，一般切换到该输入所对应的 [Keyboard] 上 */
    protected fun choose_InputList_Input(context: KeyboardContext, input: Input, confirmGapPending: Boolean) {
        val inputList = context.inputList!!
        inputList.select(input)

        // Note：输入过程中操作和处理的都是 pending
        val pending = inputList.getPending()

        if (pending is MathExprInput) {
            switch_Keyboard_To(context, Keyboard.Type.Math)
        } //
        else if (CharInput.isEmoji(pending)) {
            switch_Keyboard_To(context, Keyboard.Type.Emoji)
        } //
        else if (CharInput.isSymbol(pending)) {
            switch_Keyboard_To(context, Keyboard.Type.Symbol)
        } //
        else if (CharInput.isPinyin(pending)) {
            switch_Keyboard_To(context, Keyboard.Type.Pinyin_Candidate)
        } //
        else {
            // 在选择输入时，对于新输入，需先确认其待输入
            if (confirmGapPending // Note: 在输入列表清空操作被取消后，需保持 Gap 待输入不变
                && input is GapInput
                && !Input.isEmpty(pending)
            ) {
                confirm_InputList_Pending(context)
            }
            change_State_to_Init(context)

            fire_Common_InputMsg(context, InputMsgType.Input_Choose_Done, input)
        }
    }

    /** 确认待输入，并触发 [InputChars_Input_Done][InputMsgType.InputChars_Input_Done] 消息 */
    protected fun confirm_InputList_Pending(context: KeyboardContext) {
        val inputList = context.inputList!!
        val pending = inputList.getPending()

        inputList.confirmPendingAndSelectNext()

        fire_InputChars_Input_Done(context, pending)
    }

    /**
     * 若当前为 Gap 输入或是已修改的输入，则先确认其待输入，再做新增，
     * 否则，则直接新建待输入以做替换输入
     */
    protected fun confirm_or_New_InputList_Pending(context: KeyboardContext) {
        val inputList = context.inputList!!

        // 先确认新增的或已修改的输入，再新增
        if (inputList.isGapSelected()
            || inputList.hasChangedPending()
        ) {
            inputList.confirmPendingAndSelectNext()
        }
        // 否则，直接对其做替换
        else {
            inputList.newCharPending()
        }
    }

    /** 仅[确认][confirm_InputList_Pending]只有唯一按键的输入 */
    protected fun confirm_InputList_Input_with_SingleKey_Only(context: KeyboardContext) {
        val key: Key = context.key()
        val inputList = context.inputList!!

        inputList.newCharPending().appendKey(key)

        confirm_InputList_Pending(context)
    }

    /**
     * 确认回车或空格的控制按键输入
     * <p/>
     * 若输入列表为空或[已被冻结][InputList.isFrozen]，
     * 则换行和空格均直接输入，否则，仅将空格附加到输入列表中
     */
    protected open fun confirm_InputList_Input_Enter_or_Space(context: KeyboardContext) {
        val key: CtrlKey = context.key()
        val inputList = context.inputList!!
        val isDirectInputting = inputList.isFrozen() || inputList.isEmpty()

        if (isDirectInputting) {
            when (key.type) {
                CtrlKey.Type.Enter, CtrlKey.Type.Space -> {
                    // Note：对于直输的回车和空格，不支持输入撤回
                    fire_InputList_Commit_Doing(context, key.value!!, null, false)
                }
                else -> {}
            }
        }
        // 输入列表不为空且按键为空格按键时，将其添加到输入列表中
        else if (CtrlKey.Type.Space.match(key)) {
            // Note：空格不替换当前输入
            inputList.confirmPendingAndSelectNext()

            confirm_InputList_Input_with_SingleKey_Only(context)
        }
    }

    /** 删除已选中的输入 */
    protected fun delete_InputList_Selected(context: KeyboardContext) {
        val inputList = context.inputList!!
        val input = inputList.getSelected()

        inputList.deleteSelected()

        after_InputList_Selected_Deleted(context)

        fire_Common_InputMsg(context, InputMsgType.Input_Selected_Delete_Done, input)
    }

    /**
     * [已选中输入已删除][delete_InputList_Selected]后的处理
     * <p/>
     * 可在该接口内做输入预测等，且不需要触发 [InputMsg] 消息，
     * 在该接口之后会触发 [Input_Selected_Delete_Done][InputMsgType.Input_Selected_Delete_Done] 消息
     */
    protected open fun after_InputList_Selected_Deleted(context: KeyboardContext) {}

    /** 删除待输入 */
    protected fun drop_InputList_Pending(context: KeyboardContext) {
        val inputList = context.inputList!!
        val pending = inputList.getPending()

        inputList.dropPending()

        fire_Common_InputMsg(context, InputMsgType.Input_Pending_Drop_Done, pending)
    }

    /**
     * [提交输入列表（可撤销）][commit_InputList]，
     * 并[进入初始状态][change_State_to_Init]
     */
    protected fun commit_InputList_and_Goto_Init_State(context: KeyboardContext) {
        val inputList = context.inputList!!
        // Note: 输入列表提交前，强制解除冻结，以确保输入列表可被重置并记录撤回状态数据
        inputList.freeze(false)

        // 在仅有唯一的配对输入时，采用配对输入方式提交，且不可被撤回
        if (inputList.hasOnlyOnePairInputs()) {
            commit_InputList(context, false, false, true)
        } else {
            commit_InputList(context, true, false)
        }

        change_State_to_Init(context)
    }

    /** 提交单一按键输入，且该提交不可被撤销 */
    protected fun commit_InputList_with_SingleKey_Only(context: KeyboardContext, needToBeReplaced: Boolean) {
        val key: Key = context.key()
        val inputList = context.inputList!!

        inputList.newCharPending().appendKey(key)

        commit_InputList(context, false, needToBeReplaced)
    }

    /** 提交输入列表 */
    protected fun commit_InputList(context: KeyboardContext, canBeRevoked: Boolean, needToBeReplaced: Boolean) {
        commit_InputList(context, canBeRevoked, needToBeReplaced, false)
    }

    /** 提交输入列表 */
    protected fun commit_InputList(
        context: KeyboardContext, canBeRevoked: Boolean, needToBeReplaced: Boolean, isPairSymbol: Boolean
    ) {
        val inputList = context.inputList!!
        inputList.confirmPending()

        if (inputList.isEmpty()) {
            return
        }

        before_Commit_InputList(context)

        if (isPairSymbol) {
            val left = inputList.getFirstCharInput()!!
            val right = inputList.getLastCharInput()!!

            fire_InputList_PairSymbol_Commit_Doing(context, left.getText(), right.getText())
        } else {
            var replacements: List<String>? = null
            if (needToBeReplaced) {
                val input = inputList.getLastCharInput()
                val key = input!!.getLastKey() as CharKey

                replacements = key.replacements
            }

            val text = inputList.getText()

            fire_InputList_Commit_Doing(context, text, replacements, canBeRevoked)
        }
    }

    /** 撤回输入列表，且状态保持不变 */
    protected fun revoke_Committed_InputList(context: KeyboardContext) {
        if (!context.hasRevokableInputsCommit) {
            return
        }

        fire_Common_InputMsg(context, InputMsgType.InputList_Committed_Revoke_Doing)

        after_Revoke_Committed_InputList(context)

        choose_InputList_Selected_Input(context)
    }

    /**
     * 回删输入列表中的输入或 目标编辑器 的内容
     * <p/>
     * 输入列表不为空且[未被冻结][InputList.isFrozen]时，
     * 在输入列表中做删除，否则，在 目标编辑器 做删除
     */
    protected fun backspace_InputList_or_Editor(context: KeyboardContext) {
        val inputList = context.inputList!!

        if (!inputList.isFrozen() && !inputList.isEmpty()) {
            show_InputChars_Input_Popup(context)

            do_InputList_Backspacing(context)
        } else {
            do_Editor_Backspacing(context)
        }
    }

    /** 回删 目标编辑器 的内容 */
    protected fun do_Editor_Backspacing(context: KeyboardContext) {
        do_Editor_Editing(context, EditorAction.backspace)
    }

    /** 在 [commit_InputList] 之前需要做的事情 */
    protected open fun before_Commit_InputList(context: KeyboardContext) {
        handle_UserInput_Data(context) { data ->
            val dict = context.dict!!.useUserInputDataDict()
            dict.save(data)
        }
    }

    /** 在 [revoke_Committed_InputList] 之后需要做的事情 */
    protected open fun after_Revoke_Committed_InputList(context: KeyboardContext) {
        handle_UserInput_Data(context) { data ->
            val dict = context.dict!!.useUserInputDataDict()
            dict.revokeSave(data)
        }
    }

    /** 回删输入列表中的输入内容 */
    protected open fun do_InputList_Backspacing(context: KeyboardContext) {
        val inputList = context.inputList!!
        inputList.deleteBackward()

        after_InputList_Backspacing(context)

        fire_InputChars_Input_Doing_in_TapMode(context, null)

        do_InputList_Pending_Completion_Creating(context)
    }

    /**
     * 回删输入列表的输入内容之后的操作
     * <p/>
     * 可在该接口内做输入预测等，且不需要触发 [InputMsg] 消息，
     * 在该接口之后会触发[输入消息][fire_InputChars_Input_Doing_in_TapMode]
     */
    protected open fun after_InputList_Backspacing(context: KeyboardContext) {}

    /**
     * 在未[禁用][KeyboardContext.userInputDataDisabled]对用户输入数据的保存的情况下，
     * 调用 <code>consumer</code> 对[用户输入数据][UserInputData]做处理
     */
    protected fun handle_UserInput_Data(context: KeyboardContext, consumer: Consumer<UserInputData>) {
        if (context.userInputDataDisabled) {
            return
        }

        val inputList = context.inputList!!

        val phrases = inputList.getPinyinPhraseWords()
        val emojis = inputList.getEmojis()
        val latins = inputList.getLatins()

        val data = UserInputData(phrases, emojis, latins)
        consumer.accept(data)
    }

    // ======================== End: 操作输入列表 ========================

    // ====================== Start: 触发 InputMsg 消息 ======================

    /** 触发 [InputMsg] 消息 */
    protected fun fire_InputMsg(context: KeyboardContext, msgType: InputMsgType, msgData: InputMsgData) {
        context.fireInputMsg(msgType, msgData)
    }

    protected fun fire_Common_InputMsg(context: KeyboardContext, msgType: InputMsgType) {
        fire_Common_InputMsg(context, msgType, null)
    }

    protected fun fire_Common_InputMsg(context: KeyboardContext, msgType: InputMsgType, input: Input?) {
        val key = context.key
        context.fireInputMsg(msgType, key, input)
    }

    /** 触发 [InputChars_Input_Doing][InputMsgType.InputChars_Input_Doing] 消息 */
    protected fun fire_InputChars_Input_Doing_in_TapMode(context: KeyboardContext, input: Input?) {
        fire_InputChars_Input_Doing(context, input, InputCharsInputMsgData.InputMode.tap)
    }

    /** 触发 [InputChars_Input_Doing][InputMsgType.InputChars_Input_Doing] 消息 */
    protected fun fire_InputChars_Input_Doing(
        context: KeyboardContext, input: Input?, inputMode: InputCharsInputMsgData.InputMode
    ) {
        val key = context.key
        val data: InputMsgData = InputCharsInputMsgData(key, input, inputMode)

        fire_InputMsg(context, InputMsgType.InputChars_Input_Doing, data)
    }

    /** 触发 [InputChars_Input_Done][InputMsgType.InputChars_Input_Done] 消息 */
    protected fun fire_InputChars_Input_Done(context: KeyboardContext, input: Input?) {
        val key = context.key
        val data: InputMsgData = InputCharsInputMsgData(key, input)

        fire_InputMsg(context, InputMsgType.InputChars_Input_Done, data)
    }

    /** 触发 [InputCompletion_Create_Done][InputMsgType.InputCompletion_Create_Done] 消息 */
    protected fun fire_Input_Completion_Create_Done(context: KeyboardContext) {
        fire_Common_InputMsg(context, InputMsgType.InputCompletion_Create_Done)
    }

    /** 触发 [InputList_Commit_Doing][InputMsgType.InputList_Commit_Doing] 消息 */
    protected fun fire_InputList_Commit_Doing(
        context: KeyboardContext, text: CharSequence, replacements: List<String>?, canBeRevoked: Boolean
    ) {
        val key = context.key
        val data: InputMsgData = InputListCommitMsgData(key, text, replacements, canBeRevoked)

        fire_InputMsg(context, InputMsgType.InputList_Commit_Doing, data)
    }

    /** 触发 [InputList_PairSymbol_Commit_Doing][InputMsgType.InputList_PairSymbol_Commit_Doing] 消息 */
    protected fun fire_InputList_PairSymbol_Commit_Doing(
        context: KeyboardContext, left: CharSequence, right: CharSequence
    ) {
        val data: InputMsgData = InputListPairSymbolCommitMsgData(left, right)

        fire_InputMsg(context, InputMsgType.InputList_PairSymbol_Commit_Doing, data)
    }

    /** 触发 [InputAudio_Play_Doing][InputMsgType.InputAudio_Play_Doing] 消息 */
    private fun fire_InputAudio_Play_Doing(context: KeyboardContext, audioType: InputAudioPlayMsgData.AudioType) {
        fire_InputAudio_Play_Doing(context, audioType, false)
    }

    private fun fire_InputAudio_Play_Doing(
        context: KeyboardContext, audioType: InputAudioPlayMsgData.AudioType, force: Boolean
    ) {
        val key = context.key
        if (!force
            && CtrlKey.Type.NoOp.match(key)
            && audioType != InputAudioPlayMsgData.AudioType.PageFlip
        ) {
            return
        }

        val data: InputMsgData = InputAudioPlayMsgData(key, audioType)
        fire_InputMsg(context, InputMsgType.InputAudio_Play_Doing, data)
    }

    // ====================== End: 触发 InputMsg 消息 ======================

    /** 状态回到[待输入状态][State.Type.InputChars_Input_Wait_Doing] */
    protected fun change_State_to_Init(context: KeyboardContext) {
        // Note: 仅主键盘才具备初始状态，而其余键盘的初始态就是回到切换前的主键盘
        if (isMaster()) {
            change_State_To(context, getInitState())
        } else {
            exit_Keyboard(context)
        }
    }

    protected fun change_State_To(context: KeyboardContext, state: State) {
        assert(state != null)

        this.state = state

        val key = context.key
        val data: InputMsgData = KeyboardStateChangeMsgData(key, state)
        fire_InputMsg(context, InputMsgType.Keyboard_State_Change_Done, data)
    }

    /**
     * 回到前序状态
     * <p/>
     * 若无前序状态，则回到初始状态
     */
    protected fun change_State_to_Previous(context: KeyboardContext) {
        var state = this.state
        var previous = state.previous

        // 跳过与当前状态的类型相同的前序状态
        while (previous != null && previous.type == state.type) {
            state = previous
            previous = state.previous
        }

        if (previous == null) {
            change_State_to_Init(context)
        } else {
            change_State_To(context, previous)
        }
    }

    /** 切换到先前的键盘，也就是从哪个键盘切过来的，就切回到哪个键盘 */
    protected open fun switch_Keyboard_to_Previous(context: KeyboardContext) {
        switch_Keyboard_To(context, null)
    }

    /** 切换到指定类型的键盘 */
    protected fun switch_Keyboard_To(context: KeyboardContext, type: Keyboard.Type?) {
        val key = context.key
        val data: InputMsgData = KeyboardSwitchMsgData(key, type)

        fire_InputMsg(context, InputMsgType.Keyboard_Switch_Doing, data)
    }

    /** 退出并返回到原状态或前序键盘 */
    protected open fun exit_Keyboard(context: KeyboardContext) {
        if (this.state.previous == null) {
            switch_Keyboard_to_Previous(context)
        } else {
            change_State_to_Previous(context)
        }
    }

    /** 切换键盘的左右手模式 */
    protected fun switch_HandMode(context: KeyboardContext) {
        var mode = context.keyboardHandMode
        when (mode) {
            Keyboard.HandMode.left -> mode = Keyboard.HandMode.right
            Keyboard.HandMode.right -> mode = Keyboard.HandMode.left
            null -> {}
        }

        val key = context.key
        val data: InputMsgData = KeyboardHandModeSwitchMsgData(key, mode)
        fire_InputMsg(context, InputMsgType.Keyboard_HandMode_Switch_Doing, data)
    }

    /** 显示输入提示气泡 */
    protected fun show_InputChars_Input_Popup(context: KeyboardContext) {
        show_InputChars_Input_Popup(context, true)
    }

    /**
     * 显示输入提示气泡
     *
     * @param hideDelayed
     *         是否延迟隐藏，若为 false，则不自动隐藏气泡
     */
    protected fun show_InputChars_Input_Popup(context: KeyboardContext, hideDelayed: Boolean) {
        val key = context.key
        val text = key?.label

        show_InputChars_Input_Popup(context, text, hideDelayed)
    }

    /**
     * 显示输入提示气泡
     *
     * @param text
     *         气泡显示内容
     * @param hideDelayed
     *         是否延迟隐藏，若为 false，则不自动隐藏气泡
     */
    protected fun show_InputChars_Input_Popup(context: KeyboardContext, text: String?, hideDelayed: Boolean) {
        val data: InputMsgData = InputCharsInputPopupShowMsgData(text, hideDelayed)

        fire_InputMsg(context, InputMsgType.InputChars_Input_Popup_Show_Doing, data)
    }

    /** 隐藏输入提示气泡 */
    protected fun hide_InputChars_Input_Popup(context: KeyboardContext) {
        val data = InputMsgData()

        fire_InputMsg(context, InputMsgType.InputChars_Input_Popup_Hide_Doing, data)
    }

    /** 播放输入单击音效 */
    protected fun play_SingleTick_InputAudio(context: KeyboardContext) {
        play_SingleTick_InputAudio(context, false)
    }

    /** 播放输入单击音效 */
    protected fun play_SingleTick_InputAudio(context: KeyboardContext, force: Boolean) {
        fire_InputAudio_Play_Doing(context, InputAudioPlayMsgData.AudioType.SingleTick, force)
    }

    /** 播放输入双击音效 */
    protected fun play_DoubleTick_InputAudio(context: KeyboardContext) {
        fire_InputAudio_Play_Doing(context, InputAudioPlayMsgData.AudioType.DoubleTick)
    }

    /** 播放时钟走时音效 */
    protected fun play_ClockTick_InputAudio(context: KeyboardContext) {
        fire_InputAudio_Play_Doing(context, InputAudioPlayMsgData.AudioType.ClockTick)
    }

    /** 播放敲击音效 */
    protected fun play_PingTick_InputAudio(context: KeyboardContext) {
        fire_InputAudio_Play_Doing(context, InputAudioPlayMsgData.AudioType.PingTick)
    }

    /** 播放输入翻页音效 */
    protected fun play_PageFlip_InputAudio(context: KeyboardContext) {
        fire_InputAudio_Play_Doing(context, InputAudioPlayMsgData.AudioType.PageFlip)
    }
}