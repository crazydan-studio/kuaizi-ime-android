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

import org.crazydan.studio.app.ime.kuaizi.common.Immutable
import org.crazydan.studio.app.ime.kuaizi.core.Key
import org.crazydan.studio.app.ime.kuaizi.dict.Symbol
import java.util.Objects
import java.util.function.Consumer

/**
 * [标点符号][Symbol]按键
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-08-29
 */
class SymbolKey protected constructor(builder: Builder) : Key(builder) {

    @JvmField
    val symbol: Symbol?

    init {
        this.symbol = builder.symbol
    }

    override fun toString(): String {
        return this.symbol!!.toString()
    }

    /** [SymbolKey] 的构建器 */
    class Builder internal constructor() : Key.Builder<Builder, SymbolKey>(0) {

        var symbol: Symbol? = null

        // ===================== Start: 构建函数 ===================

        override fun doBuild(): SymbolKey {
            value(this.symbol!!.value)
            label(value())

            return SymbolKey(this)
        }

        override fun hashCode(): Int {
            return Objects.hash(super.hashCode(), this.symbol)
        }

        override fun reset() {
            super.reset()

            this.symbol = null
        }

        // ===================== End: 构建函数 ===================

        // ===================== Start: 构建配置 ===================

        /** @see SymbolKey#symbol */
        fun symbol(symbol: Symbol): Builder {
            this.symbol = symbol
            return this
        }

        // ===================== End: 构建配置 ===================

        companion object {
            @JvmField
            val noop: Consumer<Builder> = Consumer { }
        }
    }

    companion object {
        private val builder = Builder()

        /** 构建 [SymbolKey] */
        @JvmStatic
        fun build(c: Consumer<Builder>): SymbolKey {
            return Immutable.Builder.build(builder, c)
        }

        /** 构建携带指定 [Symbol] 的 [SymbolKey] */
        @JvmStatic
        fun build(symbol: Symbol): SymbolKey {
            return build { b -> b.symbol(symbol) }
        }
    }
}