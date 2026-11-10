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

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Path
import android.graphics.Point
import android.graphics.PointF
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.text.Html
import android.text.Spanned
import android.text.method.LinkMovementMethod
import android.view.View
import android.view.ViewGroup
import android.view.animation.Animation
import android.view.animation.AnimationSet
import android.widget.TextView
import org.crazydan.studio.app.ime.kuaizi.common.widget.ShadowDrawable
import org.crazydan.studio.app.ime.kuaizi.core.Keyboard
import org.hexworks.mixite.core.api.HexagonOrientation

/**
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-07-08
 */
object ViewUtils {

    @JvmStatic
    fun <T : View> visible(view: T?, shown: Boolean): T? {
        if (view != null) {
            view.visibility = if (shown) View.VISIBLE else View.GONE
        }
        return view
    }

    @JvmStatic
    fun <T : View> show(view: T?): T? {
        return visible(view, true)
    }

    @JvmStatic
    fun <T : View> hide(view: T?): T? {
        return visible(view, false)
    }

    @JvmStatic
    fun isVisible(view: View): Boolean {
        return view.visibility == View.VISIBLE
    }

    /**
     * 根据左右手模式设置视图的布局方向：
     * <br/>
     * 若指定的为左手模式，则采用从右到左的布局方向，否则，采用从左到右的布局方向
     * <p/>
     *
     * Note: 对父布局的方向调整会直接影响子布局的方向，
     * 对于不需要调整布局方向的，需要在 layout xml 中强制设置默认方向
     *
     * @param reverse
     *         若为 <code>true</code>，则采用与默认相反的布局方向
     */
    @JvmStatic
    fun updateLayoutDirection(view: View, handMode: Keyboard.HandMode, reverse: Boolean) {
        var direction = -1
        when (handMode) {
            Keyboard.HandMode.left -> {
                direction = if (reverse) View.LAYOUT_DIRECTION_LTR else View.LAYOUT_DIRECTION_RTL
            }
            Keyboard.HandMode.right -> {
                direction = if (reverse) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
            }
        }

        view.layoutDirection = direction
    }

    @JvmStatic
    fun setHeight(view: View, height: Int) {
        val layoutParams = view.layoutParams
        layoutParams.height = height
    }

    /**
     * 获取视图在屏幕上的位置
     * <p/>
     * 注：[View.getLocationInWindow] 为相对于窗口的坐标，
     * 在多层嵌套的视图中，其值会返回 (0,0)，
     * 所以，在不同层次间的视图定位中，需使用更大范围的相对坐标
     */
    @JvmStatic
    fun getLocationOnScreen(view: View): Point {
        val location = IntArray(2)
        view.getLocationOnScreen(location)

        val x = location[0]
        val y = location[1]

        return Point(x, y)
    }

    @JvmStatic
    fun getBackgroundColor(view: View): Int {
        val background = view.background

        // https://stackoverflow.com/questions/14779259/get-background-color-of-a-layout#answer-14779461
        if (background is ColorDrawable) {
            return background.color
        }
        return Color.TRANSPARENT
    }

    @JvmStatic
    fun setText(view: TextView, strResId: Int, vararg args: Any?) {
        val text = view.context.getString(strResId, *args)
        view.text = text
    }

    @JvmStatic
    fun setHtmlText(view: TextView, text: String) {
        val html = parseHtml(text)
        setHtmlText(view, html)
    }

    @JvmStatic
    fun setHtmlText(view: TextView, html: Spanned) {
        // https://developer.android.com/guide/topics/resources/string-resource#StylingWithHTML
        view.text = html

        // https://stackoverflow.com/questions/4438713/android-html-in-textview-with-link-clickable#answer-8722574
        view.movementMethod = LinkMovementMethod.getInstance()
    }

    @JvmStatic
    fun parseHtml(text: String, vararg args: Any?): Spanned {
        var newText = text.replace("(?m)(^\\s+|\\s+$)".toRegex(), "").replace("\n".toRegex(), "")

        if (args.isNotEmpty()) {
            newText = String.format(newText, *args)
        }

        // https://developer.android.com/guide/topics/resources/string-resource#StylingWithHTML
        return Html.fromHtml(newText, Html.FROM_HTML_MODE_COMPACT)
    }

    /**
     * 将指定视图转换为指定尺寸的 [Drawable] 位图
     * <p/>
     * 注：若 <code>view</code> 为 layout 资源视图，
     * 则其必须为已被主窗口布局的视图，不能为动态添加的视图
     */
    @JvmStatic
    fun toDrawable(view: View?, width: Int, height: Int): Drawable? {
        if (view == null) {
            return null
        }

        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Note：必须调用 layout 进行布局，否则，其不会绘制视图
        view.layout(view.left, view.top, view.right, view.bottom)
        view.draw(canvas)

        val drawable: Drawable = BitmapDrawable(null, bitmap)
        // Note：该边界设置会让图形按指定尺寸进行缩放
        drawable.setBounds(0, 0, width, height)

        return drawable
    }

