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
import java.util.function.Consumer

/**
 * [Favoriteboard] 的上下文
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2025-02-21
 */
class FavoriteboardContext protected constructor(builder: Builder) : BaseInputContext(builder) {
    // <<<<<<<<<<<<<<<<<<<<<<<<< 配置信息
    /** 已使用的剪贴数据标识 */
    @JvmField
    val usedClipCode: String?

    /** 是否已禁用剪贴数据 */
    @JvmField
    val clipsDisabled: Boolean
    // >>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>

    init {
        this.usedClipCode = builder.usedClipCode
        this.clipsDisabled = builder.clipsDisabled
    }

    /** [FavoriteboardContext] 的构建器 */
    class Builder constructor() : BaseInputContext.Builder<Builder, FavoriteboardContext>(1) {

        var usedClipCode: String? = null
        var clipsDisabled: Boolean = false

        // ===================== Start: 构建函数 ===================

        override fun doBuild(): FavoriteboardContext {
            return FavoriteboardContext(this)
        }

        override fun reset() {
            super.reset()

            this.usedClipCode = null
            this.clipsDisabled = false
        }

        override fun hashCode(): Int {
            return Objects.hash(super.hashCode(), this.usedClipCode, this.clipsDisabled)
        }

        // ===================== End: 构建函数 ===================

        // ===================== Start: 构建配置 ===================

        /** @see FavoriteboardContext#usedClipCode */
        fun usedClipCode(usedClipCode: String?): Builder {
            this.usedClipCode = usedClipCode
            return this
        }

        /** @see FavoriteboardContext#clipsDisabled */
        fun clipsDisabled(clipsDisabled: Boolean): Builder {
            this.clipsDisabled = clipsDisabled
            return this
        }

        // ===================== End: 构建配置 ===================
    }

    companion object {
        private val builder = Builder()

        /** 构建 [FavoriteboardContext] */
        @JvmStatic
        fun build(c: Consumer<Builder>): FavoriteboardContext {
            @Suppress("UNCHECKED_CAST")
            val b = builder as Immutable.CachableBuilder<FavoriteboardContext>
            b.reset()
            c.accept(builder)

            return b.build()
        }
    }
}