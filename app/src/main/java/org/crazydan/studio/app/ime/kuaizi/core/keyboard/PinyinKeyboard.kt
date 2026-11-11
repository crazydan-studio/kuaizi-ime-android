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

import org.crazydan.studio.app.ime.kuaizi.core.InputList
import org.crazydan.studio.app.ime.kuaizi.core.Key
import org.crazydan.studio.app.ime.kuaizi.core.KeyFactory
import org.crazydan.studio.app.ime.kuaizi.core.Keyboard
import org.crazydan.studio.app.ime.kuaizi.core.KeyboardContext
import org.crazydan.studio.app.ime.kuaizi.core.input.CharInput
import org.crazydan.studio.app.ime.kuaizi.core.key.CharKey
import org.crazydan.studio.app.ime.kuaizi.core.key.CtrlKey
import org.crazydan.studio.app.ime.kuaizi.core.keyboard.keytable.PinyinKeyTable
import org.crazydan.studio.app.ime.kuaizi.core.keyboard.state.InputCharsFlipStateData
import org.crazydan.studio.app.ime.kuaizi.core.keyboard.state.InputCharsSlipStateData
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserKeyMsg
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserKeyMsgType
import org.crazydan.studio.app.ime.kuaizi.core.msg.input.InputCharsInputMsgData
import org.crazydan.studio.app.ime.kuaizi.dict.PinyinCharsTree
import org.crazydan.studio.app.ime.kuaizi.dict.PinyinDict
import org.crazydan.studio.app.ime.kuaizi.dict.UserInputDataDict
import java.util.ArrayList

/**
 * [拼音键盘][Type.Pinyin]
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-06-28
 */
class PinyinKeyboard : EditorEditKeyboard() {

    override fun getType(): Keyboard.Type {
        return Keyboard.Type.Pinyin
    }

    override fun isMaster(): Boolean {
        return true
    }

    override fun do_BuildKeyFactory(context: KeyboardContext): KeyFactory? {
        val keyTableConf = createKeyTableConfig(context)
        val keyTable = PinyinKeyTable.create(keyTableConf)

        return when (this.state.type) {
            State.Type.InputChars_Slip_Doing -> {
                val charsTree = getPinyinCharsTree(context)
                val stateData: InputCharsSlipStateData = this.state.data()

                val level0Char = if (stateData.level0Key != null) stateData.level0Key!!.value else null
                if (level0Char == null) {
                    return null
                }

                val level1Char = if (stateData.level1Key != null) stateData.level1Key!!.value else null
                val level2Char = if (stateData.level2Key != null) stateData.level2Key!!.value else null

                object : KeyFactory.NoAnimation {
                    override fun getKeys(): Array<Array<Key?>> {
                        return keyTable.createNextCharKeys(
                            charsTree,
                            level0Char!!,
                            level1Char,
                            level2Char,
                            stateData.getLevel2NextChars()!!
                        )
                    }
                }
            }
            State.Type.InputChars_Flip_Doing -> {
                val charsTree = getPinyinCharsTree(context)
                val stateData: InputCharsFlipStateData = this.state.data()

                object : KeyFactory.NoAnimation {
                    override fun getKeys(): Array<Array<Key?>> {
                        return keyTable.createFullCharKeys(charsTree, stateData.startChar)
                    }
                }
            }
            State.Type.InputChars_XPad_Input_Doing -> {
                val charsTree = getPinyinCharsTree(context)
                val stateData: InputCharsSlipStateData = this.state.data()

                val level0Char = if (stateData.level0Key != null) stateData.level0Key!!.value else null
                if (level0Char == null) {
                    return null
                }

                val level1Char = if (stateData.level1Key != null) stateData.level1Key!!.value else null

                KeyFactory {
                    keyTable.createXPadNextCharKeys(
                        charsTree,
                        level0Char!!,
                        level1Char,
                        stateData.getLevel2NextChars()!!
                    )
                }
            }
            else -> {
                val previous = this.state.previous

                // Note：滑屏/翻动输入结束后，恢复按键布局也需禁用动效
                if (previous != null) {
                    when (previous.type) {
                        State.Type.InputChars_Slip_Doing,
                        State.Type.InputChars_Flip_Doing -> {
                            // Note：将前序状态置空，以确保按键动画仅在前后状态变化时被禁用一次
                            this.state = State(this.state.type, this.state.data<State.Data>())

                            return object : KeyFactory.NoAnimation {
                                override fun getKeys(): Array<Array<Key?>> {
                                    return keyTable.createGrid()
                                }
                            }
                        }
                        else -> {}
                    }
                }
                KeyFactory { keyTable.createGrid() }
            }
        }
    }

