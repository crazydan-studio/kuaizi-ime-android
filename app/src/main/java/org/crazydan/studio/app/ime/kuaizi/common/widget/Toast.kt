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

import android.text.Spanned
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import com.google.android.material.snackbar.Snackbar
import org.crazydan.studio.app.ime.kuaizi.R
import org.crazydan.studio.app.ime.kuaizi.common.utils.ViewUtils

/**
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2025-02-12
 */
class Toast private constructor(private val root: View) {
    private val anchor: View? = root.findViewById(R.id.toast_anchor)

    private var text: CharSequence? = null
    private var duration: Int = 0

    private var actionText: CharSequence? = null
    private var actionListener: View.OnClickListener? = null

    fun setText(resId: Int): Toast {
        return setText(this.root.context.getText(resId))
    }

    fun setText(text: CharSequence): Toast {
        this.text = text
        return this
    }

    fun setHtml(html: String, vararg args: Any?): Toast {
        val text = ViewUtils.parseHtml(html, *args)
        return setText(text)
    }

    fun setDuration(duration: Int): Toast {
        this.duration = duration
        return this
    }

    fun setAction(resId: Int, listener: View.OnClickListener): Toast {
        return setAction(this.root.context.getText(resId), listener)
    }

    fun setAction(text: CharSequence, listener: View.OnClickListener?): Toast {
        this.actionText = text
        this.actionListener = listener
        return this
    }

    fun show() {
        // Note: Snackbar 将自动管理多个实例，确保将前一个隐藏后再显示下一个
        val snackbar = Snackbar.make(this.root, this.text!!, this.duration)
            .setAnchorView(this.anchor)
            .setAction(this.actionText, this.actionListener)
        val snackbarView = snackbar.view

        val textView = snackbarView.findViewById<TextView>(com.google.android.material.R.id.snackbar_text)
        textView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)

        // TODO Snackbar 自适应内容高度无效，暂时不清楚原因
        val params = snackbarView.layoutParams
        params.height = ViewGroup.LayoutParams.WRAP_CONTENT
        snackbarView.layoutParams = params

        snackbar.show()
    }

    companion object {
        @JvmField
        val LENGTH_SHORT: Int = Snackbar.LENGTH_SHORT

        @JvmField
        val LENGTH_LONG: Int = Snackbar.LENGTH_LONG

        @JvmField
        val LENGTH_INDEFINITE: Int = Snackbar.LENGTH_INDEFINITE

        @JvmStatic
        fun with(root: View): Toast {
            return Toast(root)
        }
    }
}