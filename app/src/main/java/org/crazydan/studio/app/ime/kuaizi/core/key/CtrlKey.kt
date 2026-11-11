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
import java.util.Objects
import java.util.function.Consumer

/**
 * 控制按键
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-06-28
 */
class CtrlKey protected constructor(builder: Builder) : TypedKey<CtrlKey.Type>(builder) {

    @JvmField
    val option: Option<*>?

    init {
        this.option = builder.option
    }

    @Suppress("UNCHECKED_CAST")
    fun <O : Option<*>> option(): O {
        return this.option as O
    }

    override fun toString(): String {
        return this.type.toString() + (if (this.label != null) "(" + this.label + ")" else "")
    }

    enum class Type {
        /** 占位按键 */
        NoOp,
        /** 空格 */
        Space,
        /** 回删 */
        Backspace,

        /** 提交 输入列表 */
        Commit_InputList,
        /** 输入列表 提交选项 */
        Commit_InputList_Option,

        /** 丢弃当前输入 */
        DropInput,
        /** 确认当前输入 */
        ConfirmInput,
        /** 撤回输入 */
        RevokeInput,

        /** 在候选字状态下切换当前输入的拼音拼写 */
        Toggle_Pinyin_Spell,
        /** 在候选字状态下的候选字高级过滤（根据部首、声调等过滤） */
        Filter_PinyinCandidate_advance,
        /** 在候选字状态下根据读音过滤候选字 */
        Filter_PinyinCandidate_by_Spell,
        /** 在候选字状态下根据部首过滤候选字 */
        Filter_PinyinCandidate_by_Radical,
        /** 确认候选字过滤条件 */
        Confirm_PinyinCandidate_Filter,

        /** 定位 目标编辑器 光标 */
        Editor_Cursor_Locator,
        /** 选择 目标编辑器 内容 */
        Editor_Range_Selector,
        /** 编辑 目标编辑器 */
        Edit_Editor,

        /** 回车 */
        Enter,
        /** 退回到前序状态或原键盘 */
        Exit,

        /** 切换左右手模式 */
        Switch_HandMode,
        /** 切换键盘 */
        Switch_Keyboard,

        /** 切换表情符号分组 */
        Toggle_Emoji_Group,
        /** 切换标点符号分组 */
        Toggle_Symbol_Group,

        /** X 型输入的当前激活块 */
        XPad_Active_Block,
        /** X 型输入的字符按键 */
        XPad_Char_Key,
        /** X 型输入演示终止按键：仅用于发送演示终止消息 */
        XPad_Simulation_Terminated,
        ;

        /** 判断指定的 [Key] 是否为当前类型的 [CtrlKey] */
        fun match(key: Key?): Boolean {
            return key is CtrlKey && (key as CtrlKey).type == this
        }
    }

    /** 拼音转换模式 */
    enum class PinyinToggleMode {
        /** z/c/s 与 zh/ch/sh 的转换 */
        zcs_start,
        /** n 与 l 的转换 */
        nl_start,
        /** ing/eng/ang 与 in/en/an 等的转换 */
        ng_end,
    }

    /** 输入候选字提交模式 */
    enum class InputWordCommitMode(@JvmField val label: String) {
        /** 仅拼音 */
        only_pinyin("仅拼音"),
        /** 携带拼音 */
        with_pinyin("带拼音"),
        /** 简体 转换为 繁体 */
        simple_to_trad("简➙繁"),
        /** 繁体 转换为 简体 */
        trad_to_simple("繁➙简"),
        ;
    }

    /** 在控制按键上附加的选项信息 */
    class Option<T>(
        @JvmField val value: T,
    ) {

        override fun equals(o: Any?): Boolean {
            if (this === o) {
                return true
            }
            if (o == null || javaClass != o.javaClass) {
                return false
            }

            val that = o as Option<*>
            return Objects.equals(this.value, that.value)
        }

        override fun hashCode(): Int {
            return Objects.hash(this.value)
        }
    }

    /** [CtrlKey] 的构建器 */
    class Builder internal constructor() : TypedKey.Builder<Builder, CtrlKey, CtrlKey.Type>(30) {

        var option: Option<*>? = null

        // ===================== Start: 构建函数 ===================

        override fun doBuild(): CtrlKey {
            when (type()) {
                Type.Enter -> label("回车")
                Type.Space -> label("空格")
                Type.Backspace -> label("回删")
                else -> {}
            }

            when (type()) {
                Type.Space -> value(" ")
                Type.Enter -> value("\n")
                else -> value(label())
            }

            return CtrlKey(this)
        }

        override fun hashCode(): Int {
            return Objects.hash(super.hashCode(), this.option)
        }

        override fun reset() {
            super.reset()

            this.option = null
        }

        // ===================== End: 构建函数 ===================

        // ===================== Start: 构建配置 ===================

        override fun from(key: CtrlKey): Builder {
            return super.from(key).option(key.option)
        }

        /** @see CtrlKey#option */
        fun option(option: Option<*>?): Builder {
            this.option = option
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

        /** 构建 [CtrlKey] */
        @JvmStatic
        fun build(c: Consumer<Builder>): CtrlKey {
            return Immutable.Builder.build(builder, c)
        }

        /** 构建指定类型的 [CtrlKey] */
        @JvmStatic
        fun build(type: Type): CtrlKey {
            return build { b -> b.type(type) }
        }
    }
}