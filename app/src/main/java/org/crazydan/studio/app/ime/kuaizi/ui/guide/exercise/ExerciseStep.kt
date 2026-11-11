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
import java.util.Objects

open class ExerciseStep : InputMsgListener {
    private var name: String? = null
    private var content: String? = null
    private var action: Action? = null

    private var active: Boolean = false

    companion object {
        @JvmStatic
        fun createViewContent(data: ViewData, index: Int): String {
            val content = (if (index < 9) "0" else "") + (index + 1) + ". " + data.content

            return if (data.active) "<b>" + content + "</b>" else content
        }
    }

    fun createViewData(): ViewData {
        return ViewData(this)
    }

    // ================== Start: 链式调用 ==================

    fun name(name: String): ExerciseStep {
        this.name = name
        return this
    }

    fun content(content: String): ExerciseStep {
        this.content = content
        return this
    }

    fun action(action: Action): ExerciseStep {
        this.action = action
        return this
    }

    fun hasSameName(name: String?): Boolean {
        return Objects.equals(this.name, name)
    }

    fun isRunnable(): Boolean {
        return this.action != null
    }

    // ================== End: 链式调用 ==================

    override fun onMsg(msg: InputMsg) {
        this.action?.onMsg(msg)
    }

    fun reset() {
        this.active = false
    }

    fun activate() {
        this.active = true

        val action = this.action
        if (action is AutoAction) {
            action.start()
        }
    }

    fun interface Action : InputMsgListener

    interface AutoAction : Action {
        fun start()

        override fun onMsg(msg: InputMsg) {}
    }

    /** 最后一步 */
    open class Last(
        @JvmField val restartCallback: Runnable?,
        @JvmField val continueCallback: Runnable?,
    ) : ExerciseStep()

    class ViewData(
        @JvmField val name: String?,
        @JvmField val content: String?,

        /** 是否已激活 */
        @JvmField val active: Boolean,
        /** 是否为最后一个步骤 */
        @JvmField val last: Boolean,

        @JvmField val restartCallback: Runnable?,
        @JvmField val continueCallback: Runnable?,
    ) {
        constructor(step: ExerciseStep) : this(
            step.name,
            step.content,
            step.active,
            step is Last,
            if (step is Last) step.restartCallback else null,
            if (step is Last) step.continueCallback else null,
        )

        override fun equals(other: Any?): Boolean {
            if (this === other) {
                return true
            }
            if (other == null || javaClass != other.javaClass) {
                return false
            }

            val that = other as ViewData
            return this.active == that.active &&
                this.last == that.last &&
                Objects.equals(this.name, that.name) &&
                Objects.equals(this.content, that.content)
        }

        override fun hashCode(): Int {
            return Objects.hash(this.name, this.content, this.active, this.last)
        }
    }
}
