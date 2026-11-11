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

package org.crazydan.studio.app.ime.kuaizi.core.msg.user

import org.crazydan.studio.app.ime.kuaizi.core.InputList
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserInputMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserInputMsgType

/**
 * [UserInputMsgType.SingleTap_Input] 的消息数据
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2025-01-05
 */
class UserInputListInputMsgData(
    @JvmField val positionInParent: Int,
    @JvmField val position: Int,
) : UserInputMsgData() {

    override fun toString(): String {
        return javaClass.simpleName +
            '{' +
            "positionInParent=" +
            this.positionInParent +
            ", position=" +
            this.position +
            '}'
    }

    companion object {
        /** 在输入列表的开头位置 */
        const val POSITION_START_IN_INPUT_LIST = 0
        /** 在输入列表的尾部位置 */
        const val POSITION_END_IN_INPUT_LIST = -1
        /** 在 Gap 待输入的左侧位置 */
        const val POSITION_LEFT_IN_GAP_INPUT_PENDING = -2
        /** 在 Gap 待输入的右侧位置 */
        const val POSITION_RIGHT_IN_GAP_INPUT_PENDING = -3
    }
}