    /** 注意，延迟到实际使用时再调用，以避免字典还未初始化完毕 */
    private fun getPinyinCharsTree(context: KeyboardContext): PinyinCharsTree {
        val dict = context.dict!!.usePinyinDict()

        return dict.getPinyinCharsTree()
    }

    // ====================== Start: 消息处理 ======================

    override fun on_UserKey_Msg(context: KeyboardContext, msg: UserKeyMsg) {
        val key: Key? = context.key
        // Note: 在滑动结束时可能无关联按键，此时需继续由不同的状态处理该结束消息
        if (key != null && try_On_Common_UserKey_Msg(context, msg)) {
            return
        }

        when (this.state.type) {
            State.Type.InputChars_Slip_Doing -> {
                on_InputChars_Slip_Doing_UserKey_Msg(context, msg)
            }
            State.Type.InputChars_Flip_Doing -> {
                on_InputChars_Flip_Doing_UserKey_Msg(context, msg)
            }
            State.Type.InputChars_XPad_Input_Doing -> {
                on_InputChars_XPad_Input_Doing_UserKey_Msg(context, msg)
            }
            else -> {
                if (key is CharKey) {
                    on_CharKey_Msg(context, msg)
                } else if (key is CtrlKey) {
                    on_CtrlKey_Msg(context, msg)
                }
            }
        }
    }

    /** 响应 [CharKey] 的消息 */
    private fun on_CharKey_Msg(context: KeyboardContext, msg: UserKeyMsg) {
        val key: CharKey = context.key()
        if (key.disabled) {
            return
        }

        if (context.xInputPadEnabled) {
            on_CharKey_Msg_Over_XPad(context, msg)
            return
        }

        when (msg.type) {
            UserKeyMsgType.FingerMoving_Start -> {
                // 开始滑屏输入：仅针对字母按键
                if (CharKey.Type.Alphabet.match(key)) {
                    confirm_or_New_InputList_Pending(context)

                    start_InputChars_Slipping(context)
                }
            }
            UserKeyMsgType.SingleTap_Key -> {
                val inputList = context.inputList!!
                var directInputting = false
                when (key.type) {
                    CharKey.Type.Emoji, CharKey.Type.Symbol -> {
                        directInputting = inputList.isEmpty()
                    }
                    else -> {}
                }

                // 单字符输入
                start_Single_CharKey_Inputting(context, msg.data(), directInputting)
            }
            UserKeyMsgType.LongPress_Key_Tick -> {
                // 表情、符号连续输入
                // Note: 字符按键不支持连续输入，其会与滑行拼音输入发生冲突
                when (key.type) {
                    CharKey.Type.Emoji, CharKey.Type.Symbol -> {
                        try_On_LongPress_Tick_as_SingleTap_Msg(context, msg) { ctx, m -> on_CharKey_Msg(ctx, m) }
                    }
                    else -> {}
                }
            }
            else -> {}
        }
    }

    /** 响应 [CtrlKey] 的消息 */
    private fun on_CtrlKey_Msg(context: KeyboardContext, msg: UserKeyMsg) {
        // Note: 无单独的控制按键处理逻辑
    }

    // ====================== End: 消息处理 ======================

    // ================== Start: 滑屏输入 =====================

    /** 开始滑屏输入 */
    private fun start_InputChars_Slipping(context: KeyboardContext) {
        val state = State(State.Type.InputChars_Slip_Doing, InputCharsSlipStateData(), createInitState())
        change_State_To(context, state)

        val inputList = context.inputList!!
        val pending = inputList.getCharPending()

        do_InputChars_Slipping_Input_CharKey(context, pending)
    }

