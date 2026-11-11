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

package org.crazydan.studio.app.ime.kuaizi.core.input

import org.crazydan.studio.app.ime.kuaizi.core.Input

/**
 * 间隙[输入][Input]
 * <p/>
 * 用于在相邻两个非 Gap 输入之间插入间隔，以方便选择和处理输入光标
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-07-06
 */
class GapInput : Input() {

    override fun isEmpty(): Boolean {
        return true
    }

    override fun copy(): Input {
        return GapInput()
    }

    override fun getText(option: Option?): StringBuilder {
        return StringBuilder()
    }

    override fun toString(): String {
        return "Gap"
    }

    override fun equals(o: Any?): Boolean {
        return this === o
    }

    override fun hashCode(): Int {
        return System.identityHashCode(this)
    }
}