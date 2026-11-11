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

package org.crazydan.studio.app.ime.kuaizi.ui.guide

import android.content.Context
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.view.View
import android.widget.FrameLayout
import org.crazydan.studio.app.ime.kuaizi.R
import org.crazydan.studio.app.ime.kuaizi.common.utils.ThemeUtils
import org.crazydan.studio.app.ime.kuaizi.common.utils.ViewUtils
import org.crazydan.studio.app.ime.kuaizi.core.Key
import org.crazydan.studio.app.ime.kuaizi.ui.view.KeyboardView
import org.hexworks.mixite.core.api.HexagonOrientation
import java.util.HashMap
import java.util.LinkedHashMap
import java.util.Locale

class KeyboardSandboxView(
    context: Context,
    attrs: AttributeSet?,
) : FrameLayout(context, attrs), KeyImageRender {

    private val keys: LinkedHashMap<String, Key> = LinkedHashMap()
    private val imageCache: HashMap<String, Drawable?> = HashMap()

    private var keyboardView: KeyboardView? = null

    /** 更新视图 */
    fun update(themeResId: Int, gridItemOrientation: HexagonOrientation) {
        // 必须先清除已有的子视图，否则，重复 inflate 会无法即时生效
        removeAllViews()

        ThemeUtils.inflate<View>(this, R.layout.sandbox_keyboard_view, themeResId, true)
        this.keyboardView = findViewById(R.id.keyboard)

        this.imageCache.clear()

        this.keyboardView!!.setGridItemOrientation(gridItemOrientation)
        // Note: 在所要绘制的按键超过矩阵可含按键数量时（8x6），
        // 可适当增加行列数，只要确保与实际按键的相对大小一致且图像不模糊即可
        this.keyboardView!!.update(
            arrayOf(this.keys.values.toTypedArray() as Array<Key?>), 8, 6, false
        )
    }

    override fun withKey(key: Key?): String {
        if (key == null) {
            return ""
        }

        val code = "key-hash:" + key.hashCode()
        if (!this.keys.containsKey(code)) {
            this.keys[code] = key
        }
        return code
    }

    override fun renderKey(code: String, width: Int, height: Int): Drawable? {
        val key = String.format(Locale.getDefault(), "%s:%d:%d", code, width, height)

        return this.imageCache.computeIfAbsent(key) { k ->
            val view = this.keyboardView!!.getItemViewByKey(this.keys[code])
            ViewUtils.toDrawable(view, width, height)
        }
    }
}
