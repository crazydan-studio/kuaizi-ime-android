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

package org.crazydan.studio.app.ime.kuaizi.ui.view

import android.content.Context
import android.util.AttributeSet
import android.view.View
import androidx.annotation.NonNull
import androidx.annotation.Nullable
import org.crazydan.studio.app.ime.kuaizi.common.utils.ThemeUtils
import org.crazydan.studio.app.ime.kuaizi.common.utils.ViewUtils
import org.crazydan.studio.app.ime.kuaizi.conf.Config
import org.crazydan.studio.app.ime.kuaizi.conf.ConfigKey
import org.crazydan.studio.app.ime.kuaizi.core.Keyboard
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsg

abstract class BaseThemedView(
    @NonNull context: Context,
    @Nullable attrs: AttributeSet?,
    private val layoutResId: Int,
    private val reverseLayoutDirection: Boolean,
) : BaseMsgListenerView(context, attrs) {

    override fun setConfig(config: Config) {
        super.setConfig(config)

        doLayout()
        updateLayoutDirection()
    }

    /** 布局视图 */
    protected open fun doLayout() {
        // 必须先清除已有的子视图，否则，重复 inflate 会无法即时生效
        removeAllViews()

        val context = context
        val theme: Keyboard.Theme? = this.config!!.get(ConfigKey.theme)
        val themeResId = theme!!.getResId(context)

        ThemeUtils.inflate<View>(this, this.layoutResId, themeResId, true)
    }

    override fun onMsg(msg: InputMsg) {
        this.log.beginTreeLog("Handle %s") { arrayOf<Any?>(msg.javaClass) }
            .debug("Message Type: %s") { arrayOf<Any?>(msg.type) }
            .debug("Message Data: %s") { arrayOf<Any?>(msg.data<org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgData>()) }

        if (!handleInputMsg(msg)) {
            handleMsg(msg)
        }

        this.log.endTreeLog()
    }

    /** 仅处理除主题变更以外的消息 */
    protected abstract fun handleMsg(msg: InputMsg)

    private fun handleInputMsg(msg: InputMsg): Boolean {
        when (msg.type) {
            org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgType.Keyboard_Theme_Switch_Done -> {
                doLayout()
                return true
            }
            org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgType.Keyboard_HandMode_Switch_Done -> {
                updateLayoutDirection()
                return true
            }
            else -> {}
        }
        return false
    }

    protected open fun updateLayoutDirection() {
        updateLayoutDirection(this, this.reverseLayoutDirection)
    }

    protected fun updateLayoutDirection(view: View, reverse: Boolean) {
        val handMode: Keyboard.HandMode? = this.config!!.get(ConfigKey.hand_mode)

        ViewUtils.updateLayoutDirection(view, handMode!!, reverse)

        this.log.debug("Update layout direction: mode=%s, reverse=%s") { arrayOf<Any?>(handMode, reverse) }
    }
}
