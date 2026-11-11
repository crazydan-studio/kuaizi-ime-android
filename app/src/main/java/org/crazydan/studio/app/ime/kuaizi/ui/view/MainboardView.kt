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
import android.content.res.Resources
import android.util.AttributeSet
import android.view.View
import android.widget.TextView
import androidx.annotation.NonNull
import androidx.annotation.Nullable
import org.crazydan.studio.app.ime.kuaizi.R
import org.crazydan.studio.app.ime.kuaizi.common.log.Logger
import org.crazydan.studio.app.ime.kuaizi.common.utils.ScreenUtils
import org.crazydan.studio.app.ime.kuaizi.common.utils.ViewUtils
import org.crazydan.studio.app.ime.kuaizi.common.widget.ViewClosable
import org.crazydan.studio.app.ime.kuaizi.conf.Config
import org.crazydan.studio.app.ime.kuaizi.conf.ConfigKey
import org.crazydan.studio.app.ime.kuaizi.core.Keyboard
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsg
import org.crazydan.studio.app.ime.kuaizi.ui.view.key.XPadKeyViewHolder
import org.crazydan.studio.app.ime.kuaizi.ui.view.xpad.XPadView

class MainboardView(
    @NonNull context: Context,
    @Nullable attrs: AttributeSet?,
) : BaseMsgListenerView(context, attrs), ViewClosable {
    private val warningView: TextView
    private val keyboardView: KeyboardView
    private val inputboardView: InputboardView

    private var needToAddBottomSpacing: Boolean = false

    init {
        // Note: 所布局的视图将作为当前视图的子视图插入，而不会替换当前视图
        View.inflate(context, R.layout.ime_board_main_view, this)

        this.warningView = findViewById(R.id.warning)
        this.keyboardView = findViewById(R.id.keyboard)
        this.keyboardView.setListener(this)

        this.inputboardView = findViewById(R.id.inputboard)
        this.inputboardView.setListener(this)

        // 监听系统导航高度的变化以添加底部空白，避免系统导航遮挡键盘
        setOnApplyWindowInsetsListener { _, insets ->
            val navBarHeight = insets.stableInsetBottom
            if (!needBottomSpacing()) {
                setBottomSpacing(navBarHeight.toFloat())
            }

            insets
        }
    }

    override fun setConfig(config: Config) {
        super.setConfig(config)

        this.keyboardView.setConfig(this.config!!)
        this.inputboardView.setConfig(this.config!!)

        // 做一次强制更新
        updateBottomSpacing(true)
    }

    fun getXPadView(): XPadView? {
        val holder = this.keyboardView.getXPadKeyViewHolder()
        return holder?.getXPad()
    }

    override fun update() {
        this.inputboardView.update()

        updateBottomSpacing(false)
    }

    override fun close() {
    }

    override fun onMsg(msg: InputMsg) {
        this.log.beginTreeLog("Handle %s") { arrayOf<Any?>(msg.javaClass) }
            .debug("Message Type: %s") { arrayOf<Any?>(msg.type) }
            .debug("Message Data: %s") { arrayOf<Any?>(msg.data<org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgData>()) }

        handleMsg(msg)

        this.log.endTreeLog()

        // Note: 涉及重建视图的情况，因此，需在最后转发消息到子视图
        this.keyboardView.onMsg(msg)
        this.inputboardView.onMsg(msg)
    }

    private fun handleMsg(msg: InputMsg) {
        when (msg.type) {
            org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgType.Keyboard_Start_Doing -> {
                toggleShowKeyboardWarning(true)
            }
            org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgType.Keyboard_Start_Done -> {
                toggleShowKeyboardWarning(false)
            }
            else -> {
                this.log.warn("Ignore message %s") { arrayOf<Any?>(msg.type) }
            }
        }
    }

    private fun updateBottomSpacing(force: Boolean) {
        // Note: 仅竖屏模式下需要添加底部空白
        val needSpacing = needBottomSpacing()
        if (!force && this.needToAddBottomSpacing == needSpacing) {
            return
        }
        this.needToAddBottomSpacing = needSpacing

        val height = getBottomSpacingHeight()
        setBottomSpacing(if (needSpacing) height else -1f)
    }

    private fun toggleShowKeyboardWarning(shown: Boolean) {
        ViewUtils.visible(this.keyboardView, !shown)
        ViewUtils.visible(this.warningView, shown)
    }

    private fun needBottomSpacing(): Boolean {
        return this.config!!.bool(ConfigKey.adapt_desktop_swipe_up_gesture) == true
            && this.config!!.bool(ConfigKey.enable_x_input_pad) != true
            && this.config!!.get<Keyboard.Orientation>(ConfigKey.orientation) == Keyboard.Orientation.portrait
    }

    private fun setBottomSpacing(height: Float) {
        var h = height - this.keyboardView.getBottomSpacing()
        h = Math.max(0f, h)

        val origHeight = ScreenUtils.pxFromDimension(context, R.dimen.keyboard_view_height)
        val parent = this.keyboardView.parent as View

        ViewUtils.setHeight(parent, (origHeight + h).toInt())

        this.keyboardView.updateGridBottomReservedHeight(h)
    }

    private fun getBottomSpacingHeight(): Float {
        val resources: Resources = resources

        // 优先选取系统导航的高度
        try {
            val resId = resources.getIdentifier("navigation_bar_height", "dimen", "android")

            return resources.getDimensionPixelSize(resId).toFloat()
        } catch (_: Exception) {
            return ScreenUtils.pxFromDimension(context, R.dimen.keyboard_bottom_spacing)
        }
    }
}
