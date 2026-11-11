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

import org.crazydan.studio.app.ime.kuaizi.core.Key
import org.crazydan.studio.app.ime.kuaizi.core.keyboard.State
import java.util.ArrayList
import java.util.HashMap

/**
 * [State.Type.InputChars_Slip_Doing] 的状态数据
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-08-15
 */
class InputCharsSlipStateData : State.Data {
    var level0Key: Key? = null
    var level1Key: Key? = null
    var level2Key: Key? = null

    private var level2NextCharsValue: Map<Int, List<String>>? = null

    fun getLevel2NextChars(): Map<Int, List<String>>? {
        return this.level2NextCharsValue
    }

    fun setLevel2NextChars(level2NextChars: Collection<String>?) {
        val map = HashMap<Int, MutableList<String>>()

        level2NextChars?.forEach { text ->
            map.computeIfAbsent(text.length) { ArrayList() }.add(text)
        }
        this.level2NextCharsValue = map
    }
}