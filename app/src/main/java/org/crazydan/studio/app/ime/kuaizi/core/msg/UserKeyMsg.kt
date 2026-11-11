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

package org.crazydan.studio.app.ime.kuaizi.core.msg

import java.util.function.Consumer

import org.crazydan.studio.app.ime.kuaizi.core.Key

/**
 * 用户操作 [Key] 所触发的消息
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2024-12-11
 */
class UserKeyMsg private constructor(builder: Builder) : BaseMsg<UserKeyMsgType, UserKeyMsgData>(builder) {

    /** [UserKeyMsg] 的构建器 */
    class Builder : BaseMsg.Builder<Builder, UserKeyMsg, UserKeyMsgType, UserKeyMsgData>() {

        // ===================== Start: 构建函数 ===================

        override fun build(): UserKeyMsg {
            return UserKeyMsg(this)
        }

        // ===================== End: 构建函数 ===================

        // ===================== Start: 构建配置 ===================

        // ===================== End: 构建配置 ===================
    }

    companion object {
        private val builder = Builder()

        /** 构建 [UserKeyMsg] */
        @JvmStatic
        fun build(c: Consumer<Builder>): UserKeyMsg {
            return org.crazydan.studio.app.ime.kuaizi.common.Immutable.Builder.build(builder, c)
        }
    }
}