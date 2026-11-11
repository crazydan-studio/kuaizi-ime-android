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

package org.crazydan.studio.app.ime.kuaizi.ui.view

import android.content.Context
import android.util.AttributeSet
import androidx.annotation.Nullable
import org.crazydan.studio.app.ime.kuaizi.conf.ConfigKey
import org.crazydan.studio.app.ime.kuaizi.core.InputList
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsg
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgListener
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgType
import org.crazydan.studio.app.ime.kuaizi.core.msg.input.ConfigUpdateMsgData

class InputListView(
    context: Context,
    @Nullable attrs: AttributeSet?,
) : InputListViewBase(context, attrs), InputMsgListener {

    // =============================== Start: 消息处理 ===================================

    override fun onMsg(msg: InputMsg) {
        this.log.beginTreeLog("Handle %s") { arrayOf<Any?>(msg.javaClass) }
            .debug("Message Type: %s") { arrayOf<Any?>(msg.type) }
            .debug("Message Data: %s") { arrayOf<Any?>(msg.data()) }

        when (msg.type) {
            InputMsgType.Input_Choose_Done -> {
                super.onMsg(msg)

                this.log.endTreeLog()
                return
            }
            InputMsgType.Config_Update_Done -> {
                val data: ConfigUpdateMsgData = msg.data()
                when (data.configKey) {
                    // Note: 仅关注与输入列表布局和显示相关的配置更新
                    ConfigKey.enable_candidate_variant_first -> {
                        // ignore
                    }
                    else -> {
                        this.log.warn("Ignore configuration %s") { arrayOf<Any?>(data.configKey) }
                            .endTreeLog()
                        return
                    }
                }
            }
            // Note: 不影响输入列表视图的消息，直接返回
            InputMsgType.IME_Switch_Doing,
            InputMsgType.InputAudio_Play_Doing,
            //
            InputMsgType.Keyboard_Switch_Doing,
            InputMsgType.Keyboard_Start_Doing,
            InputMsgType.Keyboard_Close_Done,
            InputMsgType.Keyboard_Exit_Done,
            InputMsgType.Keyboard_HandMode_Switch_Doing,
            InputMsgType.Keyboard_HandMode_Switch_Done,
            InputMsgType.Keyboard_XPad_Simulation_Terminated,
            //
            InputMsgType.Editor_Edit_Doing,
            InputMsgType.Editor_Cursor_Move_Doing,
            InputMsgType.Editor_Range_Select_Doing,
            //
            InputMsgType.InputCompletion_Create_Done,
            //
            InputMsgType.Input_Choose_Doing,
            InputMsgType.InputChars_Input_Popup_Show_Doing,
            InputMsgType.InputChars_Input_Popup_Hide_Doing,
            //
            InputMsgType.InputFavorite_Query_Doing,
            InputMsgType.InputFavorite_Query_Done,
            InputMsgType.InputFavorite_Paste_Done,
            InputMsgType.InputFavorite_Delete_Done,
            InputMsgType.InputFavorite_Clear_All_Done,
            InputMsgType.InputFavorite_Save_Done,
            InputMsgType.InputFavorite_Text_Commit_Doing,
            //
            InputMsgType.InputClip_Text_Commit_Doing,
            InputMsgType.InputClip_Discard_Done,
            InputMsgType.InputClip_Apply_Done,
            InputMsgType.InputClip_Create_Done,
            InputMsgType.InputClip_CanBe_Favorite -> {
                this.log.warn("Ignore message %s") { arrayOf<Any?>(msg.type) }
                    .endTreeLog()
                return
            }
            else -> {}
        }

        this.log.debug("Update view for message %s") { arrayOf<Any?>(msg.type) }

        update(msg.inputFactory)

        this.log.endTreeLog()
    }

    // =============================== End: 消息处理 ===================================
}
