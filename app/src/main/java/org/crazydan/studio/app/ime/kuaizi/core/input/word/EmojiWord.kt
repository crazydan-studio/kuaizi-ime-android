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
import java.util.function.Consumer

/**
 * 表情字
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-08-26
 */
class EmojiWord protected constructor(builder: Builder) : InputWord(builder) {

    override fun toString(): String {
        return this.value!!
    }

    /** [EmojiWord] 的构建器 */
    class Builder : InputWord.Builder<Builder, EmojiWord>() {

        // ===================== Start: 构建函数 ===================

        override fun build(): EmojiWord {
            return EmojiWord(this)
        }

        // ===================== End: 构建函数 ===================

        // ===================== Start: 构建配置 ===================

        // ===================== End: 构建配置 ===================
    }

    companion object {
        private val builder = Builder()

        /** 构建 [EmojiWord] */
        @JvmStatic
        fun build(c: Consumer<Builder>): EmojiWord {
            return Immutable.Builder.build(builder, c)
        }
    }
}