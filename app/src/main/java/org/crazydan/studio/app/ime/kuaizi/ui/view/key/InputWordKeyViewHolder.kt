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

package org.crazydan.studio.app.ime.kuaizi.ui.view.key

import android.view.View
import android.widget.TextView
import androidx.annotation.NonNull
import org.crazydan.studio.app.ime.kuaizi.R
import org.crazydan.studio.app.ime.kuaizi.common.utils.CharUtils
import org.crazydan.studio.app.ime.kuaizi.common.utils.ViewUtils
import org.crazydan.studio.app.ime.kuaizi.core.input.InputWord
import org.crazydan.studio.app.ime.kuaizi.core.input.word.PinyinWord
import org.crazydan.studio.app.ime.kuaizi.core.key.InputWordKey
import org.hexworks.mixite.core.api.HexagonOrientation

class InputWordKeyViewHolder(@NonNull itemView: View) : KeyViewHolder<View>(itemView) {
    private val spellView: TextView = this.fgView.findViewById(R.id.word_spell)
    private val wordView: TextView = this.fgView.findViewById(R.id.word)
    private val traditionalMarkView: View = itemView.findViewById(R.id.traditional_mark)

    fun bind(key: InputWordKey, orientation: HexagonOrientation?) {
        super.bind(key, orientation)

        val word = key.word

        whenViewReady(this.traditionalMarkView) { view ->
            val shown = word is PinyinWord && (word as PinyinWord).traditional

            ViewUtils.visible(view, shown)
        }

        val value = if (word != null) word.value else ""
        whenViewReady(this.wordView) { view ->
            updateKeyTextView(key, view, value)
        }

        val spell = if (word is PinyinWord) (word as PinyinWord).spell!!.value else null
        whenViewReady(this.spellView) { view ->
            val shown = !CharUtils.isBlank(spell)

            if (shown) {
                updateKeyTextView(key, view, spell)
            }
            ViewUtils.visible(view, shown)
        }
    }
}
