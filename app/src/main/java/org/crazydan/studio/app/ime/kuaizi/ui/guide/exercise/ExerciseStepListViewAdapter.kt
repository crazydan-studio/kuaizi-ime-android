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
import org.crazydan.studio.app.ime.kuaizi.ui.guide.KeyImageRender

class ExerciseStepListViewAdapter : RecyclerViewAdapter<ExerciseStep.ViewData, ExerciseStepViewHolder>(ItemUpdatePolicy.differ) {

    private var keyImageRender: KeyImageRender? = null

    fun setKeyImageRender(keyImageRender: KeyImageRender?) {
        this.keyImageRender = keyImageRender
    }

    override fun onBindViewHolder(@NonNull holder: ExerciseStepViewHolder, position: Int) {
        val item = getItem(position)!!

        holder.bind(this.keyImageRender, item, position)
    }

    @NonNull
    override fun onCreateViewHolder(@NonNull parent: ViewGroup, viewType: Int): ExerciseStepViewHolder {
        if (viewType == VIEW_TYPE_LAST) {
            val view = inflateItemView(parent, R.layout.guide_exercise_step_last_view)
            return ExerciseStepLastViewHolder(view)
        }

        val view = inflateItemView(parent, R.layout.guide_exercise_step_normal_view)
        return ExerciseStepViewHolder(view)
    }

    override fun getItemViewType(position: Int): Int {
        val item = getItem(position)!!

        return if (item.last) VIEW_TYPE_LAST else VIEW_TYPE_NORMAL
    }

    /** 指定位置是否为最后一步 */
    fun isLastStep(position: Int): Boolean {
        if (position < itemCount) {
            return getItem(position)!!.last
        }
        return false
    }

    companion object {
        private const val VIEW_TYPE_NORMAL = 0
        private const val VIEW_TYPE_LAST = 1
    }
}