    /** 进入 [InputChars_Slip_Doing][State.Type.InputChars_Slip_Doing] 状态后的按键消息处理 */
    private fun on_InputChars_Slip_Doing_UserKey_Msg(context: KeyboardContext, msg: UserKeyMsg) {
        val key: Key? = context.key
        val inputList = context.inputList!!

        when (msg.type) {
            UserKeyMsgType.FingerMoving -> {
                val pending = inputList.getCharPending()
                val lastKey = pending.getLastKey()

                if (key is CharKey
                    && !key.disabled
                    // 拼音的后继不会是相同字母
                    && !(key.value == lastKey!!.value
                        && (key as CharKey).type!!.match(lastKey))
                ) {
                    do_InputChars_Slipping_Input_CharKey(context, pending)
                }
            }
            UserKeyMsgType.FingerMoving_Stop -> {
                stop_InputChars_Slipping(context)
            }
            // Note：翻动手势发生在 FingerMovingStart（滑屏输入开始）之后，
            // FingerMovingEnd（滑屏输入结束）之前，
            // 故而，需要在滑屏输入状态下开始翻动输入
            UserKeyMsgType.FingerFlipping -> {
                // Note：翻动发生在滑动之后，在滑动开始时已处理输入替换还是新增，故，这里无需继续处理
                val pending = inputList.getCharPending()

                // 开始翻动输入。注意，若滑屏输入在较短时间内完成也会触发翻动事件，
                // 故，仅针对录入了一个字符的情况
                if (pending.countKeys() == 1) {
                    val firstKey = pending.getFirstKey() as CharKey

                    var newContext = context.copy { b -> b.key(firstKey) }

                    show_InputChars_Input_Popup(newContext)
                    start_InputChars_Flipping(newContext)
                }
            }
            else -> {}
        }
    }

    /** 添加输入按键：播放提示音，显示输入按键 */
    private fun do_InputChars_Slipping_Input_CharKey(context: KeyboardContext, pending: CharInput) {
        val key: CharKey = context.key()

        play_DoubleTick_InputAudio(context)
        show_InputChars_Input_Popup(context, false)

        val stateData: InputCharsSlipStateData = this.state.data()

        val dict = context.dict!!.usePinyinDict()
        // 添加输入拼音的后继字母
        val currentKeyLevel = key.level
        when (currentKeyLevel) {
            CharKey.Level.level_0 -> {
                pending.appendKey(key)

                stateData.level0Key = key
                stateData.level1Key = null

                stateData.level2Key = null
                stateData.setLevel2NextChars(ArrayList())
            }
            CharKey.Level.level_1 -> {
                pending.replaceKeysAfterLevel(CharKey.Level.level_0, key)

                val level0Char = stateData.level0Key!!.value!!
                val level1Char = key.value!!

                val charsTree = dict.getPinyinCharsTree()
                val level1CharsTree = charsTree.getChild(level0Char)!!.getChild(level1Char)

                val level2NextChars = if (level1CharsTree != null) level1CharsTree.getNextChars() else ArrayList()

                stateData.level1Key = key

                stateData.level2Key = null
                stateData.setLevel2NextChars(level2NextChars)
            }
            CharKey.Level.level_2 -> {
                // Note：第二级后继字母已包含第一级后继字母，故而，直接替换第 0 级之后的按键
                pending.replaceKeysAfterLevel(CharKey.Level.level_0, key)

                stateData.level2Key = key
            }
            else -> {}
        }

        // 确定拼音的候选字
        PinyinCandidateKeyboard.determine_NotConfirmed_InputWord(dict, pending)

        fire_InputChars_Input_Doing(context, pending, InputCharsInputMsgData.InputMode.slip)
    }

    /** 结束滑屏输入：始终针对[待输入][InputList.getCharPending] */
    private fun stop_InputChars_Slipping(context: KeyboardContext) {
        hide_InputChars_Input_Popup(context)

        stop_InputChars_Inputting(context)
    }

    // ================== End: 滑屏输入 =====================

    // ================== Start: 翻动输入，即，直接显示以输入按键开头的全部拼音 =====================

    private fun start_InputChars_Flipping(context: KeyboardContext) {
        val key: Key = context.key()
        val inputList = context.inputList!!

        val startChar = key.value!!
        val dict = context.dict!!.usePinyinDict()
        // 若无以输入按键开头的拼音，则不进入该状态
        if (dict.getPinyinCharsTree().getChild(startChar) == null) {
            return
        }

        val stateData = InputCharsFlipStateData(startChar)
        val state = State(State.Type.InputChars_Flip_Doing, stateData, createInitState())
        change_State_To(context, state)

        // Note：单字母的滑屏输入与翻动输入的触发按键是相同的，因此，对先触发的滑屏输入做替换
        val pending = inputList.newCharPending()
        pending.appendKey(key)

        fire_InputChars_Input_Doing(context, pending, InputCharsInputMsgData.InputMode.flip)
    }

