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

package org.crazydan.studio.app.ime.kuaizi.core.keyboard.state

import org.crazydan.studio.app.ime.kuaizi.R
import org.crazydan.studio.app.ime.kuaizi.common.Motion
import org.crazydan.studio.app.ime.kuaizi.common.Point
import org.crazydan.studio.app.ime.kuaizi.core.keyboard.State

/**
 * [State.Type.Editor_Edit_Doing] 的状态数据
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2025-02-01
 */
class EditorEditStateData(
    /** 操作的目标 */
    @JvmField val target: Target,
    from: Point,
) : State.Data {
    /** 起点坐标 */
    private var from: Point
    /** 终点坐标 */
    private var to: Point? = null

    init {
        this.from = from
    }

    fun startAt(from: Point) {
        this.from = from
    }

    fun moveTo(to: Point) {
        this.to = to
    }

    fun getMotion(): Motion {
        return this.from.motion(this.to!!)
    }

    enum class Target(@JvmField val tipResId: Int) {
        cursor(R.string.text_tip_editor_operation_move_cursor),
        selection(R.string.text_tip_editor_operation_select_range),
        ;
    }
}