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
import org.crazydan.studio.app.ime.kuaizi.core.input.CharInput
import org.crazydan.studio.app.ime.kuaizi.core.key.CtrlKey
import org.crazydan.studio.app.ime.kuaizi.core.key.SymbolKey
import org.crazydan.studio.app.ime.kuaizi.core.keyboard.keytable.SymbolEmojiKeyTable
import org.crazydan.studio.app.ime.kuaizi.core.keyboard.state.SymbolChooseStateData
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserKeyMsg
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserKeyMsgType
import org.crazydan.studio.app.ime.kuaizi.dict.Symbol
import org.crazydan.studio.app.ime.kuaizi.dict.SymbolGroup
import java.util.function.Supplier

/**
 * [符号键盘][Type.Symbol]
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2024-12-10
 */
class SymbolKeyboard : InputCandidateKeyboard() {

    override fun getType(): Keyboard.Type {
        return Keyboard.Type.Symbol
    }

    override fun start(context: KeyboardContext) {
        val inputList = context.inputList!!
        val selected = inputList.getSelected()
        // Note: 若选中输入为配对符号输入，则仅显示可选的配对符号列表
        val onlyPair = selected is CharInput && (selected as CharInput).hasPair()

        start_Symbol_Choosing(context, onlyPair)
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

        val stateData: SymbolChooseStateData = this.state.data()

        return KeyFactory {
            keyTable.createSymbolGrid(stateData.getGroup(), stateData.isOnlyPair(), stateData.getPageStart())
        }
    }

    override fun on_InputCandidate_Choose_Doing_PagingKey_Msg(context: KeyboardContext, msg: UserKeyMsg) {
        var continuous = true
        when (msg.type) {
            UserKeyMsgType.SingleTap_Key -> {
                continuous = false
                show_InputChars_Input_Popup(context)
            }
            // Note: 长按显示提示气泡由基类处理
            UserKeyMsgType.LongPress_Key_Tick -> {
                play_SingleTick_InputAudio(context)

                do_Single_Symbol_Inputting(context, continuous)
            }
            else -> {}
        }
    }

    override fun on_InputCandidate_Choose_Doing_CtrlKey_Msg(context: KeyboardContext, msg: UserKeyMsg) {
        if (msg.type != UserKeyMsgType.SingleTap_Key) {
            return
        }

        val key: CtrlKey = context.key()
        if (CtrlKey.Type.Toggle_Symbol_Group.match(key)) {
            play_SingleTick_InputAudio(context)

            val option: CtrlKey.Option<SymbolGroup> = key.option()
            do_Symbol_Choosing(context, option.value)
        }
    }

    /** 进入符号选择状态，并处理符号翻页 */
    private fun start_Symbol_Choosing(context: KeyboardContext, onlyPair: Boolean) {
        val inputList = context.inputList!!
        val pending = inputList.getCharPending()

        val keyTable = createKeyTable(context)
        val pageSize = keyTable.getSymbolGridPageSize()

        val stateData = SymbolChooseStateData(pending, pageSize, onlyPair)
        this.state = State(State.Type.InputCandidate_Choose_Doing, stateData)

        var group = SymbolGroup.latin
        if (context.keyboardPrevType == Keyboard.Type.Pinyin) {
            group = SymbolGroup.han
        }

        do_Symbol_Choosing(context, group)
    }

    private fun do_Symbol_Choosing(context: KeyboardContext, group: SymbolGroup) {
        val stateData: SymbolChooseStateData = this.state.data()
        stateData.setGroup(group)

        fire_InputCandidate_Choose_Doing(context)
    }

    private fun do_Single_Symbol_Inputting(context: KeyboardContext, continuousInput: Boolean) {
        val key: SymbolKey = context.key()
        val inputList = context.inputList!!

        val directInputting = inputList.isEmpty()
        val isPairKey = key.symbol is Symbol.Pair

        if (isPairKey) {
            val symbol = key.symbol as Symbol.Pair
            prepare_for_PairSymbol_Inputting(context, symbol)

            confirm_InputList_Pending(context)

            // Note：非连续输入的情况下，配对符号输入后不再做连续输入，退出当前键盘
            if (!continuousInput) {
                exit_Keyboard(context)
            }
        }
        // 非直输，做替换输入
        else if (!directInputting) {
            do_Single_CharKey_Replace_or_NewPending_Inputting(context)
        }
        // 直输
        else {
            val pending = inputList.newCharPending()
            pending.appendKey(key)
            pending.clearPair()

            commit_InputList(context, false, false, false)
        }
    }

    private fun prepare_for_PairSymbol_Inputting(context: KeyboardContext, symbol: Symbol.Pair) {
        val inputList = context.inputList!!
        val left = symbol.left
        val right = symbol.right

        prepare_for_PairKey_Inputting(
            inputList,
            Supplier { SymbolKey.build(Symbol.single(left)) },
            Supplier { SymbolKey.build(Symbol.single(right)) }
        )
    }

    companion object {
        @JvmStatic
        fun prepare_for_PairKey_Inputting(
            inputList: InputList, left: Supplier<Key>, right: Supplier<Key>
        ) {
            val selected = inputList.getSelected()

            val leftKey = left.get()
            val rightKey = right.get()

            // 用新的配对符号替换原配对符号
            if (selected is CharInput && (selected as CharInput).hasPair()) {
                val pending = inputList.newCharPending()

                var leftInput = pending
                var rightInput = selected.getPair()

                val rightInputIndex = inputList.getInputIndex(rightInput)
                // 交换左右顺序
                if (inputList.getSelectedIndex() > rightInputIndex) {
                    leftInput = rightInput!!
                    rightInput = pending
                }

                leftInput.replaceLastKey(leftKey)
                rightInput!!.replaceLastKey(rightKey)
            } else {
                // 若待输入非空，且不是符号输入，则对其做配对符号包裹
                val pending = inputList.getPending()
                val wrapSelected = !Input.isEmpty(pending) && !CharInput.isSymbol(pending)
                if (wrapSelected) {
                    // 选中被包裹输入的左侧 Gap
                    inputList.confirmPendingAndSelectPrevious()
                } else {
                    inputList.confirmPendingAndSelectNext()
                }

                val leftInput = inputList.getCharPending()
                leftInput.appendKey(leftKey)

                if (wrapSelected) {
                    // 选中被包裹输入的右侧 Gap：左符号+Gap+被包裹输入+右符号
                    inputList.confirmPendingAndSelectByOffset(3)
                } else {
                    inputList.confirmPendingAndSelectNext()
                }

                val rightInput = inputList.getCharPending()
                rightInput.appendKey(rightKey)

                // 绑定配对符号的关联：由任意一方发起绑定即可
                rightInput.setPair(leftInput)

                // 确认右侧的配对输入，并将光标移动到 右配对输入 的左侧 Gap 位置以确保光标在配对符号的中间位置
                inputList.confirmPendingAndSelectPrevious()
            }
        }
    }
}