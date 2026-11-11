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

package org.crazydan.studio.app.ime.kuaizi.core.key

import org.crazydan.studio.app.ime.kuaizi.core.Key
import java.util.Objects

/**
 * 可细分类型的按键
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2024-12-30
 */
abstract class TypedKey<T : Enum<*>> protected constructor(builder: Builder<*, *, T>) : Key(builder) {
    /** 按键的类型 */
    @JvmField
    val type: T?

    init {
        this.type = builder.type
    }

    /** [TypedKey] 的构建器 */
    abstract class Builder<B : Builder<B, K, T>, K : TypedKey<T>, T : Enum<*>> protected constructor(
        cacheSize: Int,
    ) : Key.Builder<B, K>(cacheSize) {

        var type: T? = null

        // ===================== Start: 构建函数 ===================

        override fun hashCode(): Int {
            return Objects.hash(super.hashCode(), this.type)
        }

        override fun reset() {
            super.reset()

            this.type = null
        }

        // ===================== End: 构建函数 ===================

        // ===================== Start: 构建配置 ===================

        @Suppress("UNCHECKED_CAST")
        override fun from(key: K): B {
            return super.from(key).type(key.type!!) as B
        }

        /** @see TypedKey#type */
        @Suppress("UNCHECKED_CAST")
        fun type(type: T): B {
            this.type = type
            return this as B
        }

        fun type(): T? {
            return this.type
        }

        // ===================== End: 构建配置 ===================
    }
}