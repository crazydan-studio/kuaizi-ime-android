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

package org.crazydan.studio.app.ime.kuaizi.common.utils

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.res.TypedArray
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.util.TypedValue
import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import org.crazydan.studio.app.ime.kuaizi.common.widget.Shadow
import java.util.function.Consumer

/**
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-09-07
 */
object ThemeUtils {

    /** 通过属性 id 获取资源 id */
    @JvmStatic
    fun getResourceByAttrId(context: Context, attrId: Int): Int {
        return getValue(context, attrId).resourceId
    }

    /** 通过属性 id 获取颜色值 */
    @JvmStatic
    fun getColorByAttrId(context: Context, attrId: Int): Int {
        // https://stackoverflow.com/questions/17277618/get-color-value-programmatically-when-its-a-reference-theme#answer-17277714
        return getValue(context, attrId).data
    }

    /** 通过属性 id 获取字符串值 */
    @JvmStatic
    fun getStringByAttrId(context: Context, attrId: Int): String {
        return getValue(context, attrId).string.toString()
    }

    /** 构造资源视图并应用指定的主题样式 */
    @JvmStatic
    @Suppress("UNCHECKED_CAST")
    fun <T : View> inflate(root: ViewGroup, resId: Int, themeResId: Int, attachToRoot: Boolean): T {
        // https://stackoverflow.com/questions/65433795/unable-to-update-the-day-and-night-modes-in-android-with-window-manager-screens#answer-67340930
        val ctx = ContextThemeWrapper(root.context, themeResId)

        return LayoutInflater.from(ctx).inflate(resId, root, attachToRoot) as T
    }

    /** 应用阴影 */
    @JvmStatic
    fun applyShadow(paint: Paint, shadow: String?) {
        val s = Shadow.parse(shadow)
        if (s == null) {
            return
        }

        paint.setShadowLayer(s.radius, s.dx, s.dy, s.color)
    }

    /** 应用边框 */
    @JvmStatic
    fun applyBorder(paint: Paint, border: String?): Boolean {
        if (border == null || border.trim().isEmpty()) {
            return false
        }

        val splits = border.trim().split("\\s+".toRegex())
        val width = ScreenUtils.dpToPx(splits[0].toFloat())
        val color = Color.parseColor(splits[1])

        if (width > 0) {
            paint.style = Paint.Style.STROKE
            paint.color = color
            paint.strokeWidth = width

            return true
        }
        return false
    }

    /** 获取指定 R.style 中的属性值，返回结果的属性值顺序与参数 attrs 中的属性顺序一致 */
    @JvmStatic
    fun getStyledAttrs(context: Context, styleResId: Int, attrs: IntArray): IntArray {
        val results = IntArray(attrs.size)

        context.obtainStyledAttributes(styleResId, attrs).use { typedArray ->
            for (i in attrs.indices) {
                results[i] = typedArray.getResourceId(i, 0)
            }
        }
        return results
    }

    @JvmStatic
    fun applyStyledAttrs(
        context: Context, attrSet: AttributeSet?, attrs: IntArray, apply: Consumer<TypedArray>
    ) {
        context.obtainStyledAttributes(attrSet, attrs).use { typedArray ->
            apply.accept(typedArray)
        }
    }

    /** 获取主题中设置的 attrId 的值 */
    @JvmStatic
    fun getValue(context: Context, attrId: Int): TypedValue {
        val typedValue = TypedValue()
        context.theme.resolveAttribute(attrId, typedValue, true)

        return typedValue
    }

    /** 更新 [Activity] 的主题，并重启 [Activity] */
    @JvmStatic
    fun changeTheme(activity: Activity, themeResId: Int) {
        val intent = activity.intent

        activity.setTheme(themeResId)

        activity.finish()
        activity.startActivity(intent)
    }
}