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
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.graphics.Typeface

class XTextPainter(private val text: String) : XAlignPainter() {
    private val layer = Layer()

    override fun draw(canvas: Canvas) {
        this.layer.setCanvas(canvas)

        XPainter.inCanvasLayer(canvas, this.layer)
    }

    fun enableBoldText() {
        this.paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    /** 通过 inner class 降低动态创建 lambda 函数的开销 */
    private inner class Layer : Runnable {
        private var canvas: Canvas? = null

        fun setCanvas(canvas: Canvas) {
            this.canvas = canvas
        }

        override fun run() {
            this@XTextPainter.paint.textSize = this@XTextPainter.mSize

            if (this@XTextPainter.mRotate != 0f) {
                this.canvas!!.rotate(
                    this@XTextPainter.mRotate,
                    this@XTextPainter.mStart!!.x,
                    this@XTextPainter.mStart!!.y
                )
            }

            val path = Path()
            val x = this@XTextPainter.mStart!!.x
            val y = this@XTextPainter.mStart!!.y
            // 文字在基线以上的高度
            val ascent = -this@XTextPainter.paint.fontMetrics.ascent * 0.8f
            // Note：不需要准确宽度，只需要确保其能够大于文本实际宽度即可
            val width = this@XTextPainter.mSize * this@XTextPainter.text.length * 2

            val offset = PointF(0f, 0f)
            when (this@XTextPainter.mAlign) {
                Align.BottomLeft -> {
                    offset.offset(0f, ascent)
                    path.moveTo(x - width, y)
                    path.lineTo(x, y)
                    this@XTextPainter.paint.textAlign = Paint.Align.RIGHT
                }
                Align.TopLeft -> {
                    path.moveTo(x - width, y)
                    path.lineTo(x, y)
                    this@XTextPainter.paint.textAlign = Paint.Align.RIGHT
                }
                Align.BottomRight -> {
                    offset.offset(0f, ascent)
                    path.moveTo(x, y)
                    path.lineTo(x + width, y)
                    this@XTextPainter.paint.textAlign = Paint.Align.LEFT
                }
                Align.TopRight -> {
                    path.moveTo(x, y)
                    path.lineTo(x + width, y)
                    this@XTextPainter.paint.textAlign = Paint.Align.LEFT
                }
                Align.Center, Align.BottomMiddle -> {
                    offset.offset(0f, if (this@XTextPainter.mAlign == Align.Center) ascent * 0.5f else ascent)
                    path.moveTo(x - width * 0.5f, y)
                    path.lineTo(x + width * 0.5f, y)
                    this@XTextPainter.paint.textAlign = Paint.Align.CENTER
                }
                Align.TopMiddle -> {
                    path.moveTo(x - width * 0.5f, y)
                    path.lineTo(x + width * 0.5f, y)
                    this@XTextPainter.paint.textAlign = Paint.Align.CENTER
                }
                else -> {}
            }

            this.canvas!!.drawTextOnPath(
                this@XTextPainter.text, path, offset.x, offset.y, this@XTextPainter.paint
            )
        }
    }
}
