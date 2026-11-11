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
import java.util.Date
import java.util.Objects
import java.util.function.Consumer

/**
 * 输入收藏
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-07-06
 */
class InputFavorite protected constructor(builder: Builder) : Immutable(builder) {
    /** 对象 id，一般对应持久化的主键值 */
    @JvmField
    val id: Int?

    /** 文本类型 */
    @JvmField
    val type: InputTextType?
    /**
     * 快捷输入的标识
     * <p/>
     * 可以采用 <code>/</code> + <code>数字字母组合</code> 的形式，
     * 具体可通过自定义配置进行指定和调整
     */
    @JvmField
    val shortcut: String?

    /** 文本内容 */
    @JvmField
    val text: String?
    /** HTML 内容，用于支持富文本，其与 [text] 必须成对出现 */
    @JvmField
    val html: String?

    /** 创建时间 */
    @JvmField
    val createdAt: Date?
    /** 最近使用时间 */
    @JvmField
    val usedAt: Date?
    /** 使用次数 */
    @JvmField
    val usedCount: Long

    init {
        this.id = builder.id
        this.type = builder.type
        this.shortcut = builder.shortcut
        this.text = builder.text
        this.html = builder.html

        this.createdAt = builder.createdAt
        this.usedAt = builder.usedAt
        this.usedCount = builder.usedCount
    }

    /** 创建副本 */
    fun copy(c: Consumer<Builder>): InputFavorite {
        return Immutable.Builder.copy(builder, this, c)
    }

    /** [InputFavorite] 的构建器 */
    class Builder : Immutable.Builder<InputFavorite>() {
        var id: Int? = null

        var type: InputTextType? = null
        var shortcut: String? = null
        var text: String? = null
        var html: String? = null

        var createdAt: Date? = null
        var usedAt: Date? = null
        var usedCount: Long = 0

        // ===================== Start: 构建函数 ===================

        override fun build(): InputFavorite {
            return InputFavorite(this)
        }

        override fun doCopy(source: InputFavorite) {
            super.doCopy(source)

            this.id = source.id
            this.type = source.type
            this.shortcut = source.shortcut
            this.text = source.text
            this.html = source.html

            this.createdAt = source.createdAt
            this.usedAt = source.usedAt
            this.usedCount = source.usedCount
        }

        override fun reset() {
            this.id = null
            this.type = InputTextType.text
            this.shortcut = null
            this.text = null
            this.html = null

            this.createdAt = null
            this.usedAt = null
            this.usedCount = 0
        }

        override fun hashCode(): Int {
            return Objects.hash(
                this.id,
                this.type,
                this.shortcut,
                this.text,
                this.html,
                this.createdAt,
                this.usedAt,
                this.usedCount
            )
        }

        // ===================== End: 构建函数 ===================

        // ===================== Start: 构建配置 ===================

        /** @see InputFavorite#id */
        fun id(id: Int?): Builder {
            this.id = id
            return this
        }

        /** @see InputFavorite#type */
        fun type(type: InputTextType?): Builder {
            this.type = type
            return this
        }

        /** @see InputFavorite#shortcut */
        fun shortcut(shortcut: String?): Builder {
            this.shortcut = shortcut
            return this
        }

        /** @see InputFavorite#text */
        fun text(text: String?): Builder {
            this.text = text
            return this
        }

        /** @see InputFavorite#html */
        fun html(html: String?): Builder {
            this.html = html
            return this
        }

        /** @see InputFavorite#createdAt */
        fun createdAt(createdAt: Date?): Builder {
            this.createdAt = createdAt
            return this
        }

        /** @see InputFavorite#usedAt */
        fun usedAt(usedAt: Date?): Builder {
            this.usedAt = usedAt
            return this
        }

        /** @see InputFavorite#usedCount */
        fun usedCount(usedCount: Long): Builder {
            this.usedCount = usedCount
            return this
        }

        // ===================== End: 构建配置 ===================
    }

    companion object {
        private val builder = Builder()

        /** 构建 [InputFavorite] */
        @JvmStatic
        fun build(c: Consumer<Builder>): InputFavorite {
            return Immutable.Builder.build(builder, c)
        }

        /** 从 [InputClip] 构建 [InputFavorite] */
        @JvmStatic
        fun from(clip: InputClip): InputFavorite {
            return build { b ->
                b.type(clip.type).text(clip.text).html(clip.html).createdAt(Date())
            }
        }
    }
}