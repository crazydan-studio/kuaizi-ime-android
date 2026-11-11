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
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.graphics.drawable.Drawable
import org.crazydan.studio.app.ime.kuaizi.common.utils.ViewUtils
import java.util.ArrayList

class XZone {
    @JvmField
    val blocks: MutableList<Block> = ArrayList()

    private val layer = Layer()
    private val pathPainters: MutableList<XPathPainter> = ArrayList()
    private val iconPainters: MutableList<XDrawablePainter> = ArrayList()
    private val textPainters: MutableList<XTextPainter> = ArrayList()
    private var hidden: Boolean = false
    private var alpha: Float? = null
    private var scale: Float? = null

    fun draw(canvas: Canvas, origin: PointF) {
        if (this.hidden) {
            return
        }

        this.layer.setCanvas(canvas)
        this.layer.setOrigin(origin)

        XPainter.inCanvasLayer(canvas, this.layer)
    }

    fun hide() {
        this.hidden = true
    }

    fun show() {
        this.hidden = false
    }

    fun reset() {
        bounce()
    }

    /** 按压 */
    fun press() {
        this.alpha = 0.4f
        this.scale = 0.9f
    }

    /** 弹起 */
    fun bounce() {
        this.alpha = 1f
        this.scale = 1f
    }

    fun newPathPainter(): XPathPainter {
        val painter = XPathPainter()
        this.pathPainters.add(painter)

        return painter
    }

    fun clearIconPainters() {
        this.iconPainters.clear()
    }

    fun newIconPainter(drawable: Drawable): XDrawablePainter {
        val painter = XDrawablePainter(drawable)
        this.iconPainters.add(painter)

        return painter
    }

    fun clearTextPainters() {
        this.textPainters.clear()
    }

    fun newTextPainter(text: String): XTextPainter {
        val painter = XTextPainter(text)
        this.textPainters.add(painter)

        return painter
    }

    private fun <T : XPainter> doPaint(canvas: Canvas, painters: List<T>) {
        for (painter in painters) {
            if (this.alpha != null) {
                painter.setAlpha(this.alpha!!)
            }
            painter.draw(canvas)
        }
    }

    private fun drawLinkBoundaries(canvas: Canvas) {
        val path = Path()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.style = Paint.Style.STROKE
        paint.color = Color.RED

        for (block in this.blocks) {
            val links = (block as BaseBlock).links

            drawLinkBoundary(links.center, canvas, path, paint)

            for (link in links.left) {
                drawLinkBoundary(link, canvas, path, paint)
            }
            for (link in links.right) {
                drawLinkBoundary(link, canvas, path, paint)
            }
        }
    }

    private fun drawLinkBoundary(link: Link, canvas: Canvas, path: Path, paint: Paint) {
        if (link.isEmpty()) {
            return
        }

        path.reset()
        for (i in link.vertexes.indices) {
            val point = link.vertexes[i]

            if (i == 0) {
                path.moveTo(point.x, point.y)
            } else {
                path.lineTo(point.x, point.y)
            }
        }
        path.close()

        canvas.drawPath(path, paint)
    }

    /** 块 */
    interface Block {
        /** 判断指定的点是否被包含在边界内 */
        fun contains(point: PointF): Boolean
    }

    /** 链 */
    class Link {
        @JvmField
        val center: PointF = PointF()
        @JvmField
        val vertexes: MutableList<PointF> = ArrayList()

        fun isEmpty(): Boolean {
            return this.vertexes.isEmpty()
        }

        fun addVertexes(vararg vertexes: PointF) {
            this.vertexes.addAll(vertexes.toList())

            val p = ViewUtils.getPolygonCenter(this.vertexes)
            this.center.set(p.x, p.y)
        }
    }

    class Links {
        @JvmField
        val center: Link = Link()
        @JvmField
        val left: MutableList<Link> = ArrayList()
        @JvmField
        val right: MutableList<Link> = ArrayList()
    }

    abstract class BaseBlock : Block {
        @JvmField
        val links: Links = Links()
    }

    /** 圆形块 */
    class CircleBlock(
        @JvmField val center: PointF,
        @JvmField val radius: Float,
    ) : BaseBlock() {
        private val radius_pow_2: Float = radius * radius

        override fun contains(point: PointF): Boolean {
            val distance_pow_2 = (this.center.x - point.x) * (this.center.x - point.x) +
                (this.center.y - point.y) * (this.center.y - point.y)

            return distance_pow_2 < this.radius_pow_2
        }
    }

    /** 多边形块 */
    class PolygonBlock(vararg vertexes: PointF) : BaseBlock() {
        @JvmField
        val vertexes: Array<PointF> = Array(vertexes.size) { vertexes[it] }

        override fun contains(point: PointF): Boolean {
            return ViewUtils.isPointInPolygon(point, this.vertexes)
        }
    }

    /** 通过 inner class 降低动态创建 lambda 函数的开销 */
    private inner class Layer : Runnable {
        private var canvas: Canvas? = null
        private var origin: PointF? = null

        fun setCanvas(canvas: Canvas) {
            this.canvas = canvas
        }

        fun setOrigin(origin: PointF) {
            this.origin = origin
        }

        override fun run() {
            if (this@XZone.scale != null) {
                this.canvas!!.scale(
                    this@XZone.scale!!, this@XZone.scale!!, this.origin!!.x, this.origin!!.y
                )
            }

            this@XZone.doPaint(this.canvas!!, this@XZone.pathPainters)
            this@XZone.doPaint(this.canvas!!, this@XZone.iconPainters)
            this@XZone.doPaint(this.canvas!!, this@XZone.textPainters)
        }
    }
}
