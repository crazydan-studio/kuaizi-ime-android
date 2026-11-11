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

package org.crazydan.studio.app.ime.kuaizi.ui.view.input

import android.text.format.DateUtils
import android.view.View
import android.widget.CheckBox
import android.widget.TextView
import androidx.annotation.NonNull
import org.crazydan.studio.app.ime.kuaizi.R
import org.crazydan.studio.app.ime.kuaizi.common.utils.ViewUtils
import org.crazydan.studio.app.ime.kuaizi.common.widget.recycler.RecyclerViewHolder
import org.crazydan.studio.app.ime.kuaizi.core.input.InputFavorite
import org.crazydan.studio.app.ime.kuaizi.core.input.InputTextType
import java.util.Date
import java.util.function.Consumer

class InputFavoriteViewHolder(@NonNull itemView: View) : RecyclerViewHolder(itemView) {
    private val checkboxView: CheckBox = itemView.findViewById(R.id.checkbox)
    private val contentView: TextView = itemView.findViewById(R.id.content)
    private val pasteBtnView: TextView = itemView.findViewById(R.id.btn_paste)

    private val textTypeView: TextView = itemView.findViewById(R.id.text_type)
    private val createdAtView: TextView = itemView.findViewById(R.id.created_at)
    private val usedCountView: TextView = itemView.findViewById(R.id.used_count)

    fun bind(data: InputFavorite, selected: Boolean, onCheck: Consumer<Boolean>, onPaste: Runnable) {
        whenViewReady(this.checkboxView) { v ->
            v.isChecked = selected
            v.setOnClickListener { _ -> onCheck.accept(v.isChecked) }
        }
        whenViewReady(this.pasteBtnView) { v ->
            v.setOnClickListener { _ -> onPaste.run() }
        }

        whenViewReady(this.contentView) { v ->
            var text: CharSequence? = data.text
            if (data.type == InputTextType.html) {
                text = ViewUtils.parseHtml(data.html!!)
            }

            v.setText(text)
        }

        whenViewReady(this.textTypeView) { v ->
            val type = getContext().getString(data.type!!.labelResId)
            val text = getContext().getString(R.string.label_text_type, type)

            v.setText(text)
        }
        whenViewReady(this.createdAtView) { v ->
            val date = format(data.createdAt, false)
            ViewUtils.setText(v, R.string.label_created_at, date)
        }
        whenViewReady(this.usedCountView) { v ->
            val date = format(data.usedAt, true)
            ViewUtils.setText(
                v,
                R.string.label_used_count,
                data.usedCount.toString() + (if (data.usedCount > 0) " @ " + date else "")
            )
        }
    }

    private fun format(date: Date?, withTime: Boolean): String? {
        if (date == null) {
            return null
        }

        val flags = DateUtils.FORMAT_SHOW_YEAR or DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_NUMERIC_DATE
        return DateUtils.formatDateTime(getContext(), date.time, if (withTime) flags or DateUtils.FORMAT_SHOW_TIME else flags)
    }
}
