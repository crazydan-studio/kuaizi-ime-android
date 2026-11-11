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

import android.content.Context
import org.crazydan.studio.app.ime.kuaizi.IMESubtype
import org.crazydan.studio.app.ime.kuaizi.R
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsg
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserKeyMsg

/**
 * 键盘，做不同的输入处理
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-06-30
 */
interface Keyboard {

    /** 获取当前键盘类型 */
    fun getType(): Type

    /** 当前键盘是否为主键盘，即，常驻性键盘，其余类型的键盘均为临时性切换，其在退出后均需要回到切换前所在的主键盘上 */
    fun isMaster(): Boolean {
        return false
    }

    /** 构建 [KeyFactory] */
    fun buildKeyFactory(context: KeyboardContext): KeyFactory

    // ==========================================================

    /** 启动 */
    fun start(context: KeyboardContext)

    /** 重置 */
    fun reset(context: KeyboardContext)

    /** 结束 */
    fun stop(context: KeyboardContext)

    // ==========================================================

    /** 响应来自 [InputList] 的 [InputMsg] 消息 */
    fun onMsg(context: KeyboardContext, msg: InputMsg)

    /** 响应 [UserKeyMsg] 消息 */
    fun onMsg(context: KeyboardContext, msg: UserKeyMsg)

    // ==========================================================

    /** 键盘类型 */
    enum class Type {
        /** 拼音键盘 */
        Pinyin,
        /** 拼音候选字键盘 */
        Pinyin_Candidate,

        /** 算术键盘：支持数学计算 */
        Math,
        /** 拉丁文键盘：含字母、数字，逐字直接录入目标输入组件 */
        Latin,
        /** 数字键盘：纯数字和 +、-、#、* 等符号 */
        Number,
        /** 符号键盘：标点符号等 */
        Symbol,
        /** 表情键盘 */
        Emoji,
        /** 文本编辑键盘：提供复制、粘贴等文本操作 */
        Editor,
        /** 输入列表提交选项键盘：控制提交至目标输入组件的内容形式等 */
        InputList_Commit_Option,

        // 临时控制键盘切换
        /** 由 [IMESubtype] 确定键盘类型 */
        By_ImeSubtype,
        /** 保持当前类型的键盘不变 */
        Keep_Current,
    }

    /** 键盘布局方向 */
    enum class Orientation {
        /** 纵向 */
        portrait,
        /** 横向 */
        landscape,
        ;

        companion object {
            /** 确定键盘布局方向 */
            @JvmStatic
            fun from(context: Context): Orientation {
                return if (context.resources.configuration.orientation
                    == android.content.res.Configuration.ORIENTATION_LANDSCAPE
                ) {
                    landscape
                } else {
                    portrait
                }
            }
        }
    }

    /** 左右手模式 */
    enum class HandMode {
        /** 左手模式 */
        left,
        /** 右手模式 */
        right,
    }

    /** 键盘主题样式 */
    enum class Theme(private val resId: Int) {
        light(R.style.Theme_Kuaizi_IME_Light),
        night(R.style.Theme_Kuaizi_IME_Night),
        follow_system(-1),
        ;

        /** 获取主题资源 id，若其为 [follow_system]，则通过 [from] 确定最终主题，再获取其资源 id */
        fun getResId(context: Context): Int {
            if (this == follow_system) {
                return from(context).resId
            }
            return this.resId
        }

        companion object {
            /** 根据系统主题获取键盘主题，若系统不支持暗黑设置，则返回主题 [light] */
            @JvmStatic
            fun from(context: Context): Theme {
                val themeMode = context.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK

                return when (themeMode) {
                    android.content.res.Configuration.UI_MODE_NIGHT_NO -> light
                    android.content.res.Configuration.UI_MODE_NIGHT_YES -> night
                    else -> light
                }
            }
        }
    }
}