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

import org.crazydan.studio.app.ime.kuaizi.core.input.CharInput
import org.crazydan.studio.app.ime.kuaizi.core.input.InputWord
import org.crazydan.studio.app.ime.kuaizi.core.keyboard.State
import org.crazydan.studio.app.ime.kuaizi.dict.Emojis
import java.util.ArrayList

/**
 * 表情选择 [State.Type.InputCandidate_Choose_Doing] 的状态数据
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-08-26
 */
class EmojiChooseStateData(
    input: CharInput,
    private val emojis: Emojis,
    pageSize: Int,
) : PagingStateData<InputWord>(input, pageSize) {

    private var group: String

    init {
        this.group = getGroups()[0]
    }

    override fun getPagingData(): List<InputWord> {
        return this.emojis.groups.getOrDefault(getGroup(), ArrayList())
    }

    fun getGroups(): List<String> {
        return ArrayList(this.emojis.groups.keys)
    }

    fun getGroup(): String {
        return this.group
    }

    fun setGroup(group: String?) {
        if (group != null) {
            this.group = group
            resetPageStart()
        }
    }
}