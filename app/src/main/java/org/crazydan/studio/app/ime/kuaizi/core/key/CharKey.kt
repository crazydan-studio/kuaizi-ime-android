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
import org.crazydan.studio.app.ime.kuaizi.common.utils.CharUtils
import org.crazydan.studio.app.ime.kuaizi.core.Key
import java.util.ArrayList
import java.util.Collections
import java.util.Objects
import java.util.function.Consumer

/**
 * 可输入字符按键
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-06-28
 */
class CharKey protected constructor(builder: Builder) : TypedKey<CharKey.Type>(builder) {
    /** 字符按键的[等级][Level] */
    @JvmField
    val level: Level?
    /** 字符按键的可替换字符列表，用于在同一按键上切换不同的字符，比如，英文字母的大小写切换等：只读 */
    @JvmField
    val replacements: List<String>

    init {
        this.level = builder.level
        // Note: 若列表已经是只读的，则将会直接返回，不会被嵌套封装
        this.replacements = Collections.unmodifiableList(builder.replacements)
    }

    /** 是否有替代字符 */
    fun hasReplacement(): Boolean {
        return this.replacements.size > 1
    }

    /** 获取指定内容之后的可替换内容，循环获取，包括按键字符本身 */
    fun nextReplacement(s: String): String {
        val index = this.replacements.indexOf(s)
        return getReplacement(index + 1)
    }

    /** 获取指定位置的可替换内容，循环获取，包括按键字符本身 */
    fun getReplacement(index: Int): String {
        val total = this.replacements.size
        return if (index < 0) this.replacements[0] else this.replacements[index % total]
    }

    /** 判断是否可替换指定的按键 */
    fun canReplaceTheKey(key: Key?): Boolean {
        if (key !is CharKey
            // 只有自身，则不做替换
            || !hasReplacement()
        ) {
            return false
        } else if (this == key) {
            return true
        }

        return this.replacements.contains(key.value)
    }

    /** 根据指定位置的可替换内容，创建替换按键 */
    fun createReplacementKey(index: Int): CharKey {
        val replacement = getReplacement(index)

        return createReplacementKey(replacement)
    }

    /** 根据指定的可替换内容，创建替换按键 */
    fun createReplacementKey(replacement: String): CharKey {
        // Note：新 key 需附带替换列表（以共享方式减少内存消耗），
        // 以便于在替换 目标编辑器 内容时进行可替换性判断
        return CharKey.build { b ->
            b.from(this)
                .value(replacement).label(replacement)
                .replacements(this.replacements)
        }
    }

    enum class Type {
        /** 字母按键 */
        Alphabet,
        /** 数字按键 */
        Number,
        /** 标点符号按键 */
        Symbol,
        /** 表情符号按键 */
        Emoji,
        ;

        /** 判断指定的 [Key] 是否为当前类型的 [CharKey] */
        fun match(key: Key?): Boolean {
            return key is CharKey && (key as CharKey).type == this
        }
    }

    /** 按键级别 */
    enum class Level {
        /**
         * 第 0 级：初始布局的按键。
         * 一个拼音的首字母均处于该级别（ch、sh、zh 独立成为第 0 级），
         * 如，huang 中的 h 为第 0 级
         */
        level_0,
        /**
         * 第 1 级：拼音滑屏的第一级后继字母按键。
         * 拼音第 0 级字母之后的第一个字母均处于该级别，
         * 如，huang 中的 u 为第 1 级
         */
        level_1,
        /**
         * 第 2 级：拼音滑屏的第二级后继字母按键。
         * 拼音第 0 级字母之后的剩余字母均处于该级别，
         * 如，huang 中的 uang 为第 2 级
         */
        level_2,
        /**
         * 末级：完整且无后继字母的拼音。
         * 如，ai, er, an, ang, m, n 等
         */
        level_final,
    }

    /** [CharKey] 的构建器 */
    class Builder internal constructor(disableCache: Boolean) :
        TypedKey.Builder<Builder, CharKey, Type>(if (disableCache) 0 else 60) {

        var level: Level = Level.level_0
        var replacements: MutableList<String> = ArrayList()

        // ===================== Start: 构建函数 ===================

        override fun doBuild(): CharKey {
            // Note: 当前的输入值加入替换列表的最开始位置（将根据按键连续点击次数循环确定替换字符，第一次点击为 0），
            // 以保证在按键被替换后（按键字符被修改），也能进行可替换性检查
            replacements(0, value()!!)

            return CharKey(this)
        }

        override fun hashCode(): Int {
            return Objects.hash(super.hashCode(), this.level, this.replacements)
        }

        override fun reset() {
            super.reset()

            this.level = Level.level_0
            this.replacements = ArrayList()
        }

        // ===================== End: 构建函数 ===================

        // ===================== Start: 构建配置 ===================

        /** Note: [CharKey.replacements] 未复制，如有需要，可自行调用 [replacements] 补充 */
        override fun from(key: CharKey): Builder {
            return super.from(key).level(key.level!!)
        }

        /** @see CharKey#level */
        fun level(level: Level?): Builder {
            this.level = level ?: Level.level_0
            return this
        }

        /** @see CharKey#replacements */
        fun replacements(vararg replacements: String): Builder {
            return replacements(-1, *replacements)
        }

        protected fun replacements(index: Int, vararg replacements: String): Builder {
            for (s in replacements) {
                if (!CharUtils.isBlank(s) && !this.replacements.contains(s)) {
                    if (index < 0) {
                        this.replacements.add(s)
                    } else {
                        this.replacements.add(index, s)
                    }
                }
            }
            return this
        }

        /** 直接设置 [replacements]，以便于复用集合列表实例 */
        fun replacements(replacements: List<String>): Builder {
            this.replacements = if (replacements != null) ArrayList(replacements) else ArrayList()
            return this
        }

        // ===================== End: 构建配置 ===================

        companion object {
            @JvmField
            val noop: Consumer<Builder> = Consumer { }
        }
    }

    companion object {
        private val builder = Builder(false)

        /** 构建 [CharKey] */
        @JvmStatic
        fun build(c: Consumer<Builder>): CharKey {
            return Immutable.Builder.build(builder, c)
        }

        /** 将指定的字符串中的字符挨个构造为 [CharKey] */
        @JvmStatic
        fun from(value: String): List<Key> {
            if (value == null) {
                return ArrayList()
            }

            val keys = ArrayList<Key>(value.length)

            // Note: 临时性构建，不要占用全局的构建器，以避免挤占其缓存空间
            val builder = Builder(true)
            for (i in 0 until value.length) {
                val c = value[i]

                val type: Type = when {
                    Character.isDigit(c) -> Type.Number
                    Character.isLetter(c) -> Type.Alphabet
                    else -> continue
                }

                val valStr = c.toString()
                val key = Immutable.Builder.build(builder) { b -> b.type(type).value(valStr) }

                keys.add(key)
            }
            return keys
        }
    }
}