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

package org.crazydan.studio.app.ime.kuaizi.core.input.word

import org.crazydan.studio.app.ime.kuaizi.common.Immutable
import org.crazydan.studio.app.ime.kuaizi.core.input.InputWord
import org.crazydan.studio.app.ime.kuaizi.core.key.CtrlKey
import java.util.ArrayList
import java.util.Objects
import java.util.function.Consumer

/**
 * 拼音字
 * <p/>
 * Note: 若是要支持其他含读音的 [InputWord]，则可提取基类 <code>SpellableWord</code>
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-08-26
 */
class PinyinWord protected constructor(builder: Builder) : InputWord(builder) {
    /** 读音 */
    @JvmField
    val spell: Spell?
    /** 部首 */
    @JvmField
    val radical: Radical?
    /** 字的变体 */
    @JvmField
    val variant: String?
    /** 字形 id */
    @JvmField
    val glyphId: Int?
    /** 是否繁体 */
    @JvmField
    val traditional: Boolean

    init {
        this.spell = builder.spell
        this.radical = builder.radical
        this.variant = builder.variant
        this.glyphId = builder.glyphId
        this.traditional = builder.traditional
    }

    override fun toString(): String {
        return this.value + "(" + this.spell!!.value + ")"
    }

    /** 读音使用类型 */
    enum class SpellUsedMode {
        /** 替代 [InputWord] */
        replacing,
        /** 跟随 [InputWord] */
        following,
    }

    /** 拼音字的部首 */
    class Radical(
        /** 值 */
        @JvmField val value: String?,
        /** 笔画数 */
        @JvmField val strokeCount: Int,
    ) {

        override fun equals(o: Any?): Boolean {
            if (this === o) {
                return true
            }
            if (o == null || javaClass != o.javaClass) {
                return false
            }

            val that = o as Radical
            return this.value!!.equals(that.value)
        }

        override fun hashCode(): Int {
            return Objects.hash(this.value)
        }
    }

    /** 拼音字的读音 */
    class Spell(
        /** 值 */
        @JvmField val value: String?,
        /** 读音 id */
        @JvmField val id: Int?,
        /** 字母组合 id */
        @JvmField val charsId: Int?,
    ) {

        constructor(value: String?) : this(value, null, null)

        override fun equals(o: Any?): Boolean {
            if (this === o) {
                return true
            }
            if (o == null || javaClass != o.javaClass) {
                return false
            }

            val that = o as Spell
            return Objects.equals(this.id, that.id) && Objects.equals(this.value, that.value)
        }

        override fun hashCode(): Int {
            return Objects.hash(this.id, this.value)
        }
    }

    /** 拼音字的过滤器 */
    class Filter(
        /** 读音 */
        @JvmField val spells: MutableList<Spell>,
        /** 部首 */
        @JvmField val radicals: MutableList<Radical>,
    ) {
        constructor() : this(ArrayList(), ArrayList())

        constructor(filter: Filter) : this(ArrayList(filter.spells), ArrayList(filter.radicals))

        fun addSpellByKey(key: CtrlKey) {
            // Note: 拼音过滤为单选项，且需重置部首过滤
            clear()

            val option: CtrlKey.Option<Spell> = key.option()
            val value = option.value
            if (!key.disabled) {
                this.spells.add(value)
            }
        }

        fun addRadicalByKey(key: CtrlKey) {
            val option: CtrlKey.Option<Radical> = key.option()
            val value = option.value

            if (key.disabled) {
                this.radicals.remove(value)
            } else {
                this.radicals.add(value)
            }
        }

        fun clear() {
            this.spells.clear()
            this.radicals.clear()
        }

        fun isEmpty(): Boolean {
            return isEmpty(false)
        }

        fun isEmpty(excludeSpells: Boolean): Boolean {
            return (excludeSpells || this.spells.isEmpty()) && this.radicals.isEmpty()
        }

        fun matched(word: InputWord?): Boolean {
            if (word !is PinyinWord) {
                return false
            }

            return (this.spells.isEmpty() || this.spells.contains(word.spell))
                && (this.radicals.isEmpty() || this.radicals.contains(word.radical))
        }

        override fun equals(o: Any?): Boolean {
            if (this === o) {
                return true
            }
            if (o == null || javaClass != o.javaClass) {
                return false
            }

            val that = o as Filter
            return this.spells == that.spells && this.radicals == that.radicals
        }

        override fun hashCode(): Int {
            return Objects.hash(this.spells, this.radicals)
        }
    }

    /** [PinyinWord] 的构建器 */
    class Builder : InputWord.Builder<Builder, PinyinWord>() {

        var spell: Spell? = null
        var radical: Radical? = null
        var variant: String? = null
        var glyphId: Int? = null
        var traditional: Boolean = false

        // ===================== Start: 构建函数 ===================

        override fun build(): PinyinWord {
            return PinyinWord(this)
        }

        override fun reset() {
            super.reset()

            this.spell = null
            this.radical = null
            this.variant = null
            this.glyphId = null
            this.traditional = false
        }

        override fun hashCode(): Int {
            return Objects.hash(
                super.hashCode(),
                this.spell,
                this.radical,
                this.variant,
                this.glyphId,
                this.traditional
            )
        }

        // ===================== End: 构建函数 ===================

        // ===================== Start: 构建配置 ===================

        /** @see PinyinWord#spell */
        fun spell(spell: Spell?): Builder {
            this.spell = spell
            return this
        }

        /** @see PinyinWord.Spell#value */
        fun spell(spell: String?): Builder {
            this.spell = Spell(spell)
            return this
        }

        /** @see PinyinWord#radical */
        fun radical(radical: Radical?): Builder {
            this.radical = radical
            return this
        }

        /** @see PinyinWord#variant */
        fun variant(variant: String?): Builder {
            this.variant = variant
            return this
        }

        /** @see PinyinWord#glyphId */
        fun glyphId(glyphId: Int?): Builder {
            this.glyphId = glyphId
            return this
        }

        /** @see PinyinWord#traditional */
        fun traditional(traditional: Boolean): Builder {
            this.traditional = traditional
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

        /** 构建 [PinyinWord] */
        @JvmStatic
        fun build(c: Consumer<Builder>): PinyinWord {
            return Immutable.Builder.build(builder, c)
        }
    }
}