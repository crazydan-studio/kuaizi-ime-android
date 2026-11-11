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

package org.crazydan.studio.app.ime.kuaizi.dict

import org.crazydan.studio.app.ime.kuaizi.core.input.InputWord
import org.crazydan.studio.app.ime.kuaizi.core.input.word.PinyinWord

/**
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-10-09
 */
class UserInputData(
    @JvmField val phrases: List<List<PinyinWord>>,
    @JvmField val emojis: List<InputWord>,
    @JvmField val latins: List<String>,
) {

    fun isEmpty(): Boolean {
        return this.phrases.isEmpty() && this.emojis.isEmpty() && this.latins.isEmpty()
    }
}