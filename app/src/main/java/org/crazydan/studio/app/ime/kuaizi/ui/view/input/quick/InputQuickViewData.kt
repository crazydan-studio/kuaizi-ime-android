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

package org.crazydan.studio.app.ime.kuaizi.ui.view.input.quick

import org.crazydan.studio.app.ime.kuaizi.core.input.InputClip
import org.crazydan.studio.app.ime.kuaizi.core.input.completion.InputCompletion
import java.util.Objects

class InputQuickViewData internal constructor(
    @JvmField val type: Type?,
    @JvmField val data: Any?,
) {
    enum class Type {
        /** 剪贴板输入 */
        input_clip,
        /** 补全输入 */
        input_completion,
        /** 列表占位，用于添加至列表尾部，从而可使列表滚动超出实际的数据范围，以方便就近选择 */
        input_placeholder,
    }

    override fun equals(o: Any?): Boolean {
        if (this === o) {
            return true
        }
        if (o == null || javaClass != o.javaClass) {
            return false
        }

        val that = o as InputQuickViewData
        return this.type == that.type && Objects.equals(this.data, that.data)
    }

    override fun hashCode(): Int {
        return Objects.hash(this.type, this.data)
    }

    companion object {
        @JvmStatic
        fun from(dataList: List<*>?): List<InputQuickViewData> {
            if (dataList.isNullOrEmpty()) {
                return emptyList()
            }

            val result = dataList.map { data ->
                var type: Type? = null

                if (data is InputCompletion.ViewData) {
                    type = Type.input_completion
                } else if (data is InputClip) {
                    type = Type.input_clip
                }

                InputQuickViewData(type, data)
            }.toMutableList()

            // 在数据量大于 1 时，始终向尾部添加一条占位数据，以支持将最后一条数据滚动到视图顶部
            if (result.size > 1) {
                result.add(InputQuickViewData(Type.input_placeholder, null))
            }

            return result
        }
    }
}
