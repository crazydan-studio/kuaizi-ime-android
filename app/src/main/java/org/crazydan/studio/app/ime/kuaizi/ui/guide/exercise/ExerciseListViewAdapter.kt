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

package org.crazydan.studio.app.ime.kuaizi.ui.guide.exercise

import android.view.View
import android.view.ViewGroup
import androidx.annotation.NonNull
import org.crazydan.studio.app.ime.kuaizi.R
import org.crazydan.studio.app.ime.kuaizi.common.widget.recycler.RecyclerViewAdapter

class ExerciseListViewAdapter : RecyclerViewAdapter<Exercise.ViewData, ExerciseViewHolder>(ItemUpdatePolicy.differ) {

    override fun onBindViewHolder(@NonNull holder: ExerciseViewHolder, position: Int) {
        val item = getItem(position)!!

        holder.bind(item, position)
    }

    @NonNull
    override fun onCreateViewHolder(@NonNull parent: ViewGroup, viewType: Int): ExerciseViewHolder {
        return when (viewType) {
            VIEW_TYPE_FREE_MODE -> {
                val view = inflateItemView(parent, R.layout.guide_exercise_mode_free_view)
                ExerciseFreeViewHolder(view)
            }
            VIEW_TYPE_INTRODUCE_MODE -> {
                val view = inflateItemView(parent, R.layout.guide_exercise_mode_introduce_view)
                ExerciseIntroduceViewHolder(view)
            }
            else -> {
                val view = inflateItemView(parent, R.layout.guide_exercise_mode_normal_view)
                ExerciseViewHolder(view)
            }
        }
    }

    override fun getItemViewType(position: Int): Int {
        val item = getItem(position)!!

        return when (item.mode) {
            Exercise.Mode.free -> VIEW_TYPE_FREE_MODE
            Exercise.Mode.introduce -> VIEW_TYPE_INTRODUCE_MODE
            else -> VIEW_TYPE_NORMAL_MODE
        }
    }

    companion object {
        private const val VIEW_TYPE_FREE_MODE = 0
        private const val VIEW_TYPE_NORMAL_MODE = 1
        private const val VIEW_TYPE_INTRODUCE_MODE = 2
    }
}
