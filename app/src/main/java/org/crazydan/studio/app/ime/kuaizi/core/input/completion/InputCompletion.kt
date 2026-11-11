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

package org.crazydan.studio.app.ime.kuaizi.core.input.completion

import org.crazydan.studio.app.ime.kuaizi.core.Input
import org.crazydan.studio.app.ime.kuaizi.core.input.CharInput
import org.crazydan.studio.app.ime.kuaizi.core.input.InputViewData
import java.util.Objects

/**
 * [输入补全][InputCompletions]的内容
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-10-12
 */
class InputCompletion {
    /** 补全的输入列表 */
    @JvmField
    val inputs: MutableList<CharInput> = ArrayList()

    override fun toString(): String {
        return this.inputs.joinToString(" ") { it.toString() }
    }

    /** 输入补全的视图数据 */
    class ViewData(@JvmField val inputs: List<CharInputViewData>) {

        override fun equals(o: Any?): Boolean {
            if (this === o) {
                return true
            }
            if (o == null || javaClass != o.javaClass) {
                return false
            }

            val that = o as ViewData
            return Objects.equals(this.inputs, that.inputs)
        }

        override fun hashCode(): Int {
            return Objects.hashCode(this.inputs)
        }

        companion object {
            @JvmStatic
            fun create(completion: InputCompletion, option: Input.Option?): ViewData {
                val inputs = completion.inputs.map { input ->
                    val textAndSpell = InputViewData.getInputTextAndSpell(input, option)

                    CharInputViewData(textAndSpell[0], textAndSpell[1])
                }

                return ViewData(inputs)
            }
        }
    }

    /** 输入补全的 输入视图数据 */
    class CharInputViewData(
        @JvmField val text: String?,
        @JvmField val spell: String?,
    ) {

        override fun equals(o: Any?): Boolean {
            if (this === o) {
                return true
            }
            if (o == null || javaClass != o.javaClass) {
                return false
            }

            val that = o as CharInputViewData
            return Objects.equals(this.text, that.text) && Objects.equals(this.spell, that.spell)
        }

        override fun hashCode(): Int {
            return Objects.hash(this.text, this.spell)
        }
    }
}