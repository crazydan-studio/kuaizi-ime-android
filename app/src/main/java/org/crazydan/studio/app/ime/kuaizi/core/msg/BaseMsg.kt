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

import java.util.Objects

import org.crazydan.studio.app.ime.kuaizi.common.Immutable

/**
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2024-12-11
 */
abstract class BaseMsg<T, D> protected constructor(builder: Builder<*, *, T, D>) : Immutable(builder) {
    /** 消息类型 */
    @JvmField
    val type: T

    /** 消息所携带的数据 */
    private val data: D

    init {
        this.type = builder.type!!
        this.data = builder.data as D
    }

    /** 用于自动做 [data] 的类型转换 */
    @Suppress("UNCHECKED_CAST")
    fun <DD : D> data(): DD {
        return this.data as DD
    }

    /** [BaseMsg] 构建器 */
    abstract class Builder<B : Builder<B, I, T, D>, I : BaseMsg<T, D>, T, D> : Immutable.Builder<I>() {
        var type: T? = null
        var data: D? = null

        // ===================== Start: 构建函数 ===================

        override fun reset() {
            this.type = null
            this.data = null
        }

        override fun hashCode(): Int {
            return Objects.hash(this.type, this.data)
        }

        // ===================== End: 构建函数 ===================

        // ===================== Start: 按键配置 ===================

        /** @see BaseMsg#type */
        @Suppress("UNCHECKED_CAST")
        fun type(type: T): B {
            this.type = type
            return this as B
        }

        /** @see BaseMsg#data */
        @Suppress("UNCHECKED_CAST")
        fun data(data: D): B {
            this.data = data
            return this as B
        }

        // ===================== End: 按键配置 ===================
    }
}