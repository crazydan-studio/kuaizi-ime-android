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

import org.crazydan.studio.app.ime.kuaizi.core.Input
import org.crazydan.studio.app.ime.kuaizi.core.InputList
import org.crazydan.studio.app.ime.kuaizi.core.Key
import org.crazydan.studio.app.ime.kuaizi.core.KeyFactory
import org.crazydan.studio.app.ime.kuaizi.core.Keyboard
import org.crazydan.studio.app.ime.kuaizi.core.KeyboardContext
import org.crazydan.studio.app.ime.kuaizi.core.input.word.PinyinWord
import org.crazydan.studio.app.ime.kuaizi.core.key.CtrlKey
import org.crazydan.studio.app.ime.kuaizi.core.keyboard.keytable.InputListCommitOptionKeyTable
import org.crazydan.studio.app.ime.kuaizi.core.keyboard.state.InputListCommitOptionChooseStateData
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserKeyMsg
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserKeyMsgType

/**
 * [输入列表提交选项键盘][Type.InputList_Commit_Option]
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2025-01-08
 */
class InputListCommitOptionKeyboard : BaseKeyboard() {

    override fun getType(): Keyboard.Type {
        return Keyboard.Type.InputList_Commit_Option
    }

    override fun start(context: KeyboardContext) {
        start_InputList_Commit_Option_Choosing(context)
    }

    override fun buildKeyFactory(context: KeyboardContext): KeyFactory {
        val keyTableConf = createKeyTableConfig(context)
        val keyTable = InputListCommitOptionKeyTable.create(keyTableConf)

        val stateData: InputListCommitOptionChooseStateData = this.state.data()

        return KeyFactory {
            keyTable.createGrid(stateData.getOption()!!, stateData.hasSpell(), stateData.hasVariant())
        }
    }

    override fun onMsg(context: KeyboardContext, msg: UserKeyMsg) {
        if (try_On_Common_UserKey_Msg(context, msg)) {
            return
        }

        val key: Key = context.key()
        if (key is CtrlKey) {
            on_CtrlKey_Msg(context, msg)
        }
    }

    override fun switch_Keyboard_to_Previous(context: KeyboardContext) {
        val inputList = context.inputList!!
        val stateData: InputListCommitOptionChooseStateData = this.state.data()
        // 恢复输入列表的 Input.Option 至切换前的状态
        inputList.setInputOption(stateData.oldOption)

        val key: CtrlKey = context.key()
        when (key.type) {
            CtrlKey.Type.Commit_InputList -> {
                // 若已提交输入，则直接回到主键盘
                super.switch_Keyboard_to_Previous(context)
            }
            CtrlKey.Type.Exit -> {
                // 若为退出，则直接回到其切换前的键盘，而不管切换前的是否为主键盘
                switch_Keyboard_To(context, context.keyboardPrevType)
            }
            else -> {}
        }
    }

    override fun disable_Msg_On_CtrlKey_Commit_InputList(msg: UserKeyMsg): Boolean {
        // Note: 在当前键盘内仅处理 Commit_InputList 按键的单击消息，
        // 忽略其余消息，从而避免切换到输入提交选项键盘
        return msg.type != UserKeyMsgType.SingleTap_Key
    }

    protected open fun on_CtrlKey_Msg(context: KeyboardContext, msg: UserKeyMsg) {
        if (msg.type != UserKeyMsgType.SingleTap_Key) {
            return
        }

        val key: CtrlKey = context.key()
        if (!CtrlKey.Type.Commit_InputList_Option.match(key)) {
            return
        }

        if (update_InputList_Commit_Option(context)) {
            play_SingleTick_InputAudio(context)
        }
        fire_InputChars_Input_Done(context, null)
    }

    private fun start_InputList_Commit_Option_Choosing(context: KeyboardContext) {
        val inputList = context.inputList!!
        val inputOption = inputList.getInputOption()

        val stateData = InputListCommitOptionChooseStateData(inputOption)
        stateData.update(inputList)

        this.state = State(State.Type.InputList_Commit_Option_Choose_Doing, stateData)
    }

    /**
     * 更新输入列表提交选项
     *
     * @return 若存在变更，则返回 true，否则，返回 false
     */
    private fun update_InputList_Commit_Option(context: KeyboardContext): Boolean {
        val key: CtrlKey = context.key()
        val inputList = context.inputList!!
        val stateData: InputListCommitOptionChooseStateData = this.state.data()

        val oldInputOption = inputList.getInputOption()!!
        var newInputOption: Input.Option? = null

        val option: CtrlKey.Option<CtrlKey.InputWordCommitMode> = key.option()
        val mode = option.value
        if (stateData.hasSpell()) {
            when (mode) {
                CtrlKey.InputWordCommitMode.only_pinyin,
                CtrlKey.InputWordCommitMode.with_pinyin -> {
                    val expected = if (mode == CtrlKey.InputWordCommitMode.only_pinyin) {
                        PinyinWord.SpellUsedMode.replacing
                    } else {
                        PinyinWord.SpellUsedMode.following
                    }

                    val spellUsedMode = if (oldInputOption.wordSpellUsedMode == expected) null else expected

                    newInputOption = Input.Option(spellUsedMode, oldInputOption.wordVariantUsed)
                }
                else -> {}
            }
        }
        if (stateData.hasVariant()) {
            when (mode) {
                CtrlKey.InputWordCommitMode.trad_to_simple,
                CtrlKey.InputWordCommitMode.simple_to_trad -> {
                    // 被禁用的繁简转换按钮不做响应
                    if (!key.disabled) {
                        newInputOption = Input.Option(oldInputOption.wordSpellUsedMode, !oldInputOption.wordVariantUsed)
                    }
                }
                else -> {}
            }
        }

        if (newInputOption != null) {
            inputList.setInputOption(newInputOption)

            stateData.update(inputList)

            return true
        }
        return false
    }
}