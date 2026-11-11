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

import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsg
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgListener
import org.crazydan.studio.app.ime.kuaizi.ui.guide.exercise.msg.ExerciseMsg
import org.crazydan.studio.app.ime.kuaizi.ui.guide.exercise.msg.ExerciseMsgData
import org.crazydan.studio.app.ime.kuaizi.ui.guide.exercise.msg.ExerciseMsgListener
import org.crazydan.studio.app.ime.kuaizi.ui.guide.exercise.msg.ExerciseMsgType
import org.crazydan.studio.app.ime.kuaizi.ui.guide.exercise.msg.data.ExerciseListStartDoneMsgData

class ExerciseList : InputMsgListener, ExerciseMsgListener {
    private var exercises: List<Exercise>? = null

    /** 已激活的 [Exercise] */
    private var active: Exercise? = null
    private var listener: ExerciseMsgListener? = null

    fun get(index: Int): Exercise {
        return this.exercises!![index]
    }

    /** 激活指定位置的 [Exercise] */
    fun activateAt(index: Int) {
        if (this.active != null) {
            this.active!!.setListener(null)
        }

        this.active = get(index)
        this.active!!.setListener(this)
        this.active!!.restart()
    }

    /** 启动练习 */
    fun start(exercises: List<Exercise>) {
        this.exercises = exercises

        val msgData = ExerciseListStartDoneMsgData(exercises)
        val msg = ExerciseMsg(ExerciseMsgType.List_Start_Done, msgData)
        onMsg(msg)
    }

    // ================ Start: 消息处理 =================

    fun setListener(listener: ExerciseMsgListener) {
        this.listener = listener
    }

    override fun onMsg(msg: InputMsg) {
        this.active?.onMsg(msg)
    }

    override fun onMsg(msg: ExerciseMsg) {
        this.listener!!.onMsg(msg)
    }

    // ================ End: 消息处理 =================
}
