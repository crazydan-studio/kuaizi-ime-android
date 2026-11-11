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

import org.crazydan.studio.app.ime.kuaizi.common.log.Logger
import org.crazydan.studio.app.ime.kuaizi.core.Key
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsg
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgListener
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgType
import org.crazydan.studio.app.ime.kuaizi.ui.guide.KeyImageRender
import org.crazydan.studio.app.ime.kuaizi.ui.guide.exercise.msg.ExerciseMsg
import org.crazydan.studio.app.ime.kuaizi.ui.guide.exercise.msg.ExerciseMsgData
import org.crazydan.studio.app.ime.kuaizi.ui.guide.exercise.msg.ExerciseMsgListener
import org.crazydan.studio.app.ime.kuaizi.ui.guide.exercise.msg.ExerciseMsgType
import org.crazydan.studio.app.ime.kuaizi.ui.guide.exercise.msg.data.ExerciseStepStartDoneMsgData
import java.util.ArrayList

open class Exercise internal constructor(
    private val mode: Mode,
    private val title: String,
    private val keyImageRender: KeyImageRender?,
) : InputMsgListener {

    @JvmField
    protected val log: Logger = Logger.getLogger(javaClass)

    enum class Mode {
        /** 自由模式 */
        free,
        /** 互动模式 */
        normal,
        /** 介绍模式，无互动 */
        introduce,
    }

    private val steps: MutableList<ExerciseStep> = ArrayList()

    /** 输入框内的演示内容 */
    private var sampleText: String? = null

    private var xInputPadEnabled: Boolean = false
    private var currentStep: ExerciseStep? = null
    private var listener: ExerciseMsgListener? = null

    fun getMode(): Mode {
        return this.mode
    }

    fun getTitle(): String {
        return this.title
    }

    fun isXInputPadEnabled(): Boolean {
        return this.xInputPadEnabled
    }

    fun enableXInputPad() {
        this.xInputPadEnabled = true
    }

    fun setSampleText(sampleText: String?) {
        this.sampleText = sampleText
    }

    fun createViewData(): ViewData {
        return ViewData(this)
    }

    /** 在模板参数为 [Key] 时，自动转换为 &lt;img/&gt; 图片标签 */
    fun newStep(content: String, vararg args: Any?): ExerciseStep {
        val step = ExerciseStep()
        addStep(0, step)

        if (args.isNotEmpty()) {
            val mapped = args.map { arg ->
                if (arg is Key) {
                    "<img src=\"" + this.keyImageRender!!.withKey(arg) + "\"/>"
                } else {
                    arg
                }
            }.toTypedArray()
            step.content(String.format(content, *mapped))
        } else {
            step.content(content)
        }
        return step
    }

    fun newStep(args: Array<Any?>): ExerciseStep {
        return newStep(args[0] as String, *args.copyOfRange(1, args.size))
    }

    fun addStep(step: ExerciseStep) {
        addStep(0, step)
    }

    fun addStep(offset: Int, step: ExerciseStep) {
        val index = this.steps.size + offset
        this.steps.add(index, step)
    }

    // ================ Start: 驱动练习 ================

    fun restart() {
        this.currentStep = null
        for (step in this.steps) {
            step.reset()
        }

        gotoNextStep()
    }

    fun gotoStep(name: String) {
        val step = getRunnableStep(name)
        gotoStep(step)
    }

    fun gotoNextStep() {
        val step = getNextRunnableStep(this.currentStep)
        gotoStep(step)
    }

    private fun gotoStep(step: ExerciseStep?) {
        val restarted = this.currentStep == null
        this.currentStep?.reset()

        this.currentStep = step
        this.currentStep?.activate()

        on_Step_Start_Done_Msg(this.currentStep, restarted)
    }

    private fun getRunnableStep(name: String?): ExerciseStep? {
        for (step in this.steps) {
            if (step.hasSameName(name) && step.isRunnable()) {
                return step
            }
        }
        return null
    }

    private fun getNextRunnableStep(prev: ExerciseStep?): ExerciseStep? {
        val start = this.steps.indexOf(prev)
        for (i in start + 1 until this.steps.size) {
            val step = this.steps[i]
            if (step.isRunnable()) {
                return step
            }
        }
        return null
    }

    // ================ End: 驱动练习 ================

    // ================ Start: 消息处理 =================

    fun setListener(listener: ExerciseMsgListener?) {
        this.listener = listener
    }

    override fun onMsg(msg: InputMsg) {
        val current = this.currentStep
        if (current == null) {
            return
        }

        val key = msg.data<InputMsgData>().key

        when (msg.type) {
            InputMsgType.InputChars_Input_Doing -> {
                if (key == null || key.value == null) {
                    return
                }
            }
            InputMsgType.Keyboard_State_Change_Done -> {
                if (key == null) {
                    return
                }
            }
            InputMsgType.Editor_Range_Select_Doing,
            InputMsgType.Editor_Cursor_Move_Doing,
            InputMsgType.InputList_Committed_Revoke_Doing,
            InputMsgType.Editor_Edit_Doing,
            InputMsgType.Keyboard_Switch_Done,
            InputMsgType.Keyboard_XPad_Simulation_Terminated,
            InputMsgType.InputList_Commit_Doing,
            InputMsgType.InputCandidate_Choose_Done,
            InputMsgType.InputCandidate_Choose_Doing,
            InputMsgType.InputChars_Input_Done -> {
                // ignore
            }
            else -> {
                return
            }
        }

        this.log.beginTreeLog("Dispatch %s to %s") {
            arrayOf<Any?>(msg.javaClass.simpleName, current.javaClass.simpleName)
        }

        current.onMsg(msg)

        this.log.endTreeLog()
    }

    private fun on_Step_Start_Done_Msg(step: ExerciseStep?, restarted: Boolean) {
        if (this.listener == null) {
            return
        }

        val stepIndex = this.steps.indexOf(step)
        val msgData = ExerciseStepStartDoneMsgData(this, stepIndex, restarted)
        val msg = ExerciseMsg(ExerciseMsgType.Step_Start_Done, msgData)
        this.listener!!.onMsg(msg)
    }

    // ================ End: 消息处理 =================

    class ViewData internal constructor(
        @JvmField val keyImageRender: KeyImageRender?,

        @JvmField val mode: Mode,
        @JvmField val title: String,
        /** 输入框内的演示内容 */
        @JvmField val sampleText: String?,

        @JvmField val steps: List<ExerciseStep.ViewData>,
    ) {
        constructor(exercise: Exercise) : this(
            exercise.keyImageRender,
            exercise.mode,
            exercise.title,
            exercise.sampleText,
            exercise.steps.map { it.createViewData() },
        )
    }

    companion object {
        @JvmStatic
        fun free(title: String): Exercise {
            return Exercise(Mode.free, title, null)
        }

        @JvmStatic
        fun normal(title: String, keyImageRender: KeyImageRender?): Exercise {
            return Exercise(Mode.normal, title, keyImageRender)
        }

        @JvmStatic
        fun introduce(title: String, keyImageRender: KeyImageRender?): Exercise {
            return Exercise(Mode.introduce, title, keyImageRender)
        }

        @JvmStatic
        fun createViewTitle(title: String, index: Int): String {
            return (if (index < 9) "0" else "") + (index + 1) + ". " + title
        }
    }
}
