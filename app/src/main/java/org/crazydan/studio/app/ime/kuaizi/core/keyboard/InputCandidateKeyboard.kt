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
import org.crazydan.studio.app.ime.kuaizi.core.Key
import org.crazydan.studio.app.ime.kuaizi.core.KeyboardContext
import org.crazydan.studio.app.ime.kuaizi.core.input.CharInput
import org.crazydan.studio.app.ime.kuaizi.core.key.CtrlKey
import org.crazydan.studio.app.ime.kuaizi.core.keyboard.state.PagingStateData
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgType
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserKeyMsg
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserKeyMsgType
import org.crazydan.studio.app.ime.kuaizi.core.msg.user.UserFingerFlippingMsgData

/**
 * 输入候选字选择键盘，
 * 负责统一处理候选字的分页和翻页逻辑
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2024-12-11
 */
abstract class InputCandidateKeyboard : EditorEditKeyboard() {

    override fun on_UserKey_Msg(context: KeyboardContext, msg: UserKeyMsg) {
        show_InputCandidate_Popup_when_LongPress_Msg(context, msg)

        if (try_On_Common_UserKey_Msg(context, msg)) {
            return
        }
        if (this.state.type != State.Type.InputCandidate_Choose_Doing) {
            return
        }

        val key: Key = context.key()
        if (msg.type == UserKeyMsgType.FingerFlipping) {
            on_InputCandidate_Choose_Doing_FingerFlipping_Msg(context, msg)
        } else {
            if (key is CtrlKey) {
                on_InputCandidate_Choose_Doing_CtrlKey_Msg(context, msg)
            } else if (!key.disabled) {
                on_InputCandidate_Choose_Doing_PagingKey_Msg(context, msg)
            }
        }
    }

    /** 响应翻页消息，以根据 [UserKeyMsg] 更新[分页数据][PagingStateData] */
    protected open fun on_InputCandidate_Choose_Doing_FingerFlipping_Msg(context: KeyboardContext, msg: UserKeyMsg) {
        val stateData: PagingStateData<*> = this.state.data()
        val msgData: UserFingerFlippingMsgData = msg.data()

        val motion = msgData.motion!!
        val pageUp = motion.direction == Motion.Direction.up || motion.direction == Motion.Direction.left
        val needPaging = if (pageUp) stateData.nextPage() else stateData.prevPage()
        if (needPaging) {
            play_PageFlip_InputAudio(context)
        }

        fire_InputCandidate_Choose_Doing(context)
    }

    /** 响应在翻页数据按键上的消息 */
    protected open fun on_InputCandidate_Choose_Doing_PagingKey_Msg(context: KeyboardContext, msg: UserKeyMsg) {}

    /** 响应在控制按键上的消息 */
    protected open fun on_InputCandidate_Choose_Doing_CtrlKey_Msg(context: KeyboardContext, msg: UserKeyMsg) {}

    /** 长按期间手指经过的数据按键，将会为其显示气泡提示 */
    protected fun show_InputCandidate_Popup_when_LongPress_Msg(context: KeyboardContext, msg: UserKeyMsg) {
        when (msg.type) {
            UserKeyMsgType.LongPress_Key_Start, UserKeyMsgType.LongPress_Key_Tick -> {
                val key: Key = context.key()

                if (key !is CtrlKey) {
                    val text = key.toString()

                    show_InputChars_Input_Popup(context, text, false)
                }
            }
            UserKeyMsgType.LongPress_Key_Stop -> {
                hide_InputChars_Input_Popup(context)
            }
            else -> {}
        }
    }

    /** 触发 [InputCandidate_Choose_Doing][InputMsgType.InputCandidate_Choose_Doing] 消息 */
    protected fun fire_InputCandidate_Choose_Doing(context: KeyboardContext) {
        val stateData: PagingStateData<*> = this.state.data()

        fire_Common_InputMsg(context, InputMsgType.InputCandidate_Choose_Doing, stateData.input)
    }

    /** 触发 [InputCandidate_Choose_Done][InputMsgType.InputCandidate_Choose_Done] 消息 */
    protected fun fire_InputCandidate_Choose_Done(context: KeyboardContext, input: CharInput) {
        fire_Common_InputMsg(context, InputMsgType.InputCandidate_Choose_Done, input)
    }
}