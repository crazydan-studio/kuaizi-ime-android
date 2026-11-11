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
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.animation.Animation
import android.view.animation.AnimationUtils
import android.widget.PopupWindow
import android.widget.TextView
import androidx.annotation.NonNull
import androidx.annotation.Nullable
import org.crazydan.studio.app.ime.kuaizi.R
import org.crazydan.studio.app.ime.kuaizi.common.utils.CharUtils
import org.crazydan.studio.app.ime.kuaizi.common.utils.CollectionUtils
import org.crazydan.studio.app.ime.kuaizi.common.utils.ObjectUtils
import org.crazydan.studio.app.ime.kuaizi.common.utils.ScreenUtils
import org.crazydan.studio.app.ime.kuaizi.common.utils.ThemeUtils
import org.crazydan.studio.app.ime.kuaizi.common.utils.ViewUtils
import org.crazydan.studio.app.ime.kuaizi.common.widget.EditorAction
import org.crazydan.studio.app.ime.kuaizi.conf.ConfigKey
import org.crazydan.studio.app.ime.kuaizi.core.input.InputClip
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsg
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgType
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserInputMsg
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserInputMsgType.SingleTap_Btn_Save_As_Favorite
import org.crazydan.studio.app.ime.kuaizi.core.msg.input.EditorEditMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.input.InputCharsInputPopupShowMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.input.InputClipMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.user.UserInputClipMsgData
import java.util.HashMap