    private fun on_InputChars_Flip_Doing_UserKey_Msg(context: KeyboardContext, msg: UserKeyMsg) {
        if (msg.type != UserKeyMsgType.SingleTap_Key) {
            return
        }

        play_SingleTick_InputAudio(context)
        show_InputChars_Input_Popup(context)

        stop_InputChars_Flipping(context)
    }

    private fun stop_InputChars_Flipping(context: KeyboardContext) {
        val key: Key = context.key()
        val inputList = context.inputList!!
        val pending = inputList.getCharPending()

        // 先确认当前输入的输入字
        if (!CharKey.Type.Alphabet.match(key)) {
            pending.setWord(null)
        } else {
            pending.appendKey(key)

            val dict = context.dict!!.usePinyinDict()
            PinyinCandidateKeyboard.determine_NotConfirmed_InputWord(dict, pending)
        }

        // 再结束输入
        stop_InputChars_Inputting(context)
    }

    // ================== End: 翻动输入 =====================

    // ================== Start: X 型面板输入 =====================

    private fun on_CharKey_Msg_Over_XPad(context: KeyboardContext, msg: UserKeyMsg) {
        if (msg.type != UserKeyMsgType.SingleTap_Key) {
            return
        }

        val key: CharKey = context.key()
        if (CharKey.Type.Alphabet.match(key)) {
            confirm_or_New_InputList_Pending(context)

            start_InputChars_XPad_Inputting(context)
        } else {
            start_Single_CharKey_Inputting(context, msg.data(), false)
        }
    }

    private fun on_InputChars_XPad_Input_Doing_UserKey_Msg(context: KeyboardContext, msg: UserKeyMsg) {
        val key: Key? = context.key
        val inputList = context.inputList!!

        if (key is CtrlKey && !CtrlKey.Type.NoOp.match(key)) {
            on_CtrlKey_Msg(context, msg)
            return
        }

        // 添加拼音后继字母
        when (msg.type) {
            UserKeyMsgType.SingleTap_Key -> {
                if (key is CharKey && !key.disabled) {
                    val pending = inputList.getCharPending()

                    do_InputChars_XPad_Input_CharKey(context, pending)
                }
            }
            UserKeyMsgType.Press_Key_Stop -> {
                stop_InputChars_Inputting(context)
            }
            else -> {}
        }
    }

    private fun start_InputChars_XPad_Inputting(context: KeyboardContext) {
        val state = State(State.Type.InputChars_XPad_Input_Doing, InputCharsSlipStateData(), createInitState())
        change_State_To(context, state)

        val inputList = context.inputList!!
        val pending = inputList.getCharPending()

        do_InputChars_XPad_Input_CharKey(context, pending)
    }

