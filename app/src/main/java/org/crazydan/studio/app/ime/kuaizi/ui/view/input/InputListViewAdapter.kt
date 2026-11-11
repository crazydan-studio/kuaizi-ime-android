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
import androidx.annotation.NonNull
import org.crazydan.studio.app.ime.kuaizi.R
import org.crazydan.studio.app.ime.kuaizi.common.widget.recycler.RecyclerViewAdapter
import org.crazydan.studio.app.ime.kuaizi.core.input.InputViewData

class InputListViewAdapter : RecyclerViewAdapter<InputViewData, InputViewHolder>(ItemUpdatePolicy.differ) {

    override fun onBindViewHolder(@NonNull holder: InputViewHolder, position: Int) {
        val item = getItem(position)!!
        holder.bind(item)
    }

    override fun getItemViewType(position: Int): Int {
        val item = getItem(position)!!

        return when (item.type) {
            InputViewData.Type.Gap -> VIEW_TYPE_GAP_INPUT
            InputViewData.Type.Space -> VIEW_TYPE_SPACE_INPUT
            InputViewData.Type.MathExpr -> VIEW_TYPE_MATH_EXPR_INPUT
            else -> VIEW_TYPE_CHAR_INPUT
        }
    }

    @NonNull
    override fun onCreateViewHolder(@NonNull parent: ViewGroup, viewType: Int): InputViewHolder {
        return when (viewType) {
            VIEW_TYPE_GAP_INPUT -> {
                val view = inflateItemView(parent, R.layout.input_gap_view)
                GapInputViewHolder(view)
            }
            VIEW_TYPE_SPACE_INPUT -> {
                val view = inflateItemView(parent, R.layout.input_space_view)
                SpaceInputViewHolder(view)
            }
            VIEW_TYPE_MATH_EXPR_INPUT -> {
                val view = inflateItemView(parent, R.layout.input_math_expr_view)
                MathExprInputViewHolder(view)
            }
            else -> {
                val view = inflateItemView(parent, R.layout.input_char_view)
                CharInputViewHolder(view)
            }
        }
    }

    companion object {
        private const val VIEW_TYPE_CHAR_INPUT = 0
        private const val VIEW_TYPE_GAP_INPUT = 1
        private const val VIEW_TYPE_SPACE_INPUT = 2
        private const val VIEW_TYPE_MATH_EXPR_INPUT = 3
    }
}
