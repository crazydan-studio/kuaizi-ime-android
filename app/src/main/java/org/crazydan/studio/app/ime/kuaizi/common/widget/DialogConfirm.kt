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

package org.crazydan.studio.app.ime.kuaizi.common.widget

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.view.animation.Animation
import android.view.animation.AnimationUtils
import android.widget.FrameLayout
import android.widget.TextView
import org.crazydan.studio.app.ime.kuaizi.R
import org.crazydan.studio.app.ime.kuaizi.common.utils.ThemeUtils
import org.crazydan.studio.app.ime.kuaizi.common.utils.ViewUtils

/**
 * 确认对话框
 * <p/>
 * 内嵌在 [FrameLayout] 类型的布局容器 [parent] 内
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2025-03-14
 */
class DialogConfirm private constructor(
    private val parent: ViewGroup,
    private val anchor: View?,
) {
    private var message: CharSequence? = null

    private var negativeBtn: Button? = null
    private var positiveBtn: Button? = null

    private var cancelable: Runnable? = null

    fun setMessage(resId: Int, vararg args: Any?): DialogConfirm {
        val message = getString(resId, *args)
        return setMessage(message)
    }

    fun setMessage(message: CharSequence): DialogConfirm {
        this.message = message
        return this
    }

    fun setNegativeButton(resId: Int, listener: View.OnClickListener?): DialogConfirm {
        this.negativeBtn = Button(getString(resId), listener)
        return this
    }

    fun setPositiveButton(resId: Int, listener: View.OnClickListener?): DialogConfirm {
        this.positiveBtn = Button(getString(resId), listener)
        return this
    }

    fun show(): DialogConfirm {
        // 已显示，则不再处理
        if (this.cancelable != null) {
            return this
        }

        val contentView = createContentView()
        val contentViewLayout = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        // 锚点视图仅用于定位弹窗所属的父窗口，且该父窗口应该采用 FrameLayout，以便于弹窗始终在最上层显示
        val parent = if (this.anchor != null) this.anchor.parent as ViewGroup else this.parent
        parent.addView(contentView, contentViewLayout)

        // 显示与退出动画
        val context = getContext()
        val enterAnimResId = ThemeUtils.getResourceByAttrId(context, R.attr.anim_fade_in)
        val exitAnimResId = ThemeUtils.getResourceByAttrId(context, R.attr.anim_fade_out)

        val enterAnimation = AnimationUtils.loadAnimation(context, enterAnimResId)
        val exitAnimation = AnimationUtils.loadAnimation(context, exitAnimResId)

        contentView.startAnimation(enterAnimation)

        this.cancelable = Runnable {
            exitAnimation.setAnimationListener(object : Animation.AnimationListener {
                override fun onAnimationStart(animation: Animation) {}

                override fun onAnimationEnd(animation: Animation) {
                    this@DialogConfirm.cancelable = null

                    ViewUtils.hide(contentView)
                    parent.removeView(contentView)
                }

                override fun onAnimationRepeat(animation: Animation) {}
            })

            contentView.startAnimation(exitAnimation)
        }

        return this
    }

    fun dismiss() {
        this.cancelable?.run()
    }

    private fun getContext(): Context {
        return this.parent.context
    }

    private fun createContentView(): View {
        val context = getContext()

        val rootView = View.inflate(context, R.layout.dialog_confirm_view, null)
        // 阻止事件向上层视图传播，从而保证窗口的模态特性
        rootView.setOnTouchListener { _, _ -> true }

        val messageView = rootView.findViewById<TextView>(R.id.message)
        messageView.text = this.message

        val negativeBtnView = rootView.findViewById<TextView>(R.id.btn_negative)
        initButtonView(negativeBtnView, this.negativeBtn)

        val positiveBtnView = rootView.findViewById<TextView>(R.id.btn_positive)
        initButtonView(positiveBtnView, this.positiveBtn)

        val contentView = rootView.findViewById<View>(R.id.content)
        ViewUtils.addShadow(contentView, R.attr.dialog_shadow_style)

        return rootView
    }

    private fun getString(resId: Int, vararg args: Any?): String {
        return getContext().getString(resId, *args)
    }

    private fun initButtonView(view: TextView, btn: Button?) {
        if (btn == null) {
            view.setOnClickListener(null)
            ViewUtils.hide(view)
            return
        }

        view.text = btn.text
        view.setOnClickListener { v ->
            btn.listener?.onClick(v)
            dismiss()
        }
    }

    private class Button(val text: String, val listener: View.OnClickListener?)

    companion object {
        @JvmStatic
        fun with(parent: ViewGroup): DialogConfirm {
            return DialogConfirm(parent, parent.findViewById(R.id.popup_confirm_anchor))
        }
    }
}