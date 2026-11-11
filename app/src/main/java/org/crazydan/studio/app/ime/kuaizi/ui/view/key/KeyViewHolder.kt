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
import android.widget.ImageView
import android.widget.TextView
import androidx.annotation.NonNull
import org.crazydan.studio.app.ime.kuaizi.R
import org.crazydan.studio.app.ime.kuaizi.common.utils.ScreenUtils
import org.crazydan.studio.app.ime.kuaizi.common.utils.ViewUtils
import org.crazydan.studio.app.ime.kuaizi.common.widget.HexagonDrawable
import org.crazydan.studio.app.ime.kuaizi.common.widget.recycler.RecyclerViewHolder
import org.crazydan.studio.app.ime.kuaizi.core.Key
import org.crazydan.studio.app.ime.kuaizi.core.key.CharKey
import org.crazydan.studio.app.ime.kuaizi.core.key.MathOpKey
import org.crazydan.studio.app.ime.kuaizi.core.key.SymbolKey
import org.hexworks.mixite.core.api.HexagonOrientation

abstract class KeyViewHolder<V : View>(@NonNull itemView: View) : RecyclerViewHolder(itemView) {
    protected val bgView: ImageView? = itemView.findViewById(R.id.bg)
    protected val fgView: V = itemView.findViewById(R.id.fg)

    open fun bind(key: Key, orientation: HexagonOrientation?) {
        if (key.disabled) {
            disable()
        } else {
            enable()
        }

        updateBgView(key, orientation)
    }

    private fun updateBgView(key: Key, orientation: HexagonOrientation?) {
        whenViewReady(this.bgView) { view ->
            if (key.color.bg == null) {
                view.setImageDrawable(null)
                return@whenViewReady
            }
            ViewUtils.enableHardwareAccelerated(view)

            val bgColor = getColorByAttrId(key.color.bg!!)
            val cornerRadius = ScreenUtils.pxFromDimension(getContext(), R.dimen.key_view_corner_radius)

            val drawable = HexagonDrawable(orientation!!)
            drawable.setCornerRadius(cornerRadius)
            drawable.setFillColor(bgColor)

            if (!key.disabled) {
                drawable.setShadow(getStringByAttrId(R.attr.key_shadow_style))
                drawable.setBorder(getStringByAttrId(R.attr.key_border_style))
            } else {
                drawable.setBorder(getStringByAttrId(R.attr.key_disabled_border_style))
            }

            view.setImageDrawable(drawable)
        }
    }

    /** 更新 [Key] 的 [TextView] */
    protected fun updateKeyTextView(key: Key, view: TextView, text: String?) {
        view.setText(text)
        setTextColorByAttrId(view, key.color.fg)
    }

    /** 获取 [Key.label] 的字体大小 */
    protected fun getKeyLabelSizeDimenId(key: Key): Int {
        if (key is SymbolKey
            || CharKey.Type.Symbol.match(key)
            || (key is MathOpKey && !MathOpKey.Type.isOperator(key))
        ) {
            return R.dimen.char_symbol_key_text_size
        }

        val dimen: Int = when (key.label!!.length) {
            6 -> R.dimen.char_key_text_size_4d
            5, 4 -> R.dimen.char_key_text_size_3d
            3 -> R.dimen.char_key_text_size_2d
            2 -> R.dimen.char_key_text_size_1d
            else -> R.dimen.char_key_text_size
        }
        return dimen
    }
}
