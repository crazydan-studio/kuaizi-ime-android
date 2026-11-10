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

import android.app.Activity
import android.content.Context
import android.content.DialogInterface
import android.text.Spanned
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import org.crazydan.studio.app.ime.kuaizi.R
import org.crazydan.studio.app.ime.kuaizi.common.utils.ResourceUtils
import org.crazydan.studio.app.ime.kuaizi.common.utils.ViewUtils

/**
 * 告警对话框
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-09-24
 */
class DialogAlert private constructor(private val context: Context) {
    private var view: View? = null
    private var title: CharSequence? = null
    private var message: CharSequence? = null
    private var negativeBtn: Button? = null
    private var positiveBtn: Button? = null
    private var cancelable: Boolean = false

    fun setView(resId: Int): DialogAlert {
        val view = LayoutInflater.from(this.context).inflate(resId, null)
        return setView(view)
    }

    fun setView(view: View): DialogAlert {
        this.view = view
        return this
    }

    fun setTitle(resId: Int, vararg args: Any?): DialogAlert {
        val title = this.context.getString(resId, *args)
        return setTitle(title.trim())
    }

    fun setTitle(title: CharSequence): DialogAlert {
        this.title = title
        return this
    }

    fun setMessage(resId: Int, vararg args: Any?): DialogAlert {
        val message = this.context.getString(resId, *args)
        return setMessage(message.trim())
    }

    fun setRawMessage(rawResId: Int, vararg args: Any?): DialogAlert {
        val message = ResourceUtils.readString(this.context, rawResId, *args)
        return setMessage(message.trim())
    }

    fun setMessage(message: CharSequence): DialogAlert {
        this.message = message
        return this
    }

    fun setNegativeButton(resId: Int, listener: DialogInterface.OnClickListener): DialogAlert {
        this.negativeBtn = Button(this.context.getString(resId), listener)
        return this
    }

    fun setPositiveButton(resId: Int, listener: DialogInterface.OnClickListener): DialogAlert {
        this.positiveBtn = Button(this.context.getString(resId), listener)
        return this
    }

    fun setCancelable(cancelable: Boolean): DialogAlert {
        this.cancelable = cancelable
        return this
    }

    fun show() {
        val titleView = this.view!!.findViewById<TextView>(R.id.title)
        val messageView = this.view!!.findViewById<TextView>(R.id.message)
        val negativeBtnView = this.view!!.findViewById<android.widget.Button>(R.id.btn_negative)
        val positiveBtnView = this.view!!.findViewById<android.widget.Button>(R.id.btn_positive)

        titleView.text = this.title
        if (this.message is Spanned) {
            ViewUtils.setHtmlText(messageView, this.message as Spanned)
        } else {
            ViewUtils.setHtmlText(messageView, this.message!!.toString())
        }

        // Note: AlertDialog 的 context 必须为 activity，不能是应用的 context
        // https://stackoverflow.com/questions/27087983/unable-to-add-window-token-null-is-not-valid-is-your-activity-running#answer-50716727
        val builder = MaterialAlertDialogBuilder(this.context)

        val alert = builder.setView(this.view).setCancelable(this.cancelable).create()
        alert.show()

        if (this.negativeBtn != null) {
            negativeBtnView.text = this.negativeBtn!!.text
            negativeBtnView.setOnClickListener { _ ->
                this.negativeBtn!!.listener.onClick(alert, DialogInterface.BUTTON_NEGATIVE)
                alert.dismiss()
            }
        } else {
            ViewUtils.hide(negativeBtnView)
        }

        if (this.positiveBtn != null) {
            positiveBtnView.text = this.positiveBtn!!.text
            positiveBtnView.setOnClickListener { _ ->
                this.positiveBtn!!.listener.onClick(alert, DialogInterface.BUTTON_POSITIVE)
                alert.dismiss()
            }
        } else {
            ViewUtils.hide(positiveBtnView)
        }
    }

    private class Button(val text: String, val listener: DialogInterface.OnClickListener)

    companion object {
        @JvmStatic
        fun with(context: Activity): DialogAlert {
            return DialogAlert(context)
        }
    }
}