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

package org.crazydan.studio.app.ime.kuaizi.ui.view.input

import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.annotation.NonNull
import org.crazydan.studio.app.ime.kuaizi.R
import org.crazydan.studio.app.ime.kuaizi.common.utils.ScreenUtils
import org.crazydan.studio.app.ime.kuaizi.common.widget.recycler.RecyclerViewHolder
import org.crazydan.studio.app.ime.kuaizi.core.input.InputViewData
import java.util.function.BiConsumer

abstract class InputViewHolder(@NonNull itemView: View) : RecyclerViewHolder(itemView) {

    open fun bind(data: InputViewData) {
        addGapSpaceMargin(this.itemView, data.gapSpaces)
    }

    protected fun setSelectedBgColor(view: View, selected: Boolean) {
        val bgColor = if (selected) R.attr.input_selection_bg_color else R.attr.input_bg_color
        setBackgroundColorByAttrId(view, bgColor)
    }

    protected fun setSelectedTextColor(view: TextView, selected: Boolean) {
        val fgColor = if (selected) R.attr.input_selection_fg_color else R.attr.input_fg_color
        setTextColorByAttrId(view, fgColor)
    }

    protected fun addGapSpaceMargin(view: View, gapSpaces: FloatArray?) {
        val layout = view.layoutParams as ViewGroup.MarginLayoutParams

        withGapSpaces(gapSpaces) { left, right ->
            layout.leftMargin = left
            layout.rightMargin = right
        }
    }

    protected fun addGapSpacePadding(view: View, gapSpaces: FloatArray?) {
        withGapSpaces(gapSpaces) { left, right -> view.setPadding(left, 0, right, 0) }
    }

    private fun withGapSpaces(gapSpaces: FloatArray?, c: BiConsumer<Int, Int>) {
        val spaces = gapSpaces ?: floatArrayOf(0f, 0f)

        val margin = ScreenUtils.pxFromDimension(getContext(), R.dimen.gap_input_width)
        val left = Math.round(margin * spaces[0])
        val right = Math.round(margin * spaces[1])

        c.accept(left, right)
    }
}
