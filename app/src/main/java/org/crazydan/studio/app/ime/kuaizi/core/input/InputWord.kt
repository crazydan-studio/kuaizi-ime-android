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

package org.crazydan.studio.app.ime.kuaizi.core.input

import org.crazydan.studio.app.ime.kuaizi.common.Immutable
import java.util.Objects

/**
 * [字符输入][CharInput]对应的[输入字][CharInput.getWord]
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-07-08
 */
abstract class InputWord protected constructor(builder: Builder<*, *>) : Immutable(builder) {
    /** 对象 id，一般对应持久化的主键值 */
    @JvmField
    val id: Int?
    /** 值 */
    @JvmField
    val value: String?
    /** 字的权重 */
    @JvmField
    val weight: Int

    init {
        this.id = builder.id
        this.value = builder.value
        this.weight = builder.weight
    }

    override fun toString(): String {
        return this.value + "(" + this.id + ")"
    }

    /** [InputWord] 的构建器 */
    abstract class Builder<B : Builder<B, W>, W : InputWord> : Immutable.Builder<W>() {
        var id: Int? = null
        var value: String? = null
        var weight: Int = 0

        // ===================== Start: 构建函数 ===================

        override fun reset() {
            this.id = null
            this.value = null
            this.weight = 0
        }

        override fun hashCode(): Int {
            return Objects.hash(this.id, this.value, this.weight)
        }

        // ===================== End: 构建函数 ===================

        // ===================== Start: 构建配置 ===================

        /** @see InputWord#id */
        @Suppress("UNCHECKED_CAST")
        fun id(id: Int?): B {
            this.id = id
            return this as B
        }

        /** @see InputWord#value */
        @Suppress("UNCHECKED_CAST")
        fun value(value: String?): B {
            this.value = value
            return this as B
        }

        /** @see InputWord#weight */
        @Suppress("UNCHECKED_CAST")
        fun weight(weight: Int): B {
            this.weight = weight
            return this as B
        }

        // ===================== End: 构建配置 ===================
    }
}