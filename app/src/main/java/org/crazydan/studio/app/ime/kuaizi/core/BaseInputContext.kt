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

package org.crazydan.studio.app.ime.kuaizi.core

import org.crazydan.studio.app.ime.kuaizi.IMEditorDict
import org.crazydan.studio.app.ime.kuaizi.common.Immutable
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsg
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgListener
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgType
import java.util.Objects

/**
 * [Inputboard] 与 [Keyboard] 的上下文基类
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2024-12-15
 */
abstract class BaseInputContext protected constructor(builder: Builder<*, *>) : Immutable(builder) {
    @JvmField
    val dict: IMEditorDict?

    /** 当前正在处理的 [InputList]，可在 [Inputboard] 或 [Keyboard] 内直接修改其输入 */
    @JvmField
    val inputList: InputList?

    /** 接收 [Inputboard] 或 [Keyboard] 所发送的 [InputMsg] 消息的监听器 */
    @JvmField
    protected val listener: InputMsgListener?

    init {
        this.dict = builder.dict
        this.inputList = builder.inputList
        this.listener = builder.listener
    }

    /** 发送 [InputMsg] 消息 */
    fun fireInputMsg(type: InputMsgType) {
        fireInputMsg(type, InputMsgData())
    }

    /** 发送 [InputMsg] 消息 */
    fun fireInputMsg(type: InputMsgType, input: Input?) {
        fireInputMsg(type, null, input)
    }

    /** 发送 [InputMsg] 消息 */
    fun fireInputMsg(type: InputMsgType, key: Key?, input: Input?) {
        val data = InputMsgData(key, input)

        fireInputMsg(type, data)
    }

    /** 触发 [InputMsg] 消息 */
    fun fireInputMsg(msgType: InputMsgType, msgData: InputMsgData) {
        val msg = InputMsg.build { b -> b.type(msgType).data(msgData) }

        this.listener!!.onMsg(msg)
    }

    /** [BaseInputContext] 的构建器 */
    abstract class Builder<B : Builder<B, I>, I : BaseInputContext> protected constructor(cacheSize: Int) :
        Immutable.CachableBuilder<I>(cacheSize) {

        var dict: IMEditorDict? = null
        var inputList: InputList? = null
        var listener: InputMsgListener? = null

        // ===================== Start: 构建函数 ===================

        @Suppress("UNCHECKED_CAST")
        override fun doCopy(source: I) {
            super.doCopy(source)

            dict(source.dict).inputList(source.inputList).listener(source.listener) as B
        }

        override fun reset() {
            this.dict = null
            this.inputList = null
            this.listener = null
        }

        override fun hashCode(): Int {
            // Note: InputList 与 InputMsgListener 采用其引用值，
            // 因为，在上下文使用过程中，二者的实例不会发生变化，可以更好地复用
            return Objects.hash(
                System.identityHashCode(this.dict),
                System.identityHashCode(this.inputList),
                System.identityHashCode(this.listener)
            )
        }

        // ===================== End: 构建函数 ===================

        // ===================== Start: 构建配置 ===================

        /** @see BaseInputContext#dict */
        @Suppress("UNCHECKED_CAST")
        fun dict(dict: IMEditorDict?): B {
            this.dict = dict
            return this as B
        }

        /** @see BaseInputContext#inputList */
        @Suppress("UNCHECKED_CAST")
        fun inputList(inputList: InputList?): B {
            this.inputList = inputList
            return this as B
        }

        /** @see BaseInputContext#listener */
        @Suppress("UNCHECKED_CAST")
        fun listener(listener: InputMsgListener?): B {
            this.listener = listener
            return this as B
        }

        // ===================== End: 构建配置 ===================
    }
}