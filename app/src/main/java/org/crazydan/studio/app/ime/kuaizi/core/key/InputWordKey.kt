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
import org.crazydan.studio.app.ime.kuaizi.core.input.InputWord
import org.crazydan.studio.app.ime.kuaizi.core.input.word.EmojiWord
import java.util.Objects
import java.util.function.Consumer

/**
 * [输入候选字][InputWord]按键
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-07-09
 */
class InputWordKey protected constructor(builder: Builder) : Key(builder) {

    @JvmField
    val word: InputWord?

    init {
        this.word = builder.word
    }

    override fun toString(): String {
        return this.word!!.toString()
    }

    /** [InputWordKey] 的构建器 */
    class Builder internal constructor() : Key.Builder<Builder, InputWordKey>(0) {

        var word: InputWord? = null

        // ===================== Start: 构建函数 ===================

        override fun doBuild(): InputWordKey {
            value(this.word!!.value)
            label(value())

            return InputWordKey(this)
        }

        override fun hashCode(): Int {
            return Objects.hash(super.hashCode(), this.word)
        }

        override fun reset() {
            super.reset()

            this.word = null
        }

        // ===================== End: 构建函数 ===================

        // ===================== Start: 构建配置 ===================

        /** @see InputWordKey#word */
        fun word(word: InputWord): Builder {
            this.word = word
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

        /** 构建 [InputWordKey] */
        @JvmStatic
        fun build(c: Consumer<Builder>): InputWordKey {
            return Immutable.Builder.build(builder, c)
        }

        /** 构建携带指定 [InputWord] 的 [InputWordKey] */
        @JvmStatic
        fun build(word: InputWord): InputWordKey {
            return build { b -> b.word(word) }
        }

        @JvmStatic
        fun isEmoji(key: Key?): Boolean {
            return key is InputWordKey && (key as InputWordKey).word is EmojiWord
        }
    }
}