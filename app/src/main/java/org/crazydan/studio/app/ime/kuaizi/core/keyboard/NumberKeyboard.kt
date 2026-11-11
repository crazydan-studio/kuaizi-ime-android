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

import org.crazydan.studio.app.ime.kuaizi.core.KeyFactory
import org.crazydan.studio.app.ime.kuaizi.core.Keyboard
import org.crazydan.studio.app.ime.kuaizi.core.KeyboardContext
import org.crazydan.studio.app.ime.kuaizi.core.keyboard.keytable.NumberKeyTable
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserKeyMsg
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserKeyMsgType

/**
 * [纯数字键盘][Type.Number]
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-07-28
 */
class NumberKeyboard : DirectInputKeyboard() {
    private var needToShowExit: Boolean = false

    override fun getType(): Keyboard.Type {
        return Keyboard.Type.Number
    }

    override fun isMaster(): Boolean {
        return true
    }

    override fun start(context: KeyboardContext) {
        // 若是在 X 型输入中切换过来的，则需要在禁用 X 型输入后，提供退出按钮以回到原键盘
        this.needToShowExit = context.xInputPadEnabled

        super.start(context)
    }

    override fun buildKeyFactory(context: KeyboardContext): KeyFactory {
        val keyTableConf = createKeyTableConfig(context)
        val keyTable = NumberKeyTable.create(keyTableConf)

        return KeyFactory { keyTable.createGrid(this.needToShowExit) }
    }

    override fun exit_Keyboard(context: KeyboardContext) {
        this.needToShowExit = false

        super.exit_Keyboard(context)
    }

    override fun disable_Msg_On_CtrlKey_Commit_InputList(msg: UserKeyMsg): Boolean {
        // Note: 在当前键盘内仅处理 Commit_InputList 按键的单击消息，
        // 忽略其余消息，从而避免切换到输入提交选项键盘
        return msg.type != UserKeyMsgType.SingleTap_Key
    }
}