class CandidatesView(
    @NonNull context: Context,
    @Nullable attrs: AttributeSet?,
) : BaseThemedView(context, attrs, 0, true) {

    private var popupWindow: PopupWindow? = null
    private var popups: MutableMap<PopupType, Popup>? = null

    init {
        this.popupWindow = createPopupWindow()
    }

    fun destroy() {
        close()

        this.popupWindow = null
        this.popups = null
    }

    fun close() {
        ObjectUtils.invokeWhenNonNull(this.popups) { popups ->
            popups.values.forEach { p -> p.close(true) }
        }

        closePopupWindow()
    }

    // =============================== Start: 视图更新 ===================================

    override fun doLayout() {
        closePopupWindow()

        val context = getContext()
        // 构造候选视图，并继承上下文中的主题配置
        val contentView = View.inflate(context, R.layout.ime_candidates_view, null)
        this.popupWindow!!.contentView = contentView

        val quickListView = contentView.findViewById<InputQuickListView>(R.id.quick_list)
        quickListView.setListener(this)

        val tooltipView = contentView.findViewById<View>(R.id.tooltip)
        val snackbarView = contentView.findViewById<View>(R.id.snackbar)

        ViewUtils.addShadow(tooltipView, R.attr.input_quick_shadow_style)
        ViewUtils.addShadow(snackbarView, R.attr.input_quick_shadow_style)

        this.popups = HashMap<PopupType, Popup>().apply {
            var view = quickListView.parent as View
            var popup = Popup(PopupType.quick_list, view, R.attr.anim_fade_in, R.attr.anim_fade_out)
            put(popup.type, popup)

            view = tooltipView.parent as View
            popup = Popup(PopupType.tooltip, view, R.attr.anim_fade_in, R.attr.anim_fade_out)
            put(popup.type, popup)

            view = snackbarView
            popup = Popup(PopupType.snackbar, view, R.attr.anim_fade_in, R.attr.anim_fade_out)
            put(popup.type, popup)
        }
    }

    override fun updateLayoutDirection() {
        var popup = popup(PopupType.quick_list)
        // Note: 更改父视图的布局方向可能不会更新列表视图，故而，需直接作用到列表视图上
        val quickListView = popup.view.findViewById<View>(R.id.quick_list)
        updateLayoutDirection(quickListView, true)

        // Note: Snackbar 按普通的方式调整布局方向
        popup = popup(PopupType.snackbar)
        updateLayoutDirection(popup.view, false)
    }

    private fun popup(type: PopupType): Popup {
        val popup = this.popups!![type]
        assert(popup != null)
        return popup!!
    }

    // =============================== End: 视图更新 ===================================

    // =============================== Start: 消息处理 ===================================

    override fun handleMsg(msg: InputMsg) {
        // 不影响视图更新的消息，直接忽略
        when (msg.type) {
            InputMsgType.InputAudio_Play_Doing,
            InputMsgType.Keyboard_State_Change_Done,
            InputMsgType.Keyboard_XPad_Simulation_Terminated,
            InputMsgType.Keyboard_Exit_Done,
            InputMsgType.Keyboard_Close_Done,
            InputMsgType.Keyboard_Close_Doing -> {
                this.log.warn("Ignore message %s") { arrayOf<Any?>(msg.type) }
                return
            }
            else -> {}
        }

        // Note: 快捷输入没有确定的隐藏时机，故而，需针对每个消息做一次处理，在数据为 null 时隐藏，有数据时显示
        showInputQuickList(msg.inputQuickList)

        when (msg.type) {
            InputMsgType.InputChars_Input_Popup_Show_Doing -> {
                val data: InputCharsInputPopupShowMsgData = msg.data()
                showInputKeyTip(data.text, data.hideDelayed)
            }
            InputMsgType.InputChars_Input_Popup_Hide_Doing -> {
                showInputKeyTip(null, false)
            }
            InputMsgType.InputFavorite_Save_Done -> {
                showTooltip(EditorAction.favorite.tipResId)
            }
            InputMsgType.InputFavorite_Paste_Done -> {
                showTooltip(EditorAction.paste.tipResId)
            }
            InputMsgType.Editor_Edit_Doing -> {
                val data: EditorEditMsgData = msg.data()
                on_Editor_Edit_Doing_Msg(data.action!!)
            }
            InputMsgType.InputClip_CanBe_Favorite -> {
                val data: InputClipMsgData = msg.data()
                on_InputClip_CanBe_Favorite_Msg(data)
            }
            else -> {
                this.log.warn("Ignore message %s") { arrayOf<Any?>(msg.type) }
            }
        }
    }

    private fun on_InputClip_CanBe_Favorite_Msg(data: InputClipMsgData) {
        val popup = popup(PopupType.snackbar)
        val view = popup.view

        val textView = view.findViewById<TextView>(R.id.snackbar_text)
        textView.setText(data.source!!.confirmResId)

        val actionBtn = view.findViewById<TextView>(R.id.snackbar_action)
        actionBtn.setText(R.string.btn_save_as_favorite)
        actionBtn.setOnClickListener {
            popup.close()
            saveClipToFavorite(data.clip)
        }

        popup.show(3500L)
    }

    private fun on_Editor_Edit_Doing_Msg(action: EditorAction) {
        // 对编辑内容的操作做气泡提示，以告知用户处理结果，避免静默处理造成的困惑
        // Note: 复制和粘贴可能内容为空，不会提示可收藏，因此，仍需提示
        if (action != EditorAction.favorite) {
            showTooltip(action.tipResId)
        }
    }

    private fun saveClipToFavorite(clip: InputClip?) {
        val data = UserInputClipMsgData(clip)
        val msg = UserInputMsg.build { b -> b.type(SingleTap_Btn_Save_As_Favorite).data(data) }

        onMsg(msg)
    }

    // =============================== End: 消息处理 ===================================

    // ==================== Start: 气泡提示 ==================

    private fun showInputQuickList(dataList: List<*>?) {
        val popup = popup(PopupType.quick_list)
        val view = popup.view.findViewById<InputQuickListView>(R.id.quick_list)

        if (CollectionUtils.isEmpty(dataList)) {
            // Note: 不置空列表，以确保退场动画效果能完整呈现
            popup.close()
        } else {
            view.update(dataList)
            popup.show()
        }
    }

    private fun showInputKeyTip(key: String?, hideDelayed: Boolean) {
        if (this.config!!.bool(ConfigKey.disable_input_key_popup_tips) == true) {
            showTooltip(null, false)
            return
        }

        showTooltip(key, hideDelayed)
    }

    private fun showTooltip(tipResId: Int) {
        val tips = if (tipResId != 0) getContext().getString(tipResId) else null

        showTooltip(tips, true)
    }

    private fun showTooltip(tip: String?, hideDelayed: Boolean) {
        val popup = popup(PopupType.tooltip)
        if (CharUtils.isBlank(tip)) {
            popup.close()
            return
        }

        val textView = popup.view.findViewById<TextView>(R.id.tooltip)
        textView.setText(tip)

        popup.show(if (hideDelayed) 800L else 0L)
    }

    private fun createPopupWindow(): PopupWindow {
        val window = PopupWindow(WindowManager.LayoutParams.MATCH_PARENT,
                                 WindowManager.LayoutParams.WRAP_CONTENT)

        //window.setTouchable(false); // 内容视图不可点击，整个窗口都是直接穿透的
        window.setClippingEnabled(false)
        window.setInputMethodMode(PopupWindow.INPUT_METHOD_NOT_NEEDED)
        window.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        // Note: 动画由内容视图处理，窗口自身直接隐藏或显示
        window.animationStyle = 0

        return window
    }

    private fun closePopupWindow() {
        val window = this.popupWindow!!
        val contentView = window.contentView

        // Note: 先隐藏内容视图，在延迟关闭窗口，以避免其出现跳闪
        ViewUtils.hide(contentView)
        post { window.dismiss() }
    }

    private fun showPopupWindow() {
        val window = this.popupWindow!!
        val contentView = window.contentView
        ViewUtils.show(contentView)

        if (window.isShowing) {
            return
        }

        // 放置于被布局的目标之上
        val target = this
        val params = target.rootView.layoutParams as WindowManager.LayoutParams
        val isInIME = params != null && params.type == WindowManager.LayoutParams.TYPE_INPUT_METHOD

        // Note: 为避免窗口定位出现频繁变动，需固定内容视图的高度
        val contentViewHeight = ScreenUtils.pxFromDimension(target.context, R.dimen.popup_candidates_height).toInt()
        val spacing = ScreenUtils.dpToPx(if (isInIME) 2f else 4f).toInt()

        post {
            val loc = IntArray(2)
            target.getLocationOnScreen(loc)

            val x = 0
            val y = (if (isInIME) 0 else loc[1]) - contentViewHeight - spacing

            // 设置初始显示位置：其仅在未显示时有效
            // 在嵌入应用的模式下，窗口偏移相对于整个屏幕，
            // 而若是输入法形态，则窗口偏移相对于输入法窗口
            window.showAtLocation(target, Gravity.TOP, x, y)
        }
    }

    private fun onPopupShow() {
        showPopupWindow()
    }

    private fun onPopupClose() {
        for (popup in this.popups!!.values) {
            if (!popup.isClosed()) {
                return
            }
        }

        closePopupWindow()
    }

    // ==================== End: 气泡提示 ==================

    private enum class PopupType {
        quick_list,
        tooltip,
        snackbar,
    }

    private enum class PopupState {
        showing,
        shown,
        closing,
        closed,
    }

    private inner class Popup(
        @JvmField val type: PopupType,
        @JvmField val view: View,
        enterAnimAttrId: Int,
        exitAnimAttrId: Int,
    ) {
        private val closeCallback: Runnable

        private val enterAnim: Animation
        private val exitAnim: Animation

        private var state: PopupState

        init {
            this.state = PopupState.closed
            ViewUtils.hide(this.view)

            this.closeCallback = Runnable { close() }

            val context = view.context
            var animResId = ThemeUtils.getResourceByAttrId(context, enterAnimAttrId)
            this.enterAnim = AnimationUtils.loadAnimation(context, animResId)
            this.enterAnim.setAnimationListener(object : Animation.AnimationListener {
                override fun onAnimationStart(animation: Animation) {
                    updateState(PopupState.showing)
                }

                override fun onAnimationEnd(animation: Animation) {
                    updateState(PopupState.shown)
                }

                override fun onAnimationRepeat(animation: Animation) {}
            })

            animResId = ThemeUtils.getResourceByAttrId(context, exitAnimAttrId)
            this.exitAnim = AnimationUtils.loadAnimation(context, animResId)
            this.exitAnim.setAnimationListener(object : Animation.AnimationListener {
                override fun onAnimationStart(animation: Animation) {
                    updateState(PopupState.closing)
                }

                override fun onAnimationEnd(animation: Animation) {
                    ViewUtils.hide(this@Popup.view)
                    updateState(PopupState.closed)
                }

                override fun onAnimationRepeat(animation: Animation) {}
            })
        }

        fun isClosed(): Boolean {
            return this.state == PopupState.closed
        }

        fun show() {
            show(0L)
        }

        fun show(closeDelayMillis: Long) {
            when (this.state) {
                PopupState.shown, PopupState.showing -> {
                    this@CandidatesView.log.debug("Try to show popup %s but state=%s") {
                        arrayOf<Any?>(this.type, this.state)
                    }
                    callDelayClose(closeDelayMillis)
                    return
                }
                PopupState.closing -> {
                    // Note: Animation#cancel 会异步调用监听的 #onAnimationEnd 方法，导致原本应该显示的视图被隐藏
                    this.exitAnim.reset()
                }
                else -> {}
            }

            updateState(PopupState.showing)
            this.view.startAnimation(this.enterAnim)
            // Note: 只有已显示的视图才能应用动画
            ViewUtils.show(this.view)

            callDelayClose(closeDelayMillis)
        }

        fun close() {
            close(false)
        }

        fun close(immediate: Boolean) {
            this.view.removeCallbacks(this.closeCallback)

            if (immediate) {
                this.exitAnim.reset()
                this.enterAnim.reset()

                ViewUtils.hide(this.view)
                updateState(PopupState.closed)
                return
            }

            when (this.state) {
                PopupState.closed, PopupState.closing -> {
                    this@CandidatesView.log.debug("Try to close popup %s but state=%s") {
                        arrayOf<Any?>(this.type, this.state)
                    }
                    return
                }
                PopupState.showing -> {
                    this.enterAnim.reset()
                }
                else -> {}
            }

            updateState(PopupState.closing)
            this.view.startAnimation(this.exitAnim)
            // Note: 只有已显示的视图才能应用动画
            ViewUtils.show(this.view)
        }

        private fun updateState(state: PopupState) {
            this@CandidatesView.log.debug("Update popup state: type=%s, old=%s, new=%s") {
                arrayOf<Any?>(this.type, this.state, state)
            }
            if (this.state == state) {
                return
            }

            this.state = state
            when (this.state) {
                PopupState.showing -> onPopupShow()
                PopupState.closed -> onPopupClose()
                else -> {}
            }
        }

        private fun callDelayClose(delayInMillis: Long) {
            this.view.removeCallbacks(this.closeCallback)

            if (delayInMillis <= 0) {
                return
            }
            this.view.postDelayed(this.closeCallback, delayInMillis)
        }
    }
}
