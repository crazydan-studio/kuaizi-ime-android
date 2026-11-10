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

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.CornerPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.PointF
import android.graphics.Rect
import android.graphics.drawable.Drawable
import androidx.annotation.NonNull
import org.crazydan.studio.app.ime.kuaizi.common.utils.ThemeUtils
import org.crazydan.studio.app.ime.kuaizi.common.utils.ViewUtils
import org.hexworks.mixite.core.api.HexagonOrientation

/**
 * 正六边形绘图
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-07-01
 */
class HexagonDrawable(private val orientation: HexagonOrientation) : Drawable() {
    private val paint: Paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path: Path = Path()

    private var fillColor: Int? = null
    private var border: String? = null
    private var shadow: String? = null

    override fun onBoundsChange(bounds: Rect) {
        resetPath(bounds)
    }

    override fun draw(canvas: Canvas) {
        if (this.fillColor != null) {
            ThemeUtils.applyShadow(this.paint, this.shadow)
            this.paint.style = Paint.Style.FILL
            this.paint.color = this.fillColor!!

            canvas.drawPath(this.path, this.paint)
        }

        if (ThemeUtils.applyBorder(this.paint, this.border)) {
            this.paint.clearShadowLayer()

            canvas.drawPath(this.path, this.paint)
        }
    }

    fun setFillColor(color: Int) {
        this.fillColor = color
    }

    fun setBorder(border: String) {
        this.border = border
    }

    fun setShadow(shadow: String) {
        this.shadow = shadow
    }

    /** 绘制圆角 */
    fun setCornerRadius(radius: Float) {
        val effect = CornerPathEffect(radius)

        this.paint.pathEffect = effect
    }

    override fun setAlpha(alpha: Int) {
        this.paint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        this.paint.colorFilter = colorFilter
    }

    override fun getOpacity(): Int {
        return PixelFormat.TRANSPARENT
    }

    private fun resetPath(bounds: Rect) {
        this.path.reset()

        val center = PointF(bounds.width() / 2f, bounds.height() / 2f)
        // Note：bounds 的坐标从 (0, 0) 开始，且其为正方形，故而，半径与中心位置相同
        val radius = if (this.orientation == HexagonOrientation.FLAT_TOP) center.x else center.y

        ViewUtils.drawHexagon(this.path, this.orientation, center, radius)
    }
}