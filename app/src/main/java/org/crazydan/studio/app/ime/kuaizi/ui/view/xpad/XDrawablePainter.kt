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
import android.graphics.PointF
import android.graphics.drawable.Drawable

class XDrawablePainter(drawable: Drawable) : XAlignPainter() {
    private val layer = Layer()

    private val drawable: Drawable = drawable.mutate()

    override fun draw(canvas: Canvas) {
        this.layer.setCanvas(canvas)

        XPainter.inCanvasLayer(canvas, this.layer)
    }

    /** 通过 inner class 降低动态创建 lambda 函数的开销 */
    private inner class Layer : Runnable {
        private var canvas: Canvas? = null

        fun setCanvas(canvas: Canvas) {
            this.canvas = canvas
        }

        override fun run() {
            val w = this@XDrawablePainter.drawable.intrinsicWidth
            val h = this@XDrawablePainter.drawable.intrinsicHeight
            // 按最小比例做长宽的等比例缩放
            val scale = this@XDrawablePainter.mSize / Math.max(w, h)

            val width = (w * scale).toInt().toFloat()
            val height = (h * scale).toInt().toFloat()

            this@XDrawablePainter.drawable.alpha = (this@XDrawablePainter.mAlpha * 255).toInt()
            this@XDrawablePainter.drawable.setBounds(0, 0, width.toInt(), height.toInt())

            if (this@XDrawablePainter.mRotate != 0f) {
                this.canvas!!.rotate(
                    this@XDrawablePainter.mRotate,
                    this@XDrawablePainter.mStart!!.x,
                    this@XDrawablePainter.mStart!!.y
                )
            }

            val offset = PointF(0f, 0f)
            when (this@XDrawablePainter.mAlign) {
                Align.TopLeft -> offset.offset(-width, -height)
                Align.BottomLeft -> offset.offset(-width, 0f)
                Align.TopRight -> offset.offset(0f, -height)
                Align.BottomRight -> offset.offset(0f, 0f)
                Align.TopMiddle -> offset.offset(-width * 0.5f, -height)
                Align.BottomMiddle -> offset.offset(-width * 0.5f, 0f)
                Align.Center -> offset.offset(-width * 0.5f, -height * 0.5f)
                else -> {}
            }

            val x = this@XDrawablePainter.mStart!!.x + offset.x
            val y = this@XDrawablePainter.mStart!!.y + offset.y
            this.canvas!!.translate(x, y)

            this@XDrawablePainter.drawable.draw(this.canvas!!)
        }
    }
}
