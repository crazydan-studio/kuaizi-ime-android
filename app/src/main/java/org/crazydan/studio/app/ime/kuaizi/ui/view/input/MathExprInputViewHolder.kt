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
import androidx.annotation.NonNull
import org.crazydan.studio.app.ime.kuaizi.R
import org.crazydan.studio.app.ime.kuaizi.common.utils.ViewUtils
import org.crazydan.studio.app.ime.kuaizi.core.input.InputViewData
import org.crazydan.studio.app.ime.kuaizi.ui.view.InputListViewReadonly

class MathExprInputViewHolder(@NonNull itemView: View) : InputViewHolder(itemView) {
    private val inputListView: InputListViewReadonly = itemView.findViewById(R.id.input_list)
    private val markerView: View = itemView.findViewById(R.id.marker)

    override fun bind(data: InputViewData) {
        super.bind(data)

        val inputs = data.inputs!!
        whenViewReady(this.inputListView) { view ->
            view.setPositionInParent(data.position)
            view.update(inputs, false)
        }

        whenViewReady(this.markerView) { view ->
            setBackgroundColorByAttrId(
                view,
                if (data.selected) R.attr.input_math_expr_border_highlight_color else R.attr.input_math_expr_border_color
            )
            ViewUtils.visible(view, inputs.isNotEmpty())
        }
    }
}