    private fun do_InputChars_XPad_Input_CharKey(context: KeyboardContext, pending: CharInput) {
        val key: CharKey = context.key()

        val stateData: InputCharsSlipStateData = this.state.data()
        val currentKeyLevel = key.level

        val dict = context.dict!!.usePinyinDict()
        val charsTree = dict.getPinyinCharsTree()
        var needToEndInputting = false
        var needToContinueInputting = false

        // 添加输入拼音的后继字母
        when (currentKeyLevel) {
            CharKey.Level.level_0 -> {
                // 若当前 pending 为有效拼音，则结束当前输入，并创建新输入
                if (dict.getPinyinCharsTree().isPinyinCharsInput(pending)) {
                    needToEndInputting = true
                    needToContinueInputting = true
                } else {
                    pending.appendKey(key)

                    val level0Char = key.value!!
                    val level0CharsTree = charsTree.getChild(level0Char)

                    stateData.level0Key = key
                    stateData.level1Key = null

                    stateData.level2Key = null
                    stateData.setLevel2NextChars(ArrayList())

                    needToEndInputting = level0CharsTree == null || !level0CharsTree.hasChild()
                }
            }
            CharKey.Level.level_1 -> {
                pending.replaceKeysAfterLevel(CharKey.Level.level_0, key)

                val level0Char = stateData.level0Key!!.value!!
                val level1Char = key.value!!
                val level1CharsTree = charsTree.getChild(level0Char)!!.getChild(level1Char)!!

                val level2NextChars = level1CharsTree.getNextChars()

                stateData.level1Key = key

                stateData.level2Key = null
                stateData.setLevel2NextChars(level2NextChars)

                needToEndInputting = level2NextChars.isEmpty()
            }
            CharKey.Level.level_2 -> {
                // Note：第二级后继字母已包含第一级后继字母，故而，直接替换第 0 级之后的按键
                pending.replaceKeysAfterLevel(CharKey.Level.level_0, key)

                needToEndInputting = true
            }
            CharKey.Level.level_final -> {
                pending.dropAllKeys()
                pending.appendKey(key)

                needToEndInputting = true
            }
            else -> {}
        }

        // Note: 若需要连续输入下一个拼音，则等到下一次输入调用时再播放音效
        if (!needToContinueInputting) {
            play_SingleTick_InputAudio(context)
            show_InputChars_Input_Popup(context)
        }

        // 确定候选字
        PinyinCandidateKeyboard.determine_NotConfirmed_InputWord(dict, pending)

        val inputList = context.inputList!!
        if (needToEndInputting) {
            stop_InputChars_Inputting(context, !needToContinueInputting)

            if (needToContinueInputting) {
                inputList.newCharPending()

                start_InputChars_XPad_Inputting(context)
            }
        } else {
            fire_InputChars_Input_Doing(context, pending, InputCharsInputMsgData.InputMode.circle)
        }
    }

    // ================== End: X 型面板输入 =====================

    // ======================== Start: 输入补全 ========================

    override fun getTopBestMatchedLatins(context: KeyboardContext, text: String): List<String> {
        val dict = context.dict!!.useUserInputDataDict()

        return dict.findTopBestMatchedLatins(text, 5)
    }

    // ======================== End: 输入补全 ========================

    /** 结束输入：始终针对[待输入][InputList.getCharPending]，并做状态复位 */
    private fun stop_InputChars_Inputting(context: KeyboardContext) {
        stop_InputChars_Inputting(context, true)
    }

    /** 结束输入：始终针对[待输入][InputList.getCharPending] */
    private fun stop_InputChars_Inputting(context: KeyboardContext, resetState: Boolean) {
        val inputList = context.inputList!!
        val pending = inputList.getCharPending()
        val dict = context.dict!!.usePinyinDict()

        // 若为无效的拼音输入，则直接丢弃
        if (!dict.getPinyinCharsTree().isPinyinCharsInput(pending)) {
            drop_InputList_Pending(context)
        } else {
            PinyinCandidateKeyboard.predict_NotConfirmed_Phrase_InputWords_with_Completions(
                context,
                { ctx -> confirm_InputList_Pending(ctx) },
                { ctx -> fire_Input_Completion_Create_Done(ctx) }
            )
        }

        if (resetState) {
            change_State_to_Init(context)
        }
    }

    override fun do_InputList_Backspacing(context: KeyboardContext) {
        super.do_InputList_Backspacing(context)

        // Note：在 X 型输入状态下只支持输入拼音，故而，若做回删必然会删除当前拼音，
        // 所以，可以直接回到初始状态以便于继续输入其他拼音
        if (this.state.type == State.Type.InputChars_XPad_Input_Doing) {
            change_State_to_Init(context)
        }
    }

    override fun after_InputList_Backspacing(context: KeyboardContext) {
        PinyinCandidateKeyboard.predict_NotConfirmed_Phrase_InputWords_with_Completions(
            context,
            null,
            { ctx -> fire_Input_Completion_Create_Done(ctx) }
        )
    }

    override fun confirm_InputList_Input_Enter_or_Space(context: KeyboardContext) {
        val key: Key = context.key()

        // Note：在 X 型输入状态下输入空格，则先结束当前拼音输入再录入空格
        if (this.state.type == State.Type.InputChars_XPad_Input_Doing
            && CtrlKey.Type.Space.match(key)
        ) {
            stop_InputChars_Inputting(context)
        }

        super.confirm_InputList_Input_Enter_or_Space(context)
    }
}