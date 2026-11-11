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

package org.crazydan.studio.app.ime.kuaizi.core.msg

import java.util.List
import java.util.Objects
import java.util.function.Consumer

import org.crazydan.studio.app.ime.kuaizi.core.Input
import org.crazydan.studio.app.ime.kuaizi.core.InputFactory
import org.crazydan.studio.app.ime.kuaizi.core.InputList
import org.crazydan.studio.app.ime.kuaizi.core.Key
import org.crazydan.studio.app.ime.kuaizi.core.KeyFactory
import org.crazydan.studio.app.ime.kuaizi.core.Keyboard

/**
 * [Keyboard] 和 [InputList] 所发送的消息
 * <p/>
 * 输入状态变更相关的消息
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2024-12-11
 */
class InputMsg private constructor(builder: Builder) : BaseMsg<InputMsgType, InputMsgData>(builder) {
    /** 用于重新布局 [Key] */
    @JvmField
    val keyFactory: KeyFactory?
    /** 用于重新布局 [Input] */
    @JvmField
    val inputFactory: InputFactory?

    /** 输入列表状态 */
    @JvmField
    val inputList: InputListState?

    /** 快捷输入数据 */
    @JvmField
    val inputQuickList: List<*>?

    init {
        this.keyFactory = builder.keyFactory
        this.inputFactory = builder.inputFactory

        this.inputList = builder.inputList
        this.inputQuickList = builder.inputQuickList
    }

    class InputListState(
        @JvmField val frozen: Boolean,
        @JvmField val empty: Boolean,
        @JvmField val canCancelClean: Boolean,
    ) {
        override fun hashCode(): Int {
            return Objects.hash(this.frozen, this.empty, this.canCancelClean)
        }
    }

    /** [InputMsg] 的构建器 */
    class Builder : BaseMsg.Builder<Builder, InputMsg, InputMsgType, InputMsgData>() {
        var keyFactory: KeyFactory? = null
        var inputFactory: InputFactory? = null

        var inputList: InputListState? = null
        var inputQuickList: List<*>? = null

        // ===================== Start: 构建函数 ===================

        override fun build(): InputMsg {
            return InputMsg(this)
        }

        override fun reset() {
            super.reset()

            this.keyFactory = null
            this.inputFactory = null
            this.inputList = null
            this.inputQuickList = null
        }

        override fun hashCode(): Int {
            return Objects.hash(
                super.hashCode(),
                this.keyFactory,
                this.inputFactory,
                this.inputList,
                this.inputQuickList
            )
        }

        // ===================== End: 构建函数 ===================

        // ===================== Start: 构建配置 ===================

        /** @see InputMsg#keyFactory */
        fun keyFactory(keyFactory: KeyFactory?): Builder {
            this.keyFactory = keyFactory
            return this
        }

        /** @see InputMsg#inputFactory */
        fun inputFactory(inputFactory: InputFactory?): Builder {
            this.inputFactory = inputFactory
            return this
        }

        /** @see InputMsg#inputList */
        fun inputList(inputList: InputList, canCancelCleanInputList: Boolean): Builder {
            this.inputList = InputListState(
                inputList.isFrozen(),
                inputList.isEmpty(),
                canCancelCleanInputList
            )
            return this
        }

        /** @see InputMsg#inputQuickList */
        fun inputQuickList(inputQuickList: List<*>?): Builder {
            this.inputQuickList = inputQuickList
            return this
        }

        // ===================== End: 构建配置 ===================
    }

    companion object {
        private val builder = Builder()

        /** 构建 [InputMsg] */
        @JvmStatic
        fun build(c: Consumer<Builder>): InputMsg {
            return org.crazydan.studio.app.ime.kuaizi.common.Immutable.Builder.build(builder, c)
        }
    }
}