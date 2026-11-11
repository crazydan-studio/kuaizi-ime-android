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
import org.crazydan.studio.app.ime.kuaizi.core.Input
import org.crazydan.studio.app.ime.kuaizi.core.InputList
import org.crazydan.studio.app.ime.kuaizi.core.input.word.PinyinWord
import java.util.ArrayList
import java.util.Arrays
import java.util.Objects
import java.util.function.Consumer

/**
 * [Input] 的视图数据，仅用于构造视图
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2024-12-09
 */
class InputViewData protected constructor(builder: Builder) : Immutable(builder) {

    enum class Type {
        /** 字符输入：[CharInput] */
        Char,
        /** 占位输入：[GapInput] */
        Gap,
        /** 算术输入：[MathExprInput] */
        MathExpr,
        /** 空格输入：[CharInput.isSpace] */
        Space,
    }

    /** 当前输入在 [InputList] 中的位置（序号） */
    @JvmField
    val position: Int
    /** 当前输入的类型 */
    @JvmField
    val type: Type

    /**
     * 当前输入是否有待输入
     * <p/>
     * 只有[当前已选中输入][InputList.getSelected]的才有待输入，
     * 并且，在 [InputList] 中必然存在唯一的待输入
     */
    @JvmField
    val hasPending: Boolean
    /**
     * 当前输入是否为被选择状态
     * <p/>
     * 在配对符号中，若其中一个[有待输入][hasPending]，
     * 则另一个也会需为被选择状态，否则，只有有待输入的才是被选择状态
     */
    @JvmField
    val selected: Boolean

    /** 当前输入左右两侧所需的 Gap 空格数，二元数组，为 null 时，表示不需要添加空格 */
    @JvmField
    val gapSpaces: FloatArray?
    /** 嵌套的输入列表：只有[算术输入][MathExprInput]才存在输入列表嵌套 */
    @JvmField
    val inputs: List<InputViewData>?

    /** 当前输入的显示文本 */
    @JvmField
    val text: String?
    /** 当前输入的读音（主要针对候选字） */
    @JvmField
    val spell: String?

    init {
        this.position = builder.position
        this.type = builder.type!!

        this.hasPending = builder.hasPending
        this.selected = builder.selected

        this.gapSpaces = builder.gapSpaces
        this.inputs = builder.inputs

        this.text = builder.text
        this.spell = builder.spell
    }

    /** [InputViewData] 的构建器 */
    class Builder constructor(disableCache: Boolean) :
        Immutable.CachableBuilder<InputViewData>(if (disableCache) 0 else 20) {

        constructor() : this(false)

        var position: Int = 0
        var type: Type? = null

        var hasPending: Boolean = false
        var selected: Boolean = false

        var gapSpaces: FloatArray? = null
        var inputs: List<InputViewData>? = null

        var text: String? = null
        var spell: String? = null

        // ===================== Start: 构建函数 ===================

        override fun doBuild(): InputViewData {
            return InputViewData(this)
        }

        override fun reset() {
            this.position = 0
            this.type = null

            this.hasPending = false
            this.selected = false

            this.gapSpaces = null
            this.inputs = null

            this.text = null
            this.spell = null
        }

        override fun hashCode(): Int {
            return Objects.hash(
                this.position,
                this.type,
                this.hasPending,
                this.selected,
                Arrays.hashCode(this.gapSpaces),
                this.inputs,
                this.text,
                this.spell
            )
        }

        // ===================== End: 构建函数 ===================

        // ===================== Start: 构建配置 ===================

        /** @see InputViewData#position */
        fun position(position: Int): Builder {
            this.position = position
            return this
        }

        /** @see InputViewData#type */
        fun type(type: Type): Builder {
            this.type = type
            return this
        }

        /** @see InputViewData#hasPending */
        fun hasPending(hasPending: Boolean): Builder {
            this.hasPending = hasPending
            return this
        }

        /** @see InputViewData#selected */
        fun selected(selected: Boolean): Builder {
            this.selected = selected
            return this
        }

        /** @see InputViewData#gapSpaces */
        fun gapSpaces(gapSpaces: FloatArray?): Builder {
            this.gapSpaces = gapSpaces
            return this
        }

        /** @see InputViewData#inputs */
        fun inputs(inputs: List<InputViewData>?): Builder {
            this.inputs = inputs
            return this
        }

        /** @see InputViewData#text */
        fun text(text: String?): Builder {
            this.text = text
            return this
        }

        /** @see InputViewData#spell */
        fun spell(spell: String?): Builder {
            this.spell = spell
            return this
        }

        // ===================== End: 构建配置 ===================
    }

