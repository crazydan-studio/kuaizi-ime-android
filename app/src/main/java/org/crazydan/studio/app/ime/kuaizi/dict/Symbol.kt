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

package org.crazydan.studio.app.ime.kuaizi.dict

import java.util.Objects

/**
 * 标点符号
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-08-28
 */
open class Symbol(@JvmField val value: String) {

    override fun toString(): String {
        return this.value
    }

    override fun equals(o: Any?): Boolean {
        if (this === o) {
            return true
        }
        if (o == null || javaClass != o.javaClass) {
            return false
        }

        val that = o as Symbol
        return this.value == that.value
    }

    override fun hashCode(): Int {
        return Objects.hash(this.value)
    }

    /** 配对的标点符号，含左右两个符号 */
    class Pair(@JvmField val left: String, @JvmField val right: String) : Symbol(left + " " + right) {

        override fun equals(o: Any?): Boolean {
            if (this === o) {
                return true
            }
            if (o == null || javaClass != o.javaClass) {
                return false
            }

            val that = o as Pair
            return this.left == that.left && this.right == that.right
        }

        override fun hashCode(): Int {
            return Objects.hash(super.hashCode(), this.left, this.right)
        }
    }

    companion object {
        @JvmStatic
        fun single(value: String): Symbol {
            return Symbol(value)
        }

        @JvmStatic
        fun pair(left: String, right: String): Symbol {
            return Pair(left, right)
        }
    }
}