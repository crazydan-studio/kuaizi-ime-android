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

package org.crazydan.studio.app.ime.kuaizi.ui.view.input.quick

import android.view.View
import android.widget.TextView
import androidx.annotation.NonNull
import org.crazydan.studio.app.ime.kuaizi.R
import org.crazydan.studio.app.ime.kuaizi.core.input.InputClip
import org.crazydan.studio.app.ime.kuaizi.core.input.InputTextType

class InputClipViewHolder(@NonNull itemView: View) : InputQuickViewHolder(itemView) {
    private val textView: TextView = itemView.findViewById(R.id.clip_text)

    override fun bind(data: Any?) {
        val clip = data as InputClip

        whenViewReady(this.textView) { _ ->
            val text: String = when (clip.type) {
                InputTextType.text, InputTextType.html -> {
                    getContext().getString(R.string.title_clip_paste_content)
                }
                else -> {
                    val value = getContext().getString(clip.type!!.labelResId)
                    getContext().getString(R.string.title_clip_paste_placeholder, value)
                }
            }
            this.textView.setText(text)
        }
    }
}
