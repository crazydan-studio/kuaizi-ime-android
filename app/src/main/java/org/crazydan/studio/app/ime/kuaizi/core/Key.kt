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

package org.crazydan.studio.app.ime.kuaizi.core

import org.crazydan.studio.app.ime.kuaizi.common.Immutable
import java.util.Objects

/**
 * [Keyboard] 上的按键
 * <p/>
 * 注意，其为只读模型，不可对其进行变更，从而确保其实例可被缓存
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-07-01
 */
abstract class Key protected constructor(builder: Builder<*, *>) : Immutable(builder) {
    /** 按键的输入值，代表字符按键的实际输入字符，其与[显示字符][label]可能并不相等 */
    @JvmField
    val value: String?
    /** 按键上显示的文字内容 */
    @JvmField
    val label: String?

    /** 按键上显示的图标资源 id */
    @JvmField
    val icon: Int?
    /** 按键的配色，始终不为 null */
    @JvmField
    val color: Color

    /** 按键是否已被禁用 */
    @JvmField
    val disabled: Boolean

    init {
        this.value = builder.value
        this.label = builder.label

        this.icon = builder.icon
        this.color = builder.color

        this.disabled = builder.disabled
    }

    override fun toString(): String {
        return this.label + "(" + this.value + ")"
    }

    /** [Key] 构建器，可缓存已构建的 [Key]，以避免反复创建相同的 [Key] */
    abstract class Builder<B : Builder<B, K>, K : Key> protected constructor(cacheSize: Int) :
        Immutable.CachableBuilder<K>(cacheSize) {

        var value: String? = null
        var label: String? = null

        var icon: Int? = null
        var color: Color = Color.none()

        var disabled: Boolean = false

        // ===================== Start: 构建函数 ===================

        override fun reset() {
            this.value = null
            this.label = null

            this.icon = null
            this.color = Color.none()

            this.disabled = false
        }

        /** 通过构建器的 hash 值作为按键缓存的索引 */
        override fun hashCode(): Int {
            return Objects.hash(this.value, this.label, this.disabled, this.icon, this.color.fg, this.color.bg)
        }

        // ===================== End: 构建函数 ===================

        // ===================== Start: 按键配置 ===================

        /**
         * 创建与指定 [Key] 相同的按键，并可继续按需修改其他配置
         * <p/>
         * 注意，[Key.disabled] 状态不做复制，需按需单独处理
         */
        @Suppress("UNCHECKED_CAST")
        open fun from(key: K): B {
            return value(key.value).label(key.label).icon(key.icon).color(key.color) as B
        }

        /** @see Key#value */
        @Suppress("UNCHECKED_CAST")
        fun value(value: String?): B {
            this.value = value
            return this as B
        }

        fun value(): String? {
            return this.value
        }

        /** @see Key#label */
        @Suppress("UNCHECKED_CAST")
        fun label(label: String?): B {
            this.label = label
            return this as B
        }

        fun label(): String? {
            return this.label
        }

        /** @see Key#icon */
        @Suppress("UNCHECKED_CAST")
        fun icon(icon: Int?): B {
            this.icon = icon
            return this as B
        }

        /**
         * @param color
         *         若为 null，则赋值为 [Color.none]
         * @see Key#color
         */
        @Suppress("UNCHECKED_CAST")
        fun color(color: Color?): B {
            this.color = color ?: Color.none()
            return this as B
        }

        /** 设置按键是否被禁用 */
        @Suppress("UNCHECKED_CAST")
        fun disabled(disabled: Boolean): B {
            this.disabled = disabled
            return this as B
        }

        // ===================== End: 按键配置 ===================
    }

    /** [Key] 配色 */
    class Color(
        /** 前景色资源 id */
        @JvmField val fg: Int?,
        /** 背景色资源 id */
        @JvmField val bg: Int?,
    ) {
        companion object {
            @JvmStatic
            fun create(fg: Int?, bg: Int?): Color {
                return Color(fg, bg)
            }

            @JvmStatic
            fun none(): Color {
                return create(null, null)
            }
        }
    }

    /** [Key] 图标 */
    class Icon internal constructor(
        /** 右手模式的图标资源 id */
        @JvmField val right: Int?,
        /** 左手模式的图标资源 id */
        @JvmField val left: Int?,
    ) {
        internal constructor(resId: Int?) : this(resId, resId)
    }

    /** [Key] 样式 */
    class Style internal constructor(
        @JvmField val icon: Icon,
        @JvmField val color: Color,
    ) {
        internal constructor(color: Color) : this(Icon(null, null), color)

        companion object {
            @JvmStatic
            fun withColor(fg: Int, bg: Int): Style {
                return withColor(Color.create(fg, bg))
            }

            @JvmStatic
            fun withColor(color: Color): Style {
                return Style(color)
            }

            @JvmStatic
            fun withIcon(right: Int, left: Int, bg: Int): Style {
                return Style(Icon(right, left), Color.create(null, bg))
            }

            @JvmStatic
            fun withIcon(resId: Int, bg: Int): Style {
                return Style(Icon(resId), Color.create(null, bg))
            }
        }
    }
}