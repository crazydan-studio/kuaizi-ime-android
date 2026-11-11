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
import org.crazydan.studio.app.ime.kuaizi.conf.Config
import org.crazydan.studio.app.ime.kuaizi.conf.ConfigKey
import java.util.Objects
import java.util.function.Consumer

/**
 * [Inputboard] 的上下文
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2024-12-15
 */
class InputboardContext protected constructor(builder: Builder) : BaseInputContext(builder) {
    // <<<<<<<<<<<<<<<<<<<<<<<<< 配置信息
    /** 是否优先使用候选字的变体：主要针对拼音输入的候选字 */
    @JvmField
    val useCandidateVariantFirst: Boolean
    // >>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>

    init {
        this.useCandidateVariantFirst = builder.useCandidateVariantFirst
    }

    /** 创建默认的 [Input.Option] */
    fun createInputOption(): Input.Option {
        return Input.Option(null, this.useCandidateVariantFirst)
    }

    /** [InputboardContext] 的构建器 */
    class Builder constructor() : BaseInputContext.Builder<Builder, InputboardContext>(1) {

        var useCandidateVariantFirst: Boolean = false

        // ===================== Start: 构建函数 ===================

        override fun doBuild(): InputboardContext {
            return InputboardContext(this)
        }

        override fun reset() {
            super.reset()

            this.useCandidateVariantFirst = false
        }

        override fun hashCode(): Int {
            return Objects.hash(super.hashCode(), this.useCandidateVariantFirst)
        }

        // ===================== End: 构建函数 ===================

        // ===================== Start: 构建配置 ===================

        /** 设置配置信息 */
        fun config(config: Config): Builder {
            this.useCandidateVariantFirst = config.bool(ConfigKey.enable_candidate_variant_first) ?: false

            return this
        }

        // ===================== End: 构建配置 ===================
    }

    companion object {
        private val builder = Builder()

        /** 构建 [InputboardContext] */
        @JvmStatic
        fun build(c: Consumer<Builder>): InputboardContext {
            @Suppress("UNCHECKED_CAST")
            val b = builder as Immutable.CachableBuilder<InputboardContext>
            b.reset()
            c.accept(builder)

            return b.build()
        }
    }
}