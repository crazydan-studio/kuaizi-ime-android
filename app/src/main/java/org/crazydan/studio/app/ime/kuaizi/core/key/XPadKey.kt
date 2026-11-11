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
import java.util.Arrays
import java.util.Objects
import java.util.function.Consumer

/**
 * 将 X 型输入键盘作为普通按键，以便于与其他普通按键进行统一布局
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-11-04
 */
class XPadKey protected constructor(builder: Builder) : Key(builder), Comparable<XPadKey> {
    /** #0 区按键 */
    @JvmField
    val zone_0_key: Key?
    /** #1 区按键 */
    @JvmField
    val zone_1_keys: Array<Key?>?
    /** #2 区按键 */
    @JvmField
    val zone_2_keys: Array<Array<Array<Key?>>>?

    init {
        this.zone_0_key = builder.zone_0_key
        this.zone_1_keys = builder.zone_1_keys
        this.zone_2_keys = builder.zone_2_keys
    }

    /** 不同的 XPad 按键，即使其内部按键不同，也视为相同，以避免其视图被重建，确保手势消息不被中断 */
    override fun compareTo(o: XPadKey): Int {
        return 0
    }

    override fun toString(): String {
        return javaClass.simpleName
    }

    /** [XPadKey] 的构建器 */
    class Builder internal constructor() : Key.Builder<Builder, XPadKey>(0) {

        var zone_0_key: Key? = null
        var zone_1_keys: Array<Key?>? = null
        var zone_2_keys: Array<Array<Array<Key?>>>? = null

        // ===================== Start: 构建函数 ===================

        override fun doBuild(): XPadKey {
            return XPadKey(this)
        }

        override fun hashCode(): Int {
            return Objects.hash(
                super.hashCode(),
                this.zone_0_key,
                Arrays.hashCode(this.zone_1_keys),
                Arrays.deepHashCode(this.zone_2_keys)
            )
        }

        override fun reset() {
            super.reset()

            this.zone_0_key = null
            this.zone_1_keys = null
            this.zone_2_keys = null
        }

        // ===================== End: 构建函数 ===================

        // ===================== Start: 构建配置 ===================

        /** @see XPadKey#zone_0_key */
        fun zone_0_key(zone_0_key: Key?): Builder {
            this.zone_0_key = zone_0_key
            return this
        }

        /** @see XPadKey#zone_1_keys */
        fun zone_1_keys(zone_1_keys: Array<Key?>?): Builder {
            this.zone_1_keys = zone_1_keys
            return this
        }

        /** @see XPadKey#zone_2_keys */
        fun zone_2_keys(zone_2_keys: Array<Array<Array<Key?>>>?): Builder {
            this.zone_2_keys = zone_2_keys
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

        /** 构建 [XPadKey] */
        @JvmStatic
        fun build(c: Consumer<Builder>): XPadKey {
            return Immutable.Builder.build(builder, c)
        }
    }
}