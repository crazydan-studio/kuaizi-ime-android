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
import java.util.function.Consumer

/**
 * 数学计算运算符按键
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-09-18
 */
class MathOpKey protected constructor(builder: Builder) : TypedKey<MathOpKey.Type>(builder) {

    override fun toString(): String {
        return this.type.toString() + "(" + this.value + ")"
    }

    /** 算术运算按键类型，包括运算符和百分号等 */
    enum class Type(@JvmField val text: String) {
        /** 数学 = */
        Equal("="),
        /** 数学 + */
        Plus("+"),
        /** 数学 - */
        Minus("-"),
        /** 数学 × */
        Multiply("×"),
        /** 数学 ÷ */
        Divide("÷"),

        /** 数学 % */
        Percent("%"),
        /** 数学 ‰ */
        Permill("‰"),
        /** 数学 ‱ */
        Permyriad("‱"),

        /** 数学 () */
        Brackets("( )"),
        /** 数学 . */
        Dot("."),
        ;

        /** 判断指定的 [Key] 是否为当前类型的 [MathOpKey] */
        fun match(key: Key?): Boolean {
            return key is MathOpKey && (key as MathOpKey).type == this
        }

        /** 判断指定的 [Key] 是否为 [MathOpKey] 的运算符 */
        companion object {
            @JvmStatic
            fun isOperator(key: Key?): Boolean {
                if (key !is MathOpKey) {
                    return false
                }

                // 确保数字和非运算符之间无空格
                when ((key as MathOpKey).type) {
                    Percent, Permill, Permyriad -> return false
                    else -> {}
                }
                return true
            }
        }
    }

    /** [MathOpKey] 的构建器 */
    class Builder internal constructor() : TypedKey.Builder<Builder, MathOpKey, Type>(20) {

        // ===================== Start: 构建函数 ===================

        override fun doBuild(): MathOpKey {
            // Note: 对于括号，会在输入时拆分并为 value/label 赋值
            if (value() == null) {
                value(type()!!.text)
            }
            if (label() == null) {
                label(value())
            }

            return MathOpKey(this)
        }

        // ===================== End: 构建函数 ===================

        // ===================== Start: 构建配置 ===================

        // ===================== End: 构建配置 ===================

        companion object {
            @JvmField
            val noop: Consumer<Builder> = Consumer { }
        }
    }

    companion object {
        private val builder = Builder()

        /** 构建 [MathOpKey] */
        @JvmStatic
        fun build(c: Consumer<Builder>): MathOpKey {
            return Immutable.Builder.build(builder, c)
        }
    }
}