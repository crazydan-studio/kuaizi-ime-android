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

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.drawable.Drawable
import org.crazydan.studio.app.ime.kuaizi.common.utils.ScreenUtils

/**
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-10-14
 */
class Shadow(
    @JvmField val dx: Float,
    @JvmField val dy: Float,
    @JvmField val radius: Float,
    @JvmField val color: Int,
) {

    fun attachTo(drawable: Drawable?, dstWidth: Int, dstHeight: Int): Bitmap {
        // https://gist.github.com/nickbutcher/4179642450db266f0a33837f2622ace3#file-tiledrawable-kt
        val bitmap = Bitmap.createBitmap(dstWidth, dstHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        drawable!!.setBounds(0, 0, dstWidth, (dstHeight - this.dy).toInt())
        drawable.draw(canvas)

        return attachTo(bitmap, dstWidth, dstHeight)
    }

    fun attachTo(bitmap: Bitmap, dstWidth: Int, dstHeight: Int): Bitmap {
        val srcWidth = bitmap.width
        val srcHeight = bitmap.height

        // https://stackoverflow.com/questions/17783467/drawing-an-outer-shadow-when-drawing-an-image#answer-24579764
        val mask = Bitmap.createBitmap(dstWidth, dstHeight, Bitmap.Config.ALPHA_8)

        val scaleToFit = Matrix()
        val src = RectF(0f, 0f, srcWidth.toFloat(), srcHeight.toFloat())
        val dst = RectF(0f, 0f, dstWidth - this.dx, dstHeight - this.dy)
        scaleToFit.setRectToRect(src, dst, Matrix.ScaleToFit.CENTER)

        val dropShadow = Matrix(scaleToFit)
        dropShadow.postTranslate(this.dx, this.dy)

        val maskCanvas = Canvas(mask)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        maskCanvas.drawBitmap(bitmap, scaleToFit, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_OUT)
        maskCanvas.drawBitmap(bitmap, dropShadow, paint)

        val filter = BlurMaskFilter(this.radius, BlurMaskFilter.Blur.NORMAL)
        paint.reset()
        paint.isAntiAlias = true
        paint.color = this.color
        paint.maskFilter = filter
        paint.isFilterBitmap = true

        val ret = Bitmap.createBitmap(dstWidth, dstHeight, Bitmap.Config.ARGB_8888)
        val retCanvas = Canvas(ret)
        retCanvas.drawBitmap(mask, 0f, 0f, paint)
        retCanvas.drawBitmap(bitmap, scaleToFit, null)
        mask.recycle()

        return ret
    }

    companion object {
        @JvmStatic
        fun parse(shadow: String?): Shadow? {
            if (shadow == null || shadow.trim().isEmpty()) {
                return null
            }

            val splits = shadow.trim().split("\\s+".toRegex())
            val dx = ScreenUtils.dpToPx(splits[0].toFloat())
            val dy = ScreenUtils.dpToPx(splits[1].toFloat())
            val radius = ScreenUtils.dpToPx(splits[2].toFloat())
            val color = Color.parseColor(splits[3])

            return Shadow(dx, dy, radius, color)
        }
    }
}