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
import java.util.Objects
import java.util.function.Consumer

/**
 * 剪贴板数据
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-07-06
 */
class InputClip protected constructor(builder: Builder) : Immutable(builder) {
    /** 类型 */
    @JvmField
    val type: InputTextType?
    /** 唯一标识，用于判断数据是否已使用 */
    @JvmField
    val code: String?

    /** 文本内容 */
    @JvmField
    val text: String?
    /** HTML 内容，用于支持富文本，其与 [text] 必须成对出现 */
    @JvmField
    val html: String?

    init {
        this.type = builder.type
        this.code = builder.code

        this.text = builder.text
        this.html = builder.html
    }

    /** 创建副本 */
    fun copy(c: Consumer<Builder>): InputClip {
        return Immutable.Builder.copy(builder, this, c)
    }

    /** [InputClip] 的构建器 */
    class Builder : Immutable.Builder<InputClip>() {
        var type: InputTextType? = null
        var code: String? = null

        var text: String? = null
        var html: String? = null

        // ===================== Start: 构建函数 ===================

        override fun build(): InputClip {
            return InputClip(this)
        }

        override fun doCopy(source: InputClip) {
            super.doCopy(source)

            this.type = source.type
            this.code = source.code

            this.text = source.text
            this.html = source.html
        }

        override fun reset() {
            this.type = null
            this.code = null

            this.text = null
            this.html = null
        }

        override fun hashCode(): Int {
            return Objects.hash(this.type, this.code, this.text, this.html)
        }

        // ===================== End: 构建函数 ===================

        // ===================== Start: 构建配置 ===================

        /** @see InputClip#type */
        fun type(type: InputTextType?): Builder {
            this.type = type
            return this
        }

        /** @see InputClip#code */
        fun code(code: String?): Builder {
            this.code = code
            return this
        }

        /** @see InputClip#text */
        fun text(text: String?): Builder {
            this.text = text
            return this
        }

        /** @see InputClip#html */
        fun html(html: String?): Builder {
            this.html = html
            return this
        }

        // ===================== End: 构建配置 ===================
    }

    companion object {
        private val builder = Builder()

        /** 构建 [InputClip] */
        @JvmStatic
        fun build(c: Consumer<Builder>): InputClip {
            return Immutable.Builder.build(builder, c)
        }
    }
}