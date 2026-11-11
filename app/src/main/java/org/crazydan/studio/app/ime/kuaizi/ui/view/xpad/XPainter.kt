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

package org.crazydan.studio.app.ime.kuaizi.ui.view.xpad

import android.graphics.Canvas
import android.graphics.CornerPathEffect
import android.graphics.Paint
import org.crazydan.studio.app.ime.kuaizi.common.utils.ThemeUtils

abstract class XPainter {
    @JvmField
    val paint: Paint = Paint(Paint.ANTI_ALIAS_FLAG)

    protected var mAlpha: Float = 1f

    abstract fun draw(canvas: Canvas)

    protected fun getPaint(): Paint {
        val p = Paint(this.paint)

        if (this.mAlpha < 1f) {
            p.alpha = (this.mAlpha * 255).toInt()
        }
        return p
    }

    fun setAlpha(alpha: Float) {
        this.mAlpha = alpha
    }

    fun setFillColor(color: Int) {
        withFill { this.paint.color = color }
    }

    fun setFillShadow(shadow: String?) {
        withFill { ThemeUtils.applyShadow(this.paint, shadow) }
    }

    fun setStrokeShadow(shadow: String?) {
        withStroke { ThemeUtils.applyShadow(this.paint, shadow) }
    }

    fun setStrokeStyle(style: String?) {
        withStroke { ThemeUtils.applyBorder(this.paint, style) }
    }

    /** 圆角化线的端点 */
    fun setStrokeCap(cap: Paint.Cap) {
        this.paint.strokeCap = cap
    }

    fun setCornerRadius(radius: Float) {
        val effect = CornerPathEffect(radius)

        // Note：若画笔设置了圆角，则 Path#op 将不起作用，原因未知
        this.paint.pathEffect = effect
    }

    private fun withStroke(caller: Runnable) {
        updatePaint(Paint.Style.STROKE, caller)
    }

    private fun withFill(caller: Runnable) {
        updatePaint(Paint.Style.FILL, caller)
    }

    private fun updatePaint(style: Paint.Style, caller: Runnable) {
        caller.run()
        this.paint.style = style
    }

    enum class Align {
        None,
        TopLeft,
        BottomLeft,
        TopRight,
        BottomRight,
        TopMiddle,
        BottomMiddle,
        Center,
    }

    companion object {
        @JvmStatic
        fun inCanvasLayer(canvas: Canvas, caller: Runnable) {
            canvas.save()
            caller.run()
            canvas.restore()
        }
    }
}
