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

import org.crazydan.studio.app.ime.kuaizi.common.utils.CollectionUtils
import org.crazydan.studio.app.ime.kuaizi.core.Input
import org.crazydan.studio.app.ime.kuaizi.core.InputList
import org.crazydan.studio.app.ime.kuaizi.core.Key
import org.crazydan.studio.app.ime.kuaizi.core.key.CharKey
import org.crazydan.studio.app.ime.kuaizi.core.key.MathOpKey
import java.util.ArrayList
import java.util.Collections
import java.util.Locale
import java.util.Objects
import java.util.Stack

/**
 * 数学表达式[输入][Input]
 * <p/>
 * 内嵌独立的[输入列表][InputList]，以单独处理表达式中的符号和数字
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-09-15
 */
class MathExprInput private constructor(private val inputList: InputList) : Input() {

    constructor() : this(InputList())

    fun getInputList(): InputList {
        return this.inputList
    }

    override fun confirm() {
        this.inputList.confirmPending()
    }

    override fun isEmpty(): Boolean {
        return this.inputList.isEmpty()
    }

    override fun copy(): Input {
        // Note：
        // - 输入列表直接复用，以确保与视图绑定的输入对象实例保持不变
        // - 只有新建 pending 时才会做复制操作，
        //   此时，对算术表达式的原输入或 pending 做修改操作都是等效的，
        //   不需要通过副本规避
        return MathExprInput(getInputList())
    }

    override fun getText(option: Option?): StringBuilder {
        val inputs = this.inputList.getCharInputs()
        val hasFirstEqual = isEqualOp(CollectionUtils.first(inputs))
        val hasLastEqual = isEqualOp(CollectionUtils.last(inputs))

        var result: Double? = null
        if (hasFirstEqual || hasLastEqual) {
            if (hasFirstEqual) {
                inputs.removeAt(0)
            } else {
                inputs.removeAt(inputs.size - 1)
            }

            result = calculate(inputs)
        }

        if (result == null) {
            return this.inputList.getText(option)
        }

        // Note: 涉及 ‱，因此最小精度至少需为小数点后 4 位
        var text = String.format(Locale.getDefault(), "%.4f", result)
        text = text.replace("0+$".toRegex(), "").replace("\\.$".toRegex(), "")

        val sb: StringBuilder
        if (hasLastEqual) {
            sb = this.inputList.getText(option)
            sb.append(" ")
        } else {
            sb = StringBuilder()
        }
        sb.append(text)

        return sb
    }

    override fun equals(o: Any?): Boolean {
        if (this === o) {
            return true
        }
        if (o == null || javaClass != o.javaClass) {
            return false
        }

        val that = o as MathExprInput
        return this.inputList == that.inputList
    }

    override fun hashCode(): Int {
        return Objects.hash(this.inputList)
    }

    /** @return 若计算式有效，则返回计算结果，否则，返回 null */
    private fun calculate(inputs: List<CharInput>): Double? {
        val exprs = ArrayList<Expr?>(inputs.size)

        var i = 0
        while (i < inputs.size) {
            val input = inputs[i]

            var expr: Expr? = null
            val type = getOpType(input)
            if (type == null) {
                expr = Num.create(input)
            } else {
                when (type) {
                    // 若有多余的小数点和等号，则为无效算式
                    MathOpKey.Type.Equal, MathOpKey.Type.Dot -> {
                    }
                    MathOpKey.Type.Brackets -> {
                        val fromIndex = i
                        val toIndex = CollectionUtils.indexOfRef(inputs, input.getPair(), fromIndex + 1)
                        if (toIndex < 0) {
                            break
                        }

                        val subInputs = CollectionUtils.subList(inputs, fromIndex + 1, toIndex)
                        val number = calculate(subInputs)
                        expr = Num.create(number)

                        i = toIndex
                    }
                    else -> {
                        expr = Op.create(type)
                    }
                }
            }

            if (expr == null) {
                return null
            }

            exprs.add(expr)
            i++
        }

        return doCalculate(exprs)
    }

    private fun doCalculate(exprs: List<Expr?>): Double? {
        val rpnExprs = toRPN(exprs)

        // 后缀表达式的计算过程：
        // https://zh.wikipedia.org/wiki/%E9%80%86%E6%B3%A2%E5%85%B0%E8%A1%A8%E7%A4%BA%E6%B3%95
        val values = Stack<Num>()
        for (expr in rpnExprs) {
            if (expr is Num) {
                values.push(expr)
            } else if (expr is Op) {
                val op = expr as Op
                val numbers = ArrayList<Num>(op.args)

                var i = op.args
                while (values.isNotEmpty() && i > 0) {
                    val num = values.pop()
                    numbers.add(num)
                    i--
                }

                if (numbers.size != op.args) {
                    return null
                } else {
                    Collections.reverse(numbers)

                    val result = op.call(numbers)
                    if (result == null) {
                        return null
                    }

                    values.add(Num.create(result))
                }
            }
        }

        return if (values.size == 1) values.pop().value else null
    }

    /**
     * 中缀表达式 转 后缀表达式：
     * <p/>
     * https://zh.wikipedia.org/wiki/%E8%B0%83%E5%BA%A6%E5%9C%BA%E7%AE%97%E6%B3%95
     */
    private fun toRPN(exprs: List<Expr?>): List<Expr?> {
        val output = ArrayList<Expr?>(exprs.size)
        val operators = Stack<Op>()

        for (expr in exprs) {
            if (expr is Num) {
                output.add(expr)
            } else if (expr is Op) {
                val o1 = expr as Op
                var o2: Op? = if (operators.isNotEmpty()) operators.peek() else null
                while (o2 != null && o2.isPriorTo(o1)) {
                    operators.pop()
                    output.add(o2)

                    o2 = if (operators.isNotEmpty()) operators.peek() else null
                }

                operators.push(o1)
            }
        }

        while (operators.isNotEmpty()) {
            val o2 = operators.pop()
            output.add(o2)
        }

        return output
    }

    private fun getOpType(input: CharInput?): MathOpKey.Type? {
        val key = if (input != null && input.countKeys() == 1) input.getFirstKey() else null

        return if (key is MathOpKey) (key as MathOpKey).type else null
    }

    private fun isEqualOp(input: CharInput?): Boolean {
        return getOpType(input) == MathOpKey.Type.Equal
    }

    private interface Expr

    private class Num private constructor(@JvmField val value: Double) : Expr {

        companion object {
            fun create(number: Double?): Num? {
                return if (number != null) Num(number) else null
            }

            fun create(input: CharInput): Num? {
                val sb = StringBuilder()

                var hasDot = false
                val keys = input.getKeys()
                val keyCount = keys.size
                for (i in 0 until keyCount) {
                    val prevKey = if (i > 0) keys[i - 1] else null
                    val key = keys[i]
                    val postKey = if (i < keyCount - 1) keys[i + 1] else null

                    // 第一个按键必须是 小数点 或 数字
                    val isDotKey = MathOpKey.Type.Dot.match(key)
                    if (prevKey == null
                        && !(isDotKey || CharKey.Type.Number.match(key))
                    ) {
                        return null
                    }

                    if (isDotKey) {
                        if (hasDot) {
                            return null
                        }

                        hasDot = true
                        // 小数点 的后继必须为数字，否则，无需添加 小数点
                        if (CharKey.Type.Number.match(postKey)) {
                            if (prevKey == null) {
                                sb.append("0")
                            }

                            sb.append(".")
                        }
                    } else if (CharKey.Type.Number.match(key)) {
                        sb.append(key!!.value)
                    } else {
                        return null
                    }
                }

                if (sb.isEmpty()) {
                    return null
                }

                val number = java.lang.Double.parseDouble(sb.toString())
                return create(number)
            }
        }
    }

    private class Op private constructor(
        @JvmField val type: MathOpKey.Type,
        /** 参数数量 */
        @JvmField val args: Int,
        /** 符号优先级 */
        @JvmField val priority: Int,
        /** 结合性 */
        @JvmField val associativity: Associativity,
    ) : Expr {

        /** 当前运算符 是否 优先于 指定的运算符 */
        fun isPriorTo(other: Op): Boolean {
            return (other.associativity == Associativity.left && other.priority <= this.priority)
                || (other.associativity == Associativity.right && other.priority < this.priority)
        }

        fun call(numbers: List<Num>): Double? {
            if (numbers.size != this.args) {
                return null
            }

            var result: Double? = null
            val first = numbers[0]
            val second = if (numbers.size > 1) numbers[1] else Num.create(0.0)!!
            when (this.type) {
                MathOpKey.Type.Plus -> {
                    result = first.value + second.value
                }
                MathOpKey.Type.Minus -> {
                    result = first.value - second.value
                }
                MathOpKey.Type.Multiply -> {
                    result = first.value * second.value
                }
                MathOpKey.Type.Divide -> {
                    if (second.value != 0.0) {
                        result = first.value / second.value
                    }
                }
                MathOpKey.Type.Percent -> {
                    result = first.value * 0.01
                }
                MathOpKey.Type.Permill -> {
                    result = first.value * 0.001
                }
                MathOpKey.Type.Permyriad -> {
                    result = first.value * 0.0001
                }
                else -> {}
            }
            return result
        }

        enum class Associativity {
            left,
            right,
        }

        companion object {
            fun create(type: MathOpKey.Type): Op {
                var args = 0
                var priority = 10
                val associativity = Associativity.left

                when (type) {
                    MathOpKey.Type.Plus, MathOpKey.Type.Minus -> {
                        args = 2
                    }
                    MathOpKey.Type.Multiply, MathOpKey.Type.Divide -> {
                        args = 2
                        priority = 20
                    }
                    MathOpKey.Type.Percent, MathOpKey.Type.Permill, MathOpKey.Type.Permyriad -> {
                        args = 1
                        priority = 30
                    }
                    else -> {}
                }
                return Op(type, args, priority, associativity)
            }
        }
    }
}