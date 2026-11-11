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
import org.crazydan.studio.app.ime.kuaizi.core.KeyFactory
import org.crazydan.studio.app.ime.kuaizi.core.Keyboard
import org.crazydan.studio.app.ime.kuaizi.core.KeyboardContext
import org.crazydan.studio.app.ime.kuaizi.core.input.CharInput
import org.crazydan.studio.app.ime.kuaizi.core.input.InputWord
import org.crazydan.studio.app.ime.kuaizi.core.key.CtrlKey
import org.crazydan.studio.app.ime.kuaizi.core.key.InputWordKey
import org.crazydan.studio.app.ime.kuaizi.core.keyboard.keytable.SymbolEmojiKeyTable
import org.crazydan.studio.app.ime.kuaizi.core.keyboard.state.EmojiChooseStateData
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserKeyMsg
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserKeyMsgType
import org.crazydan.studio.app.ime.kuaizi.dict.Emojis
import org.crazydan.studio.app.ime.kuaizi.dict.UserInputDataDict

/**
 * [表情键盘][Type.Emoji]
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2024-12-10
 */
class EmojiKeyboard : InputCandidateKeyboard() {

    override fun getType(): Keyboard.Type {
        return Keyboard.Type.Emoji
    }

    override fun start(context: KeyboardContext) {
        start_Emoji_Choosing(context)
    }

    private fun createKeyTable(context: KeyboardContext): SymbolEmojiKeyTable {
        val keyTableConf = createKeyTableConfig(context)

        return SymbolEmojiKeyTable.create(keyTableConf)
    }

    override fun do_BuildKeyFactory(context: KeyboardContext): KeyFactory? {
        if (this.state.type != State.Type.InputCandidate_Choose_Doing) {
            return null
        }

        val keyTable = createKeyTable(context)

        val stateData: EmojiChooseStateData = this.state.data()

        return KeyFactory {
            keyTable.createEmojiGrid(
                stateData.getGroups(),
                stateData.getPagingData(),
                stateData.getGroup(),
                stateData.getPageStart()
            )
        }
    }

    override fun on_InputCandidate_Choose_Doing_PagingKey_Msg(context: KeyboardContext, msg: UserKeyMsg) {
        when (msg.type) {
            UserKeyMsgType.SingleTap_Key -> {
                show_InputChars_Input_Popup(context)
            }
            // Note: 长按显示提示气泡有基类处理
            UserKeyMsgType.LongPress_Key_Tick -> {
                play_SingleTick_InputAudio(context)

                do_Single_Emoji_Inputting(context)
            }
            else -> {}
        }
    }

    override fun on_InputCandidate_Choose_Doing_CtrlKey_Msg(context: KeyboardContext, msg: UserKeyMsg) {
        if (msg.type != UserKeyMsgType.SingleTap_Key) {
            return
        }

        val key: CtrlKey = context.key()
        if (CtrlKey.Type.Toggle_Emoji_Group.match(key)) {
            play_SingleTick_InputAudio(context)

            val option: CtrlKey.Option<String> = key.option()
            do_Emoji_Choosing(context, option.value)
        }
    }

    /** 进入表情选择状态，并处理表情翻页 */
    private fun start_Emoji_Choosing(context: KeyboardContext) {
        val inputList = context.inputList!!
        val pending = inputList.getCharPending()

        val keyTable = createKeyTable(context)
        val pageSize = keyTable.getEmojiGridPageSize()

        val dict = context.dict!!.useUserInputDataDict()
        val emojis = dict.getAllEmojis(pageSize / 2)

        val stateData = EmojiChooseStateData(pending, emojis, pageSize)
        this.state = State(State.Type.InputCandidate_Choose_Doing, stateData)

        var group: String? = null
        // 若默认分组（常用）的数据为空，则切换到第二个分组
        if (stateData.getPagingData().isEmpty()) {
            group = stateData.getGroups()[1]
        }

        do_Emoji_Choosing(context, group)
    }

    private fun do_Emoji_Choosing(context: KeyboardContext, group: String?) {
        val stateData: EmojiChooseStateData = this.state.data()
        stateData.setGroup(group)

        fire_InputCandidate_Choose_Doing(context)
    }

    private fun do_Single_Emoji_Inputting(context: KeyboardContext) {
        val key: InputWordKey = context.key()
        val inputList = context.inputList!!

        val directInputting = inputList.isEmpty()
        if (!directInputting) {
            do_Single_CharKey_Replace_or_NewPending_Inputting(context)
            return
        }

        val word = key.word
        val pending = inputList.newCharPending()

        pending.appendKey(key)
        pending.setWord(word)

        // 直接提交输入
        commit_InputList(context, false, false)
    }
}