    companion object {
        private val builder = Builder()
        /**
         * 由于 Builder 是单例的，故而，不能对嵌套 [InputList] 复用其实例，否则，在外层配置的数据会被下层覆盖。
         * 并且，在构建嵌套的 [InputList] 时，不需要缓存，由最上层构建器缓存其整体即可
         * <p/>
         * 注意，每层嵌套均需单独实例化构建器，当前只有一层嵌套
         */
        private val mathBuilder = Builder(true)

        /** 清空已构建 [InputViewData] */
        @JvmStatic
        fun clearCachedBuilds() {
            builder.clear()
            mathBuilder.clear()
        }

        /** 构建 [InputViewData] 列表 */
        @JvmStatic
        fun build(inputList: InputList, option: Input.Option?): List<InputViewData> {
            return doBuild(builder, inputList, option, !inputList.isFrozen())
        }

        /** 构建 [InputViewData] 列表 */
        @JvmStatic
        fun doBuild(
            b: Builder, inputList: InputList, option: Input.Option?, canBeSelected: Boolean
        ): List<InputViewData> {
            val total = inputList.getInputs().size
            val dataList = ArrayList<InputViewData>(total)

            for (i in 0 until total) {
                val position = i
                val data = Immutable.Builder.build<InputViewData, Builder>(b) { bld -> doBuild(bld, inputList, option, position, canBeSelected) }

                dataList.add(data)
            }
            return dataList
        }

        /** 构建 [InputViewData] */
        @JvmStatic
        fun doBuild(
            b: Builder,
            inputList: InputList,
            option: Input.Option?,
            position: Int,
            canBeSelected: Boolean,
        ) {
            val input = inputList.getInput(position)!!
            val pending = inputList.getPendingOn(input)

            val hasPending = pending != null
            val hasEmptyPending = Input.isEmpty(pending)
            val shouldBeSelected = canBeSelected && needToBeSelected(inputList, input)

            val mathExprInput = tryGetMathExprInput(inputList, input)
            if (mathExprInput != null) {
                // Note: 只有上层输入整体被选中时，下层的输入才能被独立选中
                val inputs = doBuild(mathBuilder, mathExprInput.getInputList(), option, shouldBeSelected)

                b.type(Type.MathExpr).inputs(inputs)
            } else if (input is GapInput) {
                b.type(if (hasEmptyPending) Type.Gap else Type.Char)
            } else if (CharInput.isSpace(input)) {
                b.type(if (hasEmptyPending || CharInput.isSpace(pending)) Type.Space else Type.Char)
            } else {
                b.type(Type.Char)
            }

            // Note: 在视图中，需确保 Gap 空格的单位宽度与 GapInput 的宽度相同，
            // 而针对 GapInput 所添加的 Gap 空格数需要均分至左右两侧
            var gapSpaces: FloatArray? = if (inputList.needGapSpace(position)) floatArrayOf(0.5f, 0.5f) else null
            if (input is GapInput && !hasEmptyPending) {
                // 正在输入的 GapInput，需判断其待输入的左右两侧的空格数：至少需一个光标占位
                val left = inputList.getInput(position - 1)
                val right = inputList.getInput(position + 1)
                gapSpaces = floatArrayOf(
                    if (inputList.needGapSpace(left, pending)) 2f else 1f,
                    if (inputList.needGapSpace(pending, right)) 2f else 1f
                )
            }

            val currInput = if (hasEmptyPending) input else pending
            val textAndSpell = getInputTextAndSpell(currInput, option)

            b.position(position)
                .hasPending(hasPending)
                .selected(shouldBeSelected)
                .gapSpaces(gapSpaces)
                .text(textAndSpell[0])
                .spell(textAndSpell[1])

            // Note: 不缓存正在输入的 Input，其变动频率更高
            if (hasPending) {
                b.notCache()
            }
        }

        @JvmStatic
        fun getInputTextAndSpell(input: Input?, option: Input.Option?): Array<String?> {
            if (input !is CharInput) {
                return arrayOf(null, null)
            }

            var text: String?
            var spell: String? = null

            val ci = input as CharInput
            val inputWord = ci.getWord()

            if (inputWord == null) {
                text = ci.getJoinedKeyChars()
            } else {
                if (inputWord is PinyinWord) {
                    spell = inputWord.spell!!.value
                }

                if (option == null) {
                    text = inputWord.value
                } else {
                    text = ci.getText(option).toString()

                    // 若已携带读音，不再单独显示读音
                    if (spell != null && text!!.contains(spell)) {
                        spell = null
                    }
                }
            }

            return arrayOf(text, spell)
        }

        @JvmStatic
        fun tryGetMathExprInput(inputList: InputList, input: Input): MathExprInput? {
            val pending = inputList.getPendingOn(input)

            return if (pending is MathExprInput
                // 待输入的算术不能为空，否则，原输入需为空，才能将待输入作为算术输入，
                // 从而确保在未修改非算术输入时能够正常显示原始输入
                && (!Input.isEmpty(pending) || Input.isEmpty(input))
            ) {
                pending
            } else if (input is MathExprInput
                // 若算术输入 没有 被替换为非算术输入，则返回其自身
                && Input.isEmpty(pending)
            ) {
                input
            } else {
                null
            }
        }

        @JvmStatic
        fun needToBeSelected(inputList: InputList, input: Input): Boolean {
            var selected = inputList.isSelected(input)

            // 若配对符号的另一侧符号被选中，则该侧符号也同样需被选中
            if (!selected && input is CharInput && input.hasPair()) {
                if (inputList.isSelected(input.getPair())) {
                    selected = true
                }
            }
            return selected
        }
    }
}