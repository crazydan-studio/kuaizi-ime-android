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

package org.crazydan.studio.app.ime.kuaizi.common.widget

import android.text.Editable
import android.view.inputmethod.ExtractedTextRequest
import android.view.inputmethod.InputConnection
import android.widget.EditText
import java.util.function.BiFunction

/**
 * 编辑的选区信息，包含选区的起始位置以及被选中的[内容][content]
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-10-22
 */
class EditorSelection(
    start: Int,
    end: Int,
    contentGetter: BiFunction<Int, Int, CharSequence>,
) {
    /** 选区的起点位置，其始终小于 [end] */
    @JvmField
    val start: Int
    /** 选区的终点位置，其始终大于 [start] */
    @JvmField
    val end: Int
    /** 是否为反向选择，即，实际的起点位置大于终点位置 */
    @JvmField
    val reversed: Boolean

    /** 在从 [start] 至 [end] 的选区范围内的已选中内容，其可能为空，即，未选中内容 */
    @JvmField
    val content: CharSequence?

    init {
        this.start = Math.min(start, end)
        this.end = Math.max(start, end)
        this.reversed = start > end

        this.content = contentGetter.apply(this.start, this.end)
    }

    /** 还原对 [EditorSelection] 选区的变更 */
    class ChangeRevertion(
        @JvmField val before: EditorSelection,
        @JvmField val after: EditorSelection,
    )

    companion object {
        @JvmStatic
        fun from(ic: InputConnection): EditorSelection {
            // https://stackoverflow.com/questions/40521324/selection-using-android-ime#answer-58778722
            // Note: ExtractedText#text 为当前编辑器的全部内容
            val extractedText = ic.getExtractedText(ExtractedTextRequest(), 0)

            return EditorSelection(
                extractedText.selectionStart,
                extractedText.selectionEnd
            ) { _, _ -> ic.getSelectedText(InputConnection.GET_TEXT_WITH_STYLES) }
        }

        @JvmStatic
        fun from(editText: EditText): EditorSelection {
            val editable: Editable = editText.text

            return EditorSelection(editText.selectionStart, editText.selectionEnd) { s, e ->
                editable.subSequence(s, e)
            }
        }
    }
}