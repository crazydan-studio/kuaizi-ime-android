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
import org.crazydan.studio.app.ime.kuaizi.ui.view.input.quick.InputClipViewHolder
import org.crazydan.studio.app.ime.kuaizi.ui.view.input.quick.InputCompletionViewHolder
import org.crazydan.studio.app.ime.kuaizi.ui.view.input.quick.InputQuickPlaceholderViewHolder
import org.crazydan.studio.app.ime.kuaizi.ui.view.input.quick.InputQuickViewData
import org.crazydan.studio.app.ime.kuaizi.ui.view.input.quick.InputQuickViewHolder

class InputQuickListViewAdapter : RecyclerViewAdapter<InputQuickViewData, InputQuickViewHolder>(ItemUpdatePolicy.differ) {

    override fun onBindViewHolder(@NonNull holder: InputQuickViewHolder, position: Int) {
        val item = getItem(position)!!

        holder.bind(item.data!!)
    }

    override fun getItemViewType(position: Int): Int {
        val item = getItem(position)!!

        return when (item.type) {
            InputQuickViewData.Type.input_completion -> VIEW_TYPE_COMPLETION
            InputQuickViewData.Type.input_clip -> VIEW_TYPE_CLIP
            else -> VIEW_TYPE_PLACEHOLDER
        }
    }

    @NonNull
    override fun onCreateViewHolder(@NonNull parent: ViewGroup, viewType: Int): InputQuickViewHolder {
        return when (viewType) {
            VIEW_TYPE_COMPLETION -> {
                val view = inflateItemView(parent, R.layout.input_completion_view)
                InputCompletionViewHolder(view)
            }
            VIEW_TYPE_CLIP -> {
                val view = inflateItemView(parent, R.layout.input_clip_view)
                InputClipViewHolder(view)
            }
            else -> {
                val view = inflateItemView(parent, R.layout.input_quick_placeholder_view)
                InputQuickPlaceholderViewHolder(view)
            }
        }
    }

    companion object {
        private const val VIEW_TYPE_PLACEHOLDER = -1
        private const val VIEW_TYPE_COMPLETION = 0
        private const val VIEW_TYPE_CLIP = 1
    }
}