    /**
     * 获取正六边形顶点坐标
     *
     * @return 从水平线最右侧开始逆时针旋转所经过的顶点
     */
    @JvmStatic
    fun createHexagon(orientation: HexagonOrientation, center: PointF, radius: Float): Array<PointF> {
        return drawHexagon(null, orientation, center, radius)
    }

    /** 绘制正六边形，并返回其顶点坐标 */
    @JvmStatic
    fun drawHexagon(
        path: Path?, orientation: HexagonOrientation, center: PointF, radius: Float
    ): Array<PointF> {
        val vertexCount = 6
        val vertexes = Array(vertexCount) { PointF() }

        for (i in 0 until vertexCount) {
            val times = if (orientation == HexagonOrientation.FLAT_TOP) 2 * i else 2 * i + 1
            val radians = Math.toRadians((30 * times).toDouble()).toFloat()

            val x = (center.x + radius * Math.cos(radians.toDouble())).toFloat()
            val y = (center.y + radius * Math.sin(radians.toDouble())).toFloat()

            vertexes[i] = PointF(x, y)

            if (path != null) {
                if (i == 0) {
                    path.moveTo(x, y)
                } else {
                    path.lineTo(x, y)
                }
            }
        }

        if (path != null) {
            path.close()
        }

        return vertexes
    }

    /**
     * 在 view 上启用硬件加速以支持绘制阴影等
     * <p/>
     * 在 API 28 以下版本中，若在未启用硬件加速的视图上通过 Drawable 画阴影（Paint.setShadowLayer），
     * 必须在视图上启用软件加速，否则，视图将会出现整体虚化，且阴影颜色也会使用其填充色而不是设置的颜色
     */
    @JvmStatic
    fun enableHardwareAccelerated(view: View) {
        // https://stackoverflow.com/questions/17410195/setshadowlayer-android-api-differences/17414651#17414651
        // https://developer.android.com/topic/performance/hardware-accel#determining
        // https://developer.android.com/topic/performance/hardware-accel#drawing-support
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.P
            && !view.isHardwareAccelerated
        ) {
            view.setLayerType(View.LAYER_TYPE_SOFTWARE, null)
        }
    }

    /** 判断指定的点是否在多边形内部 */
    @JvmStatic
    fun isPointInPolygon(point: PointF, polygon: Array<PointF>): Boolean {
        var intersectCount = 0
        for (i in polygon.indices) {
            val p1 = polygon[i]
            val p2 = polygon[(i + 1) % polygon.size]

            if (point.y > Math.min(p1.y, p2.y)
                && point.y <= Math.max(p1.y, p2.y)
                && point.x <= Math.max(p1.x, p2.x)
                && p1.y != p2.y
            ) {
                val xIntersection = (point.y - p1.y) * (p2.x - p1.x) / (p2.y - p1.y) + p1.x

                if (p1.x == p2.x || point.x <= xIntersection) {
                    intersectCount++
                }
            }
        }
        return intersectCount % 2 != 0
    }

    @JvmStatic
    fun getPolygonCenter(polygon: List<PointF>): PointF {
        var x = 0f
        var y = 0f
        val total = polygon.size

        for (vertex in polygon) {
            x += vertex.x
            y += vertex.y
        }
        return PointF(x / total, y / total)
    }

    @JvmStatic
    fun startAnimationOnce(view: View, duration: Long, vararg animations: Animation) {
        startAnimation(view, duration, 0, *animations)
    }

    @JvmStatic
    fun startAnimationInfinite(view: View, duration: Long, vararg animations: Animation) {
        startAnimation(view, duration, ValueAnimator.INFINITE, *animations)
    }

    @JvmStatic
    fun startAnimation(view: View, duration: Long, repeatCount: Int, vararg animations: Animation) {
        val set = AnimationSet(true)

        for (animation in animations) {
            animation.duration = duration
            animation.repeatCount = repeatCount

            set.addAnimation(animation)
        }

        view.startAnimation(set)
    }

    @JvmStatic
    fun stopAnimation(view: View) {
        view.clearAnimation()
    }

    @JvmStatic
    fun addShadow(view: View, shadowStyleAttrId: Int) {
        val context: Context = view.context

        ViewUtils.enableHardwareAccelerated(view)

        val shadow = ThemeUtils.getStringByAttrId(context, shadowStyleAttrId)
        val bg = ShadowDrawable(view.background, shadow)
        view.background = bg
    }
}