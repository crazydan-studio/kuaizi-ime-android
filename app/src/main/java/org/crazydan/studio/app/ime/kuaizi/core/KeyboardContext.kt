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

import org.crazydan.studio.app.ime.kuaizi.IMESubtype
import org.crazydan.studio.app.ime.kuaizi.common.Immutable
import org.crazydan.studio.app.ime.kuaizi.conf.Config
import org.crazydan.studio.app.ime.kuaizi.conf.ConfigKey
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserKeyMsg
import java.util.Objects
import java.util.function.Consumer

/**
 * [Keyboard] 的上下文，以参数形式向键盘传递上下文信息
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2024-12-23
 */
class KeyboardContext protected constructor(builder: Builder) : BaseInputContext(builder) {
    /** 与当前上下文直接关联的 [Key]，一般为触发 [UserKeyMsg] 消息所对应的按键，可能为 null */
    @JvmField
    val key: Key?

    // <<<<<<<<<<<<<<<<<<<<<<<<< 配置信息
    /** 原键盘类型 */
    @JvmField
    val keyboardPrevType: Keyboard.Type?

    /** 左右手使用模式 */
    @JvmField
    val keyboardHandMode: Keyboard.HandMode?

    /** 可被视为移动的最短像素值距离 */
    @JvmField
    val movingThresholdInPx: Int

    /** 是否采用单行输入模式 */
    @JvmField
    val useSingleLineInputMode: Boolean

    /** 是否已启用 X 输入面板 */
    @JvmField
    val xInputPadEnabled: Boolean

    /** 是否已启用在 X 输入面板中让拉丁文输入共用拼音输入的按键布局 */
    @JvmField
    val latinUsePinyinKeysInXInputPadEnabled: Boolean

    /** 是否已禁用对用户输入数据的保存 */
    @JvmField
    val userInputDataDisabled: Boolean

    /** 是否有可撤回的输入提交 */
    @JvmField
    val hasRevokableInputsCommit: Boolean

    /** 是否有可取消的输入清空 */
    @JvmField
    val hasCancellableInputsClean: Boolean
    // >>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>

    init {
        this.key = builder.key

        this.keyboardPrevType = builder.keyboardPrevType
        this.keyboardHandMode = builder.keyboardHandMode
        this.movingThresholdInPx = builder.movingThresholdInPx
        this.useSingleLineInputMode = builder.useSingleLineInputMode

        this.xInputPadEnabled = builder.xInputPadEnabled
        this.latinUsePinyinKeysInXInputPadEnabled = builder.latinUsePinyinKeysInXInputPadEnabled
        this.userInputDataDisabled = builder.userInputDataDisabled

        this.hasRevokableInputsCommit = builder.hasRevokableInputsCommit
        this.hasCancellableInputsClean = builder.hasCancellableInputsClean
    }

    /** 创建副本 */
    fun copy(c: Consumer<Builder>): KeyboardContext {
        @Suppress("UNCHECKED_CAST")
        val b = builder as Immutable.CachableBuilder<KeyboardContext>
        b.reset()
        b.doCopy(this)
        c.accept(builder)

        return b.build()
    }

    /** [key] 的泛型转换接口，避免编写显式的类型转换代码 */
    @Suppress("UNCHECKED_CAST")
    fun <T : Key> key(): T {
        return this.key as T
    }

    /** [KeyboardContext] 的构建器 */
    class Builder constructor() : BaseInputContext.Builder<Builder, KeyboardContext>(2) {

        var key: Key? = null

        var keyboardPrevType: Keyboard.Type? = null
        var keyboardHandMode: Keyboard.HandMode? = null
        var movingThresholdInPx: Int = 0
        var useSingleLineInputMode: Boolean = false

        var xInputPadEnabled: Boolean = false
        var latinUsePinyinKeysInXInputPadEnabled: Boolean = false
        var userInputDataDisabled: Boolean = false

        var hasRevokableInputsCommit: Boolean = false
        var hasCancellableInputsClean: Boolean = false

        // ===================== Start: 构建函数 ===================

        override fun doBuild(): KeyboardContext {
            return KeyboardContext(this)
        }

        override fun doCopy(source: KeyboardContext) {
            super.doCopy(source)

            key(source.key)

            this.keyboardPrevType = source.keyboardPrevType
            this.keyboardHandMode = source.keyboardHandMode
            this.movingThresholdInPx = source.movingThresholdInPx
            this.useSingleLineInputMode = source.useSingleLineInputMode

            this.xInputPadEnabled = source.xInputPadEnabled
            this.latinUsePinyinKeysInXInputPadEnabled = source.latinUsePinyinKeysInXInputPadEnabled
            this.userInputDataDisabled = source.userInputDataDisabled

            this.hasRevokableInputsCommit = source.hasRevokableInputsCommit
            this.hasCancellableInputsClean = source.hasCancellableInputsClean
        }

        override fun reset() {
            super.reset()

            this.key = null

            this.keyboardPrevType = null
            this.keyboardHandMode = null
            this.movingThresholdInPx = 0
            this.useSingleLineInputMode = false

            this.xInputPadEnabled = false
            this.latinUsePinyinKeysInXInputPadEnabled = false
            this.userInputDataDisabled = false

            this.hasRevokableInputsCommit = false
            this.hasCancellableInputsClean = false
        }

        override fun hashCode(): Int {
            return Objects.hash(
                super.hashCode(),
                this.key,
                this.keyboardPrevType,
                this.keyboardHandMode,
                this.movingThresholdInPx,
                this.useSingleLineInputMode,
                this.xInputPadEnabled,
                this.latinUsePinyinKeysInXInputPadEnabled,
                this.userInputDataDisabled,
                this.hasRevokableInputsCommit,
                this.hasCancellableInputsClean
            )
        }

        // ===================== End: 构建函数 ===================

        // ===================== Start: 构建配置 ===================

        /** 设置配置信息 */
        fun config(config: Config, inputboard: Inputboard): Builder {
            this.keyboardPrevType = config.get<Keyboard.Type>(ConfigKey.prev_keyboard_type)

            this.keyboardHandMode = config.get<Keyboard.HandMode>(ConfigKey.hand_mode)
            this.movingThresholdInPx = config.get<Int>(ConfigKey.scaled_touch_slop) ?: 0
            this.useSingleLineInputMode = config.bool(ConfigKey.single_line_input) ?: false

            this.xInputPadEnabled = config.bool(ConfigKey.enable_x_input_pad) ?: false
            this.latinUsePinyinKeysInXInputPadEnabled =
                (config.bool(ConfigKey.enable_latin_use_pinyin_keys_in_x_input_pad) ?: false)
                // Note: 仅汉字输入环境才支持将拉丁文键盘与拼音键盘的按键布局设置为相同的
                && config.get<IMESubtype>(ConfigKey.ime_subtype) == IMESubtype.hans
            this.userInputDataDisabled = config.bool(ConfigKey.disable_user_input_data) ?: false

            this.hasRevokableInputsCommit = inputboard.canRestoreCommitted()
            this.hasCancellableInputsClean = inputboard.canRestoreCleaned()

            return this
        }

        /** @see KeyboardContext#key */
        fun key(key: Key?): Builder {
            this.key = key
            return this
        }

        // ===================== End: 构建配置 ===================
    }

    companion object {
        private val builder = Builder()

        /** 构建 [KeyboardContext] */
        @JvmStatic
        fun build(c: Consumer<Builder>): KeyboardContext {
            @Suppress("UNCHECKED_CAST")
            val b = builder as Immutable.CachableBuilder<KeyboardContext>
            b.reset()
            c.accept(builder)

            return b.build()
        }
    }
}