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

import android.graphics.RectF
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import org.crazydan.studio.app.ime.kuaizi.R
import org.crazydan.studio.app.ime.kuaizi.common.Constants
import org.crazydan.studio.app.ime.kuaizi.common.utils.ScreenUtils
import org.crazydan.studio.app.ime.kuaizi.common.widget.recycler.RecyclerViewLayoutManager
import org.crazydan.studio.app.ime.kuaizi.core.key.XPadKey
import org.crazydan.studio.app.ime.kuaizi.ui.view.xpad.XPadView
import org.hexworks.mixite.core.api.Hexagon
import org.hexworks.mixite.core.api.HexagonOrientation
import org.hexworks.mixite.core.api.HexagonalGridBuilder
import org.hexworks.mixite.core.api.HexagonalGridLayout
import org.hexworks.mixite.core.api.Point as MixitePoint
import org.hexworks.mixite.core.api.contract.SatelliteData
import java.util.ArrayList
import java.util.Comparator
import java.util.function.Function
import java.util.function.Predicate

class KeyboardViewLayoutManager : RecyclerViewLayoutManager() {
    /** 按键正六边形方向 */
    private var gridItemOrientation: HexagonOrientation? = null

    /** 按键正六边形半径：可见范围内的半径 */
    private var gridItemRadius: Float = 0f
    /** 按键正六边形最小半径 */
    private var gridItemMinRadius: Float = 0f
    /** 按键正六边形内部边界半径：与可见边相交的圆 */
    private var gridItemInnerRadius: Float = 0f
    /** 按键正六边形外部边界半径：含按键间隔，并与顶点相交的圆 */
    private var gridItemOuterRadius: Float = 0f
    /** 按键间隔 */
    private var gridItemSpacing: Float = 0f
    /** 按键列数 */
    private var gridColumns: Int = 0
    /** 按键行数 */
    private var gridRows: Int = 0
    /** 网格右部最大空白：配置数据，用于确保按键最靠近右手 */
    private var gridMaxRightPadding: Float = 0f
    /** 网格底部空白：实际剩余空间 */
    private var gridBottomPadding: Float = 0f
    /** 网格底部保留空间：在该保留空间内不绘制按键 */
    private var gridBottomReservedHeight: Float = 0f

    private var reversed: Boolean = false
    private var xPadEnabled: Boolean = false
    private var xPadKeyRectHexagon: RectHexagon? = null
    private var rectHexagons: MutableList<RectHexagon>? = null

    fun setGridItemOrientation(gridItemOrientation: HexagonOrientation?) {
        this.gridItemOrientation = gridItemOrientation
    }

    fun setReversed(reversed: Boolean) {
        this.reversed = reversed
    }

    fun enableXPad(enabled: Boolean) {
        this.xPadEnabled = enabled
    }

    fun setGridBottomReservedHeight(gridBottomReservedHeight: Float) {
        this.gridBottomReservedHeight = gridBottomReservedHeight
    }

    fun configGrid(
        columns: Int, rows: Int, gridItemMinRadius: Float, gridItemSpacing: Float, gridMaxRightPadding: Float
    ) {
        this.gridColumns = columns
        this.gridRows = rows
        this.gridItemMinRadius = gridItemMinRadius
        this.gridItemSpacing = gridItemSpacing
        this.gridMaxRightPadding = gridMaxRightPadding
    }

    override fun onLayoutChildren(recycler: RecyclerView.Recycler, state: RecyclerView.State) {
        detachAndScrapAttachedViews(recycler)

        val itemCount = state.itemCount
        if (itemCount <= 0 || this.gridColumns <= 0 || this.gridRows <= 0) {
            return
        }

        this.rectHexagons = createGrid(this.gridItemOrientation!!)
        this.xPadKeyRectHexagon = null

        layoutRectHexagons(recycler, this.rectHexagons!!, itemCount)
    }

    private fun createGrid(orientation: HexagonOrientation): MutableList<RectHexagon> {
        val w = if (orientation == HexagonOrientation.POINTY_TOP) width else getGridHeight()
        val h = if (orientation == HexagonOrientation.POINTY_TOP) getGridHeight() else width
        val n = if (orientation == HexagonOrientation.POINTY_TOP) this.gridColumns else this.gridRows
        val m = if (orientation == HexagonOrientation.POINTY_TOP) this.gridRows else this.gridColumns
        val r1 = w / ((2 * n + 1) * Constants.cos_30)
        val r2 = h / (2 * ((m - 1) * Constants.cos_30 * Constants.cos_30 + 1))

        // 计算左上角的空白偏移量
        var gridPaddingTop = 0f
        var gridPaddingLeft = 0f
        this.gridBottomPadding = 0f

        var radius: Float
        val compare = java.lang.Double.compare(r1.toDouble(), r2.toDouble())
        if (compare < 0) {
            radius = r1

            val h_used = 2 * radius + (m - 1) * Constants.cos_30 * (2 * radius * Constants.cos_30)
            val h_left = h - h_used
            val paddingY = h_left / 2
            if (orientation == HexagonOrientation.POINTY_TOP) {
                gridPaddingTop = paddingY
                this.gridBottomPadding = paddingY
            } else {
                gridPaddingLeft = Math.max(0f, h_left - this.gridMaxRightPadding)
            }
        } else if (compare > 0) {
            radius = r2

            val w_used = (2 * n + 1) * radius * Constants.cos_30
            val w_left = w - w_used
            val paddingX = w_left / 2
            if (orientation == HexagonOrientation.POINTY_TOP) {
                gridPaddingLeft = Math.max(0f, w_left - this.gridMaxRightPadding)
            } else {
                gridPaddingTop = paddingX
                this.gridBottomPadding = paddingX
            }
        } else {
            radius = r1
        }

        this.gridItemOuterRadius = radius
        this.gridItemRadius = this.gridItemOuterRadius - this.gridItemSpacing / (2 * Constants.cos_30)
        this.gridItemInnerRadius = this.gridItemRadius * Constants.cos_30

        val hexagonRectWidth = (if (orientation == HexagonOrientation.POINTY_TOP) {
            this.gridItemInnerRadius
        } else {
            this.gridItemRadius
        }) * 2 + this.gridItemSpacing
        val rectTop = gridPaddingTop
        val rectLeft = if (this.xPadEnabled) {
            0f
        } else {
            Math.min(gridPaddingLeft, this.gridMaxRightPadding)
        }
        val rectHeight = getGridHeight() - this.gridBottomPadding
        val leftRectRight = rectLeft + hexagonRectWidth
        val rightRectRight = width - rectLeft
        val rightRectLeft = rightRectRight - (if (orientation == HexagonOrientation.POINTY_TOP) {
            hexagonRectWidth * 1.5f
        } else {
            hexagonRectWidth
        })
        val middleGridColumns = this.gridColumns - 2
        val middleRectLeft = if (this.xPadEnabled) {
            leftRectRight
        } else {
            // 靠右对齐
            rightRectLeft - (if (orientation == HexagonOrientation.POINTY_TOP) {
                hexagonRectWidth
            } else {
                (this.gridItemRadius * Constants.cos_30 * 2 + this.gridItemSpacing) * Constants.cos_30
            }) * middleGridColumns
        }

        // ======================================================================
        // 将键盘拆分为左、中、右三个部分，左部分的往最左侧靠齐，中和右部分往最右侧靠齐
        val rectHexagonList = ArrayList<RectHexagon>(this.gridColumns * this.gridRows)

        val leftRect = RectF(rectLeft, rectTop, leftRectRight, rectHeight)
        val leftRectHexagonIndexer = Function<Int, Int> { idx -> idx * this.gridColumns }
        val leftRectHexagonList = RectHexagon.create(
            leftRect,
            1,
            this.gridRows,
            orientation,
            this.gridItemOuterRadius,
            this.gridItemRadius,
            leftRectHexagonIndexer
        )
        rectHexagonList.addAll(leftRectHexagonList)

        val rightRect = RectF(rightRectLeft, rectTop, rightRectRight, rectHeight)
        val rightRectHexagonIndexer = Function<Int, Int> { idx -> (idx + 1) * this.gridColumns - 1 }
        val rightRectHexagonList = RectHexagon.create(
            rightRect,
            1,
            this.gridRows,
            orientation,
            this.gridItemOuterRadius,
            this.gridItemRadius,
            rightRectHexagonIndexer
        )
        rectHexagonList.addAll(rightRectHexagonList)

        val middleRect = RectF(middleRectLeft, rectTop, rightRect.left, rectHeight)
        val middleRectHexagonIndexer = Function<Int, Int> { idx -> idx + (2 * (idx / middleGridColumns) + 1) }
        val middleRectHexagonList = RectHexagon.create(
            middleRect,
            middleGridColumns,
            this.gridRows,
            orientation,
            this.gridItemOuterRadius,
            this.gridItemRadius,
            middleRectHexagonIndexer
        )
        rectHexagonList.addAll(middleRectHexagonList)

        // 必须确保从 0 到 n 的递增顺序排列，以避免视图与绑定的数据映射错误
        rectHexagonList.sortWith(Comparator.comparingInt { a -> a.index })

        return rectHexagonList
    }

    fun getGridBottomPadding(): Float {
        return this.gridBottomPadding
    }

    fun getGridBottomReservedHeight(): Float {
        return this.gridBottomReservedHeight
    }

    private fun getGridHeight(): Int {
        return (height - this.gridBottomReservedHeight).toInt()
    }

    /** 找出指定坐标下的子视图 */
    fun findChildViewUnderLoose(x: Float, y: Float): View? {
        return filterChildViewByHexagonCenterDistance(x, y) { distance -> distance < this.gridItemRadius }
    }

    /** 找出指定坐标下的子视图 */
    fun findChildViewUnder(x: Float, y: Float): View? {
        return filterChildViewByHexagonCenterDistance(x, y) { distance -> distance < this.gridItemInnerRadius }
    }

    /** 找出靠近指定坐标的子视图 */
    fun findChildViewNear(x: Float, y: Float, deltaInDp: Float): View? {
        val delta = ScreenUtils.dpToPx(deltaInDp)
        val outer = (this.gridItemOuterRadius + delta).toDouble()

        return filterChildViewByHexagonCenterDistance(x, y) { distance ->
            distance > this.gridItemInnerRadius && distance < outer
        }
    }

    private fun filterChildViewByHexagonCenterDistance(x: Float, y: Float, predicate: Predicate<Double>): View? {
        // X 面板的区域为矩形，只需要坐标点在矩形内即可，不需要判断距离
        val xPadKeyRectHexagon = this.xPadKeyRectHexagon
        if (this.xPadEnabled && xPadKeyRectHexagon != null && xPadKeyRectHexagon.rect.contains(x, y)) {
            return getChildAt(xPadKeyRectHexagon.index)
        }

        val point = MixitePoint.fromPosition(x.toDouble(), y.toDouble())
        for (rectHexagon in this.rectHexagons!!) {
            val center = coord(rectHexagon.hexagon.center, rectHexagon.rect)
            val distance = center.distanceFrom(point)

            if (predicate.test(distance)) {
                return getChildAt(rectHexagon.index)
            }
        }

        return null
    }

    private fun coord(point: MixitePoint, rect: RectF): MixitePoint {
        val x = point.coordinateX + rect.left
        val y = point.coordinateY + rect.top

        if (this.reversed) {
            return MixitePoint.fromPosition(width - x, y)
        }
        return MixitePoint.fromPosition(x, y)
    }

    private fun layoutRectHexagons(
        recycler: RecyclerView.Recycler, rectHexagons: List<RectHexagon>, itemCount: Int
    ) {
        var xPadKeyView: View? = null
        val xPadKey = XPadKey.build(XPadKey.Builder.noop)
        val xPadKeyViewType = KeyboardViewAdapter.getKeyViewType(xPadKey)

        for (rectHexagon in rectHexagons) {
            val index = rectHexagon.index
            // Note：实际绑定的按键数可能小于满屏布局的按键数
            if (index >= itemCount) {
                break
            }

            val view = recycler.getViewForPosition(index)
            addView(view, index)

            if (getItemViewType(view) == xPadKeyViewType) {
                xPadKeyView = view
                this.xPadKeyRectHexagon = rectHexagon
                continue
            }

            layoutRectHexagonView(view, rectHexagon)
        }

        if (xPadKeyView != null) {
            val rect = this.xPadKeyRectHexagon!!.rect
            val left = rect.left.toInt()
            val right = rect.right.toInt()
            val radius = this.xPadKeyRectHexagon!!.radius
            val minRadius = this.gridItemMinRadius

            if (radius < minRadius) {
                val scale = radius / minRadius
                xPadKeyView.scaleX = scale
                xPadKeyView.scaleY = scale
            }

            val xPad = XPadKeyViewHolder(xPadKeyView).getXPad()
            xPad.setReversed(this.reversed)
            xPad.setCenterHexagonRadius(radius)

            layoutItemView(
                xPadKeyView,
                Math.min(left, right),
                rect.top.toInt(),
                Math.max(left, right),
                rect.bottom.toInt()
            )
        }
    }

    private fun layoutItemView(view: View, left: Int, top: Int, right: Int, bottom: Int) {
        val layoutParams = view.layoutParams
        layoutParams.width = Math.abs(left - right)
        layoutParams.height = Math.abs(top - bottom)

        measureChildWithMargins(view, 0, 0)
        layoutDecoratedWithMargins(view, left, top, right, bottom)
    }

    private fun layoutRectHexagonView(view: View, rectHexagon: RectHexagon) {
        // 按按键半径调整按键视图的宽高
        val rect = rectHexagon.rect
        val radius = rectHexagon.radius
        val center = coord(rectHexagon.hexagon.center, rect)
        val x = center.coordinateX.toFloat()
        val y = center.coordinateY.toFloat()

        val left = Math.round(x - radius)
        val top = Math.round(y - radius)
        val right = Math.round(x + radius)
        val bottom = Math.round(y + radius)

        val minRadius = this.gridItemMinRadius
        if (radius < minRadius) {
            val scale = radius / minRadius

            val group = view as ViewGroup
            for (j in 0 until group.childCount) {
                val child = group.getChildAt(j)
                if (child.id == R.id.bg) {
                    continue
                }

                child.scaleX = scale
                child.scaleY = scale
            }
        }

        layoutItemView(view, left, top, right, bottom)
    }

    private class RectHexagon(
        @JvmField val index: Int,
        @JvmField val rect: RectF,
        @JvmField val radius: Float,
        @JvmField val hexagon: Hexagon<SatelliteData>,
    ) {
        companion object {
            @JvmStatic
            fun create(
                rect: RectF, columns: Int, rows: Int,
                orientation: HexagonOrientation, outerRadius: Float, innerRadius: Float,
                indexer: Function<Int, Int>,
            ): List<RectHexagon> {
                val builder = HexagonalGridBuilder<SatelliteData>()
                builder.setGridWidth(columns)
                    .setGridHeight(rows)
                    .setGridLayout(HexagonalGridLayout.RECTANGULAR)
                    .setOrientation(orientation)
                    // 包含间隔的半径
                    .setRadius(outerRadius.toDouble())

                var i = 0
                val list = ArrayList<RectHexagon>()
                val it = builder.build().hexagons
                for (hexagon in it) {
                    val index = indexer.apply(i++)

                    list.add(RectHexagon(index, rect, innerRadius, hexagon))
                }

                return list
            }
        }
    }
}
