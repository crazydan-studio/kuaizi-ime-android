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
import android.widget.TextView
import androidx.annotation.NonNull
import org.crazydan.studio.app.ime.kuaizi.R
import org.crazydan.studio.app.ime.kuaizi.common.widget.recycler.RecyclerViewHolder
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsg
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgListener
import org.crazydan.studio.app.ime.kuaizi.ui.common.ImeSupportEditText

open class ExerciseViewHolder(@NonNull itemView: View) : RecyclerViewHolder(itemView), InputMsgListener {
    @JvmField
    protected val titleView: TextView = itemView.findViewById(R.id.title)
    @JvmField
    protected val editorView: ImeSupportEditText = itemView.findViewById(R.id.editor)

    @JvmField
    protected val stepListView: ExerciseStepListView = itemView.findViewById(R.id.step_list)

    override fun onMsg(msg: InputMsg) {
        this.editorView.onMsg(msg)
    }

    /** 视图与数据的初始绑定 */
    open fun bind(data: Exercise.ViewData, position: Int) {
        whenViewReady(this.titleView) { view ->
            val title = Exercise.createViewTitle(data.title, position)
            view.setText(title)
        }

        resetEditorView(data)
        updateSteps(data)
    }

    /** 激活指定位置的步骤 */
    open fun activateStep(data: Exercise.ViewData, stepIndex: Int, needToReset: Boolean) {
        if (needToReset) {
            resetEditorView(data)
        }
        updateSteps(data)

        this.stepListView.scrollTo(stepIndex)

        // Note: 捕获输入焦点必须在 ExerciseView 视图就绪后进行，而不能在初始绑定时，
        // 否则，其会迟滞页面的滚动，容易造成实际激活的页与选定的不一致
        focusOnEditor()
    }

    /** 更新步骤视图 */
    fun updateSteps(data: Exercise.ViewData) {
        whenViewReady(this.stepListView) { view ->
            view.update(data)
        }
    }

    protected fun focusOnEditor() {
        whenViewReady(this.editorView) { view ->
            view.requestFocus()
        }
    }

    protected fun resetEditorView(data: Exercise.ViewData) {
        whenViewReady(this.editorView) { view ->
            val text = data.sampleText
            view.setText(text)
            // 将光标移到内容尾部
            view.setSelection(if (text != null) text.length else 0)
        }
    }
}
