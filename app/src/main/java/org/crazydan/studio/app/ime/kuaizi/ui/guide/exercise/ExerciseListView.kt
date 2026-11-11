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

import android.content.Context
import android.util.AttributeSet
import androidx.annotation.NonNull
import androidx.annotation.Nullable
import org.crazydan.studio.app.ime.kuaizi.common.widget.recycler.RecyclerPageView
import org.crazydan.studio.app.ime.kuaizi.common.widget.recycler.RecyclerViewLinearLayoutManager
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsg
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgListener
import org.crazydan.studio.app.ime.kuaizi.ui.guide.exercise.msg.ExerciseMsg
import org.crazydan.studio.app.ime.kuaizi.ui.guide.exercise.msg.ExerciseMsgListener
import org.crazydan.studio.app.ime.kuaizi.ui.guide.exercise.msg.ExerciseMsgType
import org.crazydan.studio.app.ime.kuaizi.ui.guide.exercise.msg.ExerciseViewMsg
import org.crazydan.studio.app.ime.kuaizi.ui.guide.exercise.msg.ExerciseViewMsgListener
import org.crazydan.studio.app.ime.kuaizi.ui.guide.exercise.msg.data.ExerciseListStartDoneMsgData
import org.crazydan.studio.app.ime.kuaizi.ui.guide.exercise.msg.data.ExerciseStepStartDoneMsgData

class ExerciseListView(
    @NonNull context: Context,
    @Nullable attrs: AttributeSet?,
) : RecyclerPageView<ExerciseListViewAdapter, Exercise.ViewData>(context, attrs),
    InputMsgListener, ExerciseMsgListener {

    private var listener: ExerciseViewMsgListener? = null

    init {
        addPageActiveListener { onPageActive(it) }
    }

    override fun createAdapter(): ExerciseListViewAdapter {
        return ExerciseListViewAdapter()
    }

    override fun createLayoutManager(context: Context): LayoutManager {
        return RecyclerViewLinearLayoutManager(context)
    }

    /** 更新视图 */
    fun update(exercises: List<Exercise>) {
        getAdapter().updateItems(exercises.map { it.createViewData() }.toMutableList())
    }

    // ================ Start: 消息处理 =================

    fun setListener(listener: ExerciseViewMsgListener) {
        this.listener = listener
    }

    override fun onMsg(msg: InputMsg) {
        val holder = getActivePageViewHolder<ExerciseViewHolder>()
        holder.onMsg(msg)
    }

    override fun onMsg(msg: ExerciseMsg) {
        when (msg.type) {
            ExerciseMsgType.List_Start_Done -> {
                val data = msg.data as ExerciseListStartDoneMsgData
                update(data.exercises)
            }
            ExerciseMsgType.Step_Start_Done -> {
                val data = msg.data as ExerciseStepStartDoneMsgData

                val holder = getActivePageViewHolder<ExerciseViewHolder>()
                holder.activateStep(data.exercise.createViewData(), data.stepIndex, data.restarted)
            }
            ExerciseMsgType.Theme_Update_Done -> {
                // ignore
            }
        }
    }

    private fun onPageActive(position: Int) {
        val msg = ExerciseViewMsg(position)
        this.listener!!.onMsg(msg)
    }

    // ================ End: 消息处理 =================
}
