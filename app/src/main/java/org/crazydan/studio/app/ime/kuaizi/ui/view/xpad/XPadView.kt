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

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PointF
import android.graphics.drawable.Drawable
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import androidx.appcompat.content.res.AppCompatResources
import org.crazydan.studio.app.ime.kuaizi.R
import org.crazydan.studio.app.ime.kuaizi.common.Constants.cos_30
import org.crazydan.studio.app.ime.kuaizi.common.Constants.cos_30_divided_by_1
import org.crazydan.studio.app.ime.kuaizi.common.Constants.sin_30
import org.crazydan.studio.app.ime.kuaizi.common.Motion
import org.crazydan.studio.app.ime.kuaizi.common.utils.CollectionUtils
import org.crazydan.studio.app.ime.kuaizi.common.utils.ScreenUtils
import org.crazydan.studio.app.ime.kuaizi.common.utils.ThemeUtils
import org.crazydan.studio.app.ime.kuaizi.common.utils.ViewUtils
import org.crazydan.studio.app.ime.kuaizi.common.widget.ViewGestureDetector
import org.crazydan.studio.app.ime.kuaizi.common.widget.ViewGestureTrailer
import org.crazydan.studio.app.ime.kuaizi.core.Key
import org.crazydan.studio.app.ime.kuaizi.core.key.CharKey
import org.crazydan.studio.app.ime.kuaizi.core.key.CtrlKey
import org.crazydan.studio.app.ime.kuaizi.ui.view.KeyboardView
import org.hexworks.mixite.core.api.HexagonOrientation
import java.util.Objects

class XPadView(context: Context, attrs: AttributeSet?) : View(context, attrs) {
    private val orientation: HexagonOrientation = HexagonOrientation.FLAT_TOP
    private val trailer: ViewGestureTrailer
    private val zones: Array<XZone>
    private val inputting_zones: Array<XZone>
    private val zone_1_animator_update_listener: ValueAnimator.AnimatorUpdateListener = Zone1AnimatorUpdateListener()
    private val pad_padding: Float
    private val ctrl_icon_size: Float
    private val zone_0_CornerRadius: Float
    private val zone_1_CornerRadius: Float
    private val zone_1_HexagonRadius: Float
    private val zone_1_HexagonRadius_input_waiting: Float
    private val zone_1_HexagonRadius_input_doing: Float
    private var zone_1_animator: ValueAnimator? = null
    private var zone_0_key: BlockKey? = null
    private var zone_1_keys: Array<BlockKey?>? = null
    private var zone_2_keys: Array<Array<Array<BlockKey?>>>? = null
    private var state: XPadState = XPadState(XPadState.Type.Init)
    private var active_block: BlockIndex? = null
    private var active_label_zone: XZone? = null
    private var active_ctrl_block_key: BlockKey? = null
    private var reversed: Boolean = false
    private var simulating: Boolean = false
    /** 中心正六边形半径 */
    private var zone_0_HexagonRadius: Float
    /** 中心坐标 */
    private lateinit var center_coordinate: PointF

    init {
        ViewUtils.enableHardwareAccelerated(this)

        this.pad_padding = dimen(R.dimen.x_keyboard_pad_padding)
        this.ctrl_icon_size = dimen(R.dimen.x_keyboard_ctrl_icon_size)
        this.zone_0_HexagonRadius = dimen(R.dimen.key_view_bg_min_radius)
        this.zone_0_CornerRadius = dimen(R.dimen.key_view_corner_radius)
        this.zone_1_CornerRadius = dimen(R.dimen.x_keyboard_ctrl_pad_corner_radius)

        this.zone_1_HexagonRadius = this.zone_0_HexagonRadius / 0.35f
        this.zone_1_HexagonRadius_input_waiting = this.zone_0_HexagonRadius / 0.45f
        this.zone_1_HexagonRadius_input_doing = this.zone_0_HexagonRadius / 0.60f

        this.trailer = ViewGestureTrailer()
        this.trailer.setColor(attrColor(R.attr.gesture_trail_color))

        this.zones = arrayOfNulls<XZone>(3) as Array<XZone>
        this.inputting_zones = arrayOfNulls<XZone>(3) as Array<XZone>
    }

    fun setReversed(reversed: Boolean) {
        if (this.reversed != reversed) {
            // 触发重绘
            invalidate()
        }
        this.reversed = reversed
    }

    fun setCenterHexagonRadius(level_0_zone_HexagonRadius: Float) {
        this.zone_0_HexagonRadius = level_0_zone_HexagonRadius
    }

    private fun reset() {
        stop_zone_1_animator()

        this.state = XPadState(XPadState.Type.Init)
        this.active_block = null

        val zones = determineZones()
        zones[0].bounce()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val specWidth = MeasureSpec.getSize(widthMeasureSpec)
        val specHeight = MeasureSpec.getSize(heightMeasureSpec)

        setMeasuredDimension(specWidth, specHeight)

        // Note：在该接口内调用 getWidth/getHeight 将返回 0，
        // 但 specWidth/specHeight 是视图的真实宽高
        prepareZones(this.orientation, specWidth, specHeight)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean {
        // Note：由上层视图处理事件，并将属于本视图的事件通过 #onGesture 转发到本视图内处理
        return true
    }

    override fun onDraw(canvas: Canvas) {
        // 整体的镜像翻转：不适用，应该调换左右位置即可，文字和图片等不能翻转
        //canvas.scale(-1, 1, getWidth() * 0.5f, getHeight() * 0.5f);
        // 将画布整体向左偏移，按键放置位置左右翻转，从而实现键盘的翻转
        if (this.reversed) {
            val dx = getWidth() - this.center_coordinate.x * 2
            canvas.translate(dx, 0f)
        }

        // 准备分区的待显示内容
        prepareContentOnZone(this.orientation)
        // 绘制分区
        drawZones(canvas)

        // 绘制滑屏轨迹
        this.trailer.draw(canvas)
    }

    fun onGesture(
        listener: KeyboardView.GestureListener?,
        type: ViewGestureDetector.GestureType,
        data: ViewGestureDetector.GestureData,
        offset: PointF,
        disableTrailer: Boolean
    ) {
        // 忽略长按的 tick 事件，目前没有对该事件的处理需求
        if (type == ViewGestureDetector.GestureType.LongPressTick) {
            return
        }

        var simulationTerminated = false
        if (this.simulating) {
            if (listener != null) {
                if (type == ViewGestureDetector.GestureType.PressEnd) {
                    // 连续输入的模拟过程中，手指已离开屏幕，
                    // 则终止模拟，并继续后续逻辑以复原键盘
                    this.simulating = false
                    simulationTerminated = true
                } else {
                    // 正在模拟演示中，则不响应外部事件
                    return
                }
            }
        } else if (listener == null) {
            // 演示模拟已提前终止
            return
        }

        invalidate()

        val x = data.at.x + offset.x
        val y = data.at.y + offset.y

        this.trailer.setDisabled(disableTrailer)
        this.trailer.onGesture(type, ViewGestureDetector.GestureData.newFrom(data, x, y))

        val old_active_block = this.active_block
        val new_active_block = findBlockAt(x, y)
        this.active_block = new_active_block

        if (new_active_block == null || type == ViewGestureDetector.GestureType.PressEnd) {
            when (this.state.type) {
                XPadState.Type.Init, XPadState.Type.Editor_Edit_Doing -> {
                    // ignore
                }
                else -> {
                    if (this.zone_1_animator != null) {
                        val finalSimulationTerminated = simulationTerminated

                        // 输入状态结束，动画还原到初始状态
                        start_zone_1_animator(0f, this.zone_1_HexagonRadius, object : AnimatorListenerAdapter() {
                            override fun onAnimationEnd(animation: Animator) {
                                onGesture_End(listener, data, finalSimulationTerminated)
                                invalidate()
                            }
                        })
                        return
                    }
                }
            }

            onGesture_End(listener, data, simulationTerminated)
            return
        }

        if (old_active_block != null) {
            when (this.state.type) {
                XPadState.Type.Editor_Edit_Doing -> { // 在编辑状态时，不改变键盘
                    // ignore
                }
                else -> {
                    // 开始输入：减少手指画圈的半径和滑行距离
                    if (old_active_block.zone == 1 && new_active_block.zone == 2) {
                        start_zone_1_animator(this.zone_1_HexagonRadius_input_waiting,
                                              this.zone_1_HexagonRadius_input_doing)
                    }
                }
            }
        }

        when (new_active_block.zone) {
            0 -> onGesture_Over_Zone_0(listener, type, data)
            1 -> onGesture_Over_Zone_1(listener, type, data)
            2 -> onGesture_Over_Zone_2(listener, type, data)
        }

        // 触发滑行过程中的切换消息
        if (this.state.type != XPadState.Type.Editor_Edit_Doing &&
            old_active_block != null &&
            type == ViewGestureDetector.GestureType.Moving
        ) {
            val isInputting = this.state.type == XPadState.Type.InputChars_Input_Doing
            val isBlockChanged = old_active_block.zone == 1 && new_active_block.zone == 2
            val isCharChanged = old_active_block.zone == 2 &&
                new_active_block.zone == 2 &&
                old_active_block.block != new_active_block.block

            // 告知处于输入字符待确认状态
            if (isInputting &&
                (isBlockChanged ||
                    // 回到输入字符待确认区域
                    (((this.state.data as XPadState.BlockData).getBlockDiff() == 0) && isCharChanged)
                )
            ) {
                var blockKey = getBlockKey(new_active_block, 1)
                if (BlockKey.isNull(blockKey)) {
                    blockKey = getBlockKey(new_active_block, -1)
                }

                // 在左右任意轴线上有字符，均可触发提示音效
                if (!BlockKey.isNull(blockKey)) {
                    trigger_Moving_Gesture(listener, CtrlKey.build(CtrlKey.Type.XPad_Active_Block), data)
                }
            }
            // 告知待输入字符发生了切换
            else if (isCharChanged) {
                val blockKey = getActiveBlockKey_In_Zone_2()
                if (!BlockKey.isNull(blockKey)) {
                    trigger_Moving_Gesture(listener, CtrlKey.build(CtrlKey.Type.XPad_Char_Key), data)
                }
            }
        }
    }

    fun updateZoneKeys(
        zone_0_key: Key?,
        zone_1_keys: Array<Key?>?,
        zone_2_keys: Array<Array<Array<Key?>>>?
    ) {
        invalidate()

        this.zone_0_key = BlockKey(0, 0, 0, 0, zone_0_key)

        this.zone_1_keys = arrayOfNulls(zone_1_keys!!.size)
        for (i in zone_1_keys.indices) {
            val key = zone_1_keys[i]
            this.zone_1_keys!![i] = BlockKey(1, i, 0, 0, key)

            if (key != null && key.disabled) {
                this.active_ctrl_block_key = this.zone_1_keys!![i]
            }
        }

        val sourceZone2Keys = zone_2_keys!!
        this.zone_2_keys = Array(sourceZone2Keys.size) { i ->
            Array(sourceZone2Keys[i].size) { j ->
                val array = sourceZone2Keys[i][j]
                val blocks = arrayOfNulls<BlockKey>(array.size)
                for (k in array.indices) {
                    blocks[k] = BlockKey(2, i, j, k, array[k])
                }
                blocks
            }
        }
    }

    private fun drawZones(canvas: Canvas) {
        val zones = determineZones()

        // 从外到内绘制，以层叠方式覆盖相交部分
        for (i in zones.size - 1 downTo 0) {
            val zone = zones[i]
            zone.draw(canvas, this.center_coordinate)
        }

        this.active_label_zone!!.draw(canvas, this.center_coordinate)
    }

    private fun prepareContentOnZone(orientation: HexagonOrientation) {
        val zones = determineZones()
        val isInputting = this.state.type != XPadState.Type.Init &&
            this.state.type != XPadState.Type.Editor_Edit_Doing

        for (zone in zones) {
            zone.clearTextPainters()
            zone.clearIconPainters()
        }
        this.active_label_zone!!.clearTextPainters()
        this.active_label_zone!!.clearIconPainters()

        // ==============================================
        val zone_0 = zones[0]

        if (!isInputting) {
            val icon = drawable(this.zone_0_key!!.key!!.icon!!)
            val icon_painter = zone_0.newIconPainter(icon)
            icon_painter.setStart(this.center_coordinate)
            icon_painter.setAlign(XPainter.Align.Center)
            icon_painter.setSize(this.zone_0_HexagonRadius)
        }

        // ==============================================
        val zone_1 = zones[1]

        if (!isInputting) {
            for (i in 0 until zone_1.blocks.size) {
                val blockKey = getAt(this.zone_1_keys!!, i)
                if (BlockKey.isNull(blockKey)) {
                    continue
                }

                val block = zone_1.blocks[i] as XZone.PolygonBlock
                val center = block.links.center.center
                val rotate = if (orientation == HexagonOrientation.POINTY_TOP) 30 * (2 * i - 1) else 60 * (i - 1)

                val icon = drawable(blockKey!!.key!!.icon!!)
                val icon_painter = zone_1.newIconPainter(icon)
                icon_painter.setStart(center)
                icon_painter.setAlign(XPainter.Align.Center)
                icon_painter.setRotate(rotate.toFloat())
                icon_painter.setSize(this.ctrl_icon_size)
                icon_painter.setAlpha(if (blockKey.key!!.disabled) 0.4f else 1f)
            }
        } else if (!BlockKey.isNull(this.active_ctrl_block_key)) {
            val blockKey = this.active_ctrl_block_key
            val icon = drawable(blockKey!!.key!!.icon!!)
            val icon_painter = zone_1.newIconPainter(icon)
            icon_painter.setStart(this.center_coordinate)
            icon_painter.setAlign(XPainter.Align.Center)
            icon_painter.setSize(this.ctrl_icon_size * 1.8f)
        }

        // ==============================================
        val zone_2_active_key = getActiveBlockKey_In_Zone_2()
        val zone_2_active_key_label = zone_2_active_key?.key?.label
        if (zone_2_active_key_label == null) {
            this.active_label_zone!!.hide()
        } else {
            this.active_label_zone!!.show()

            val block = this.active_label_zone!!.blocks[0] as XZone.PolygonBlock

            val start = middle(block.vertexes[0], block.vertexes[1])

            val textSize = dimen(R.dimen.popup_tooltip_text_size)
            val textSizeScale = if (zone_2_active_key!!.key is CtrlKey) 0.8f else 1f
            val textColor = attrColor(R.attr.xpad_key_chars_special_fg_color)
            start.offset(0f, textSize)

            val painter = this.active_label_zone!!.newTextPainter(zone_2_active_key_label)
            painter.setStart(start)
            painter.setAlign(XPainter.Align.TopMiddle)
            painter.setSize(textSize * textSizeScale)
            painter.setFillColor(textColor)
            painter.enableBoldText()
        }

        // ==============================================
        val zone_2 = zones[2]

        val textSize = dimen(R.dimen.x_keyboard_chars_text_size)
        val textPadding = dimen(R.dimen.x_keyboard_chars_text_padding)

        for (i in 0 until zone_2.blocks.size) {
            val isActiveBlock = isActiveBlock_In_Zone_2(i)
            val defaultTextColor = if (isActiveBlock && zone_2_active_key == null)
                attrColor(R.attr.xpad_key_chars_special_fg_color)
            else
                attrColor(R.attr.xpad_key_chars_fg_color)
            val block = zone_2.blocks[i] as XZone.PolygonBlock

            val blockKeys = getBlockKeys_In_Zone_2(i, isActiveBlock)
            for (j in 0 until block.links.left.size) {
                val blockKey = getAt(blockKeys, 0)[j]
                if (BlockKey.isNull(blockKey)) {
                    continue
                }

                val link = block.links.left[j]
                val start = PointF(link.vertexes[0].x, link.vertexes[0].y)

                var rotate = 0f
                var align: XPainter.Align
                if (orientation == HexagonOrientation.POINTY_TOP) {
                    if (i == 1) {
                        start.offset(-textPadding, 0f)
                        align = XPainter.Align.BottomLeft
                    } else if (i == 4) {
                        start.offset(textPadding, 0f)
                        align = XPainter.Align.TopRight
                    } else if (i < 3) {
                        val dir = if (i == 0) -1 else 1
                        rotate = dir * 60f
                        start.offset(-textPadding * sin_30, -dir * textPadding * cos_30)

                        align = XPainter.Align.BottomLeft
                    } else {
                        val dir = if (i == 3) -1 else 1
                        rotate = dir * 60f
                        start.offset(textPadding * sin_30, dir * textPadding * cos_30)

                        align = XPainter.Align.TopRight
                    }
                } else {
                    if (i == 0) {
                        start.offset(0f, textPadding)
                        align = XPainter.Align.BottomRight
                    } else if (i == 3) {
                        start.offset(0f, -textPadding)
                        align = XPainter.Align.TopLeft
                    } else if (i < 3) {
                        val dir = if (i == 1) -1 else 1
                        rotate = dir * 30f
                        start.offset(-textPadding * cos_30, -dir * textPadding * sin_30)

                        align = XPainter.Align.BottomLeft
                    } else {
                        val dir = if (i == 4) -1 else 1
                        rotate = dir * 30f
                        start.offset(textPadding * cos_30, dir * textPadding * sin_30)

                        align = XPainter.Align.TopRight
                    }
                }

                var size: Float
                val painter: XAlignPainter
                if (blockKey!!.key is CtrlKey) {
                    val icon = drawable(blockKey.key!!.icon!!)
                    painter = zone_2.newIconPainter(icon)
                    size = this.ctrl_icon_size
                } else {
                    painter = zone_2.newTextPainter(blockKey.key!!.label!!)

                    var textSizeScale = 1f
                    var textColor = defaultTextColor
                    if (blockKey == zone_2_active_key) {
                        textColor = attrColor(R.attr.xpad_key_chars_special_fg_color)
                        textSizeScale = 1.25f
                    } else if (zone_2_active_key != null) {
                        textColor = attrColor(R.attr.xpad_key_chars_fg_color)
                    }
                    size = textSize * textSizeScale

                    painter.setFillColor(textColor)
                }

                painter.setStart(start)
                painter.setAlign(align)
                painter.setRotate(rotate)
                painter.setSize(size)
            }

            for (j in 0 until block.links.right.size) {
                val blockKey = getAt(blockKeys, 1)[j]
                if (BlockKey.isNull(blockKey)) {
                    continue
                }

                val link = block.links.right[j]
                val start = PointF(link.vertexes[0].x, link.vertexes[0].y)

                var rotate = 0f
                var align: XPainter.Align
                if (orientation == HexagonOrientation.POINTY_TOP) {
                    if (i == 0) {
                        start.offset(textPadding, 0f)
                        align = XPainter.Align.BottomRight
                    } else if (i == 3) {
                        start.offset(-textPadding, 0f)
                        align = XPainter.Align.TopLeft
                    } else if (i < 3) {
                        val dir = if (i == 1) 1 else -1
                        rotate = dir * 60f
                        start.offset(dir * textPadding * sin_30, textPadding * cos_30)

                        align = if (dir > 0) XPainter.Align.BottomRight else XPainter.Align.TopLeft
                    } else {
                        val dir = if (i == 4) 1 else -1
                        rotate = dir * 60f
                        start.offset(-dir * textPadding * sin_30, -textPadding * cos_30)

                        align = if (dir > 0) XPainter.Align.TopLeft else XPainter.Align.BottomRight
                    }
                } else {
                    if (i == 2) {
                        start.offset(0f, textPadding)
                        align = XPainter.Align.BottomLeft
                    } else if (i == 5) {
                        start.offset(0f, -textPadding)
                        align = XPainter.Align.TopRight
                    } else if (i < 2) {
                        val dir = if (i == 0) -1 else 1
                        rotate = dir * 30f
                        start.offset(textPadding * cos_30, dir * textPadding * sin_30)

                        align = XPainter.Align.BottomRight
                    } else {
                        val dir = if (i == 3) -1 else 1
                        rotate = dir * 30f
                        start.offset(-textPadding * cos_30, -dir * textPadding * sin_30)

                        align = XPainter.Align.TopLeft
                    }
                }

                var size: Float
                val painter: XAlignPainter
                if (blockKey!!.key is CtrlKey) {
                    val icon = drawable(blockKey.key!!.icon!!)
                    painter = zone_2.newIconPainter(icon)
                    size = this.ctrl_icon_size
                } else {
                    painter = zone_2.newTextPainter(blockKey.key!!.label!!)

                    var textSizeScale = 1f
                    var textColor = defaultTextColor
                    if (blockKey == zone_2_active_key) {
                        textColor = attrColor(R.attr.xpad_key_chars_special_fg_color)
                        textSizeScale = 1.25f
                    } else if (zone_2_active_key != null) {
                        textColor = attrColor(R.attr.xpad_key_chars_fg_color)
                    }
                    size = textSize * textSizeScale

                    painter.setFillColor(textColor)
                }

                painter.setStart(start)
                painter.setAlign(align)
                painter.setRotate(rotate)
                painter.setSize(size)
            }
        }
    }

    private fun prepareZones(orientation: HexagonOrientation, width: Int, height: Int) {
        val padPadding = this.pad_padding

        val maxCircleRadiusInX = width * 0.5f - padPadding
        val maxCircleRadiusInY = height * 0.5f - padPadding

        val zone_2_HexagonRadius: Float
        val originOffsetInX: Float
        val originOffsetInY: Float
        // Note:
        // - 为 2 级分区分配的半径要尽可能大
        // - 中心坐标需尽可能靠右下角偏移，以确保在右手的可触及范围内
        if (orientation == HexagonOrientation.FLAT_TOP) {
            // 尖角尽可能向右侧边靠拢
            val r1 = maxCircleRadiusInX
            // 水平边尽可能向底边靠拢
            val r2 = maxCircleRadiusInY * cos_30_divided_by_1
            zone_2_HexagonRadius = Math.min(r1, r2)

            originOffsetInX = zone_2_HexagonRadius + padPadding
            originOffsetInY = zone_2_HexagonRadius * cos_30 + padPadding
        } else {
            // 水平边尽可能向右侧边靠拢
            val r1 = maxCircleRadiusInX * cos_30_divided_by_1
            // 尖角尽可能向底边靠拢
            val r2 = maxCircleRadiusInY
            zone_2_HexagonRadius = Math.min(r1, r2)

            originOffsetInX = zone_2_HexagonRadius * cos_30 + padPadding
            originOffsetInY = zone_2_HexagonRadius + padPadding
        }

        val origin = PointF(width - originOffsetInX, height - originOffsetInY)
        this.center_coordinate = origin

        // ==================================================
        // 绘制激活标签分区
        this.active_label_zone = XZone()

        val size = padPadding * 8
        var start = PointF(origin.x - size, 0f)
        var end = PointF(origin.x + size, 0f)
        if (orientation == HexagonOrientation.POINTY_TOP) {
            start = PointF(padPadding, 0f)
            end = PointF(origin.x, 0f)
        }

        val block = XZone.PolygonBlock(start, end)
        this.active_label_zone!!.blocks.add(block)

        // ====================================================
        // 绘制分区
        val zone_0_HexagonRadius = this.zone_0_HexagonRadius
        val zone_1_HexagonRadius = this.zone_1_HexagonRadius
        val zone_2_bound_HexagonRadius = Math.max(width, height).toFloat()

        this.zones[0] = create_zone_0(origin, orientation, zone_0_HexagonRadius)
        this.zones[1] = create_zone_1(origin, orientation, zone_0_HexagonRadius, zone_1_HexagonRadius, false)
        this.zones[2] = create_zone_2(origin,
                                      orientation,
                                      zone_2_HexagonRadius,
                                      zone_2_bound_HexagonRadius,
                                      zone_1_HexagonRadius + dimen(R.dimen.x_keyboard_pad_padding))

        this.inputting_zones[0] = XZone()
        this.inputting_zones[1] = create_zone_1(origin, orientation, zone_0_HexagonRadius, zone_1_HexagonRadius, true)
        this.inputting_zones[2] = this.zones[2]
    }

    /** 创建第 0 级分区：中心正六边形 */
    private fun create_zone_0(
        origin: PointF, orientation: HexagonOrientation, zone_0_HexagonRadius: Float
    ): XZone {
        val zone = XZone()

        val bg_color = attrColor(R.attr.key_ctrl_cursor_bg_color)
        val shadow_style = attrStr(R.attr.key_shadow_style)

        val fill_painter = zone.newPathPainter()
        fill_painter.setFillShadow(shadow_style)
        fill_painter.setFillColor(bg_color)
        fill_painter.setCornerRadius(this.zone_0_CornerRadius)

        val centerHexagonVertexes = ViewUtils.drawHexagon(fill_painter.path, orientation, origin, zone_0_HexagonRadius)
        zone.blocks.add(XZone.PolygonBlock(*centerHexagonVertexes))

        return zone
    }

    /** 创建第 1 级分区：内六边形 */
    private fun create_zone_1(
        origin: PointF, orientation: HexagonOrientation, //
        zone_0_HexagonRadius: Float, zone_1_HexagonRadius: Float, //
        noDivider: Boolean
    ): XZone {
        val zone = XZone()

        val bg_color = attrColor(R.attr.xpad_key_ctrl_bg_color)
        val divider_style = attrStr(R.attr.xpad_key_ctrl_divider_style)
        val shadow_style = attrStr(R.attr.xpad_key_shadow_style)

        val fill_painter = zone.newPathPainter()
        fill_painter.setFillColor(bg_color)
        fill_painter.setFillShadow(shadow_style)
        fill_painter.setCornerRadius(this.zone_1_CornerRadius)

        val innerHexagonAxisRadius = zone_0_HexagonRadius + (zone_1_HexagonRadius - zone_0_HexagonRadius) * 0.25f
        val innerHexagonVertexes = ViewUtils.drawHexagon(fill_painter.path, orientation, origin, zone_1_HexagonRadius)
        val innerHexagonAxisVertexes = ViewUtils.createHexagon(orientation, origin, innerHexagonAxisRadius)

        for (i in innerHexagonVertexes.indices) {
            val currentIndex = i
            val nextIndex = (i + 1) % innerHexagonVertexes.size

            val current = innerHexagonVertexes[i]
            val next = innerHexagonVertexes[nextIndex]

            val axisCurrent = innerHexagonAxisVertexes[currentIndex]
            val axisNext = innerHexagonAxisVertexes[nextIndex]

            val block = XZone.PolygonBlock(origin, current, next)
            zone.blocks.add(block)

            // 中心 Link 为其可视的梯形区域
            block.links.center.addVertexes(axisCurrent, current, next, axisNext)
        }

        if (!noDivider) {
            // - 绘制分隔线
            val stroke_painter = zone.newPathPainter()
            stroke_painter.setStrokeCap(Paint.Cap.ROUND)
            stroke_painter.setStrokeStyle(divider_style)

            // Note：圆角是通过指定半径的圆与矩形的角相切再去掉角的外部后得到的；切点过圆心的线一定与切线垂直
            // - 不清楚为何实际绘制的圆角半径是定义半径的 1.6 倍？
            val innerHexagonCornerActualRadius = this.zone_1_CornerRadius * 1.6f
            val innerHexagonCropRadius = zone_1_HexagonRadius -
                innerHexagonCornerActualRadius * (cos_30_divided_by_1 - 1)
            val innerHexagonCrossRadius = zone_0_HexagonRadius * 0.9f // 确保中心按下后依然能够显示分隔线
            val innerHexagonCropCornerVertexes = ViewUtils.createHexagon(orientation, origin, innerHexagonCropRadius)
            val innerHexagonCrossCircleVertexes = ViewUtils.createHexagon(orientation,
                                                                          origin,
                                                                          innerHexagonCrossRadius)
            for (i in innerHexagonVertexes.indices) {
                val start = innerHexagonCrossCircleVertexes[i]
                val end = innerHexagonCropCornerVertexes[i]

                stroke_painter.path.moveTo(start.x, start.y)
                stroke_painter.path.lineTo(end.x, end.y)
            }
        }

        return zone
    }

    /** 绘制第 2 级分区：外六边形，不封边，且辐射轴线范围内均为其分区空间 */
    private fun create_zone_2(
        origin: PointF, orientation: HexagonOrientation, //
        zone_2_HexagonRadius: Float, zone_2_bound_HexagonRadius: Float, //
        spacing_from_origin: Float
    ): XZone {
        val zone = XZone()

        val divider_style = attrStr(R.attr.xpad_key_chars_divider_style)
        val shadow_style = attrStr(R.attr.xpad_key_chars_divider_shadow_style)

        val stroke_painter = zone.newPathPainter()
        stroke_painter.setStrokeCap(Paint.Cap.ROUND) // 设置端点为圆形
        stroke_painter.setStrokeStyle(divider_style)
        stroke_painter.setStrokeShadow(shadow_style)

        val outerHexagonVertexes = ViewUtils.createHexagon(orientation, origin, zone_2_HexagonRadius)
        for (outerHexagonVertex in outerHexagonVertexes) {
            val start = origin
            val end = outerHexagonVertex

            stroke_painter.path.moveTo(start.x, start.y)
            stroke_painter.path.lineTo(end.x, end.y)
        }

        // - 确定一个最大外边界
        val maxHexagonBoundVertexes = ViewUtils.createHexagon(orientation, origin, zone_2_bound_HexagonRadius)
        for (i in outerHexagonVertexes.indices) {
            val currentIndex = i
            val nextIndex = (i + 1) % maxHexagonBoundVertexes.size

            val current = maxHexagonBoundVertexes[currentIndex]
            val next = maxHexagonBoundVertexes[nextIndex]

            val block = XZone.PolygonBlock(origin, current, next)
            zone.blocks.add(block)
        }

        // - 添加垂直于左右轴线的 Link
        val axis_link_count = 4
        val outerHexagonAxisSpacing = (zone_2_HexagonRadius - spacing_from_origin) / (axis_link_count - 1)

        val axisHexagonVertexesArray = arrayOfNulls<Array<PointF>>(axis_link_count)
        for (i in 0 until axis_link_count) {
            val axisHexagonRadius = (spacing_from_origin + outerHexagonAxisSpacing * i) * cos_30_divided_by_1
            val axisHexagonVertexes = ViewUtils.createHexagon(
                if (orientation == HexagonOrientation.FLAT_TOP) HexagonOrientation.POINTY_TOP
                else HexagonOrientation.FLAT_TOP,
                origin,
                axisHexagonRadius
            )

            axisHexagonVertexesArray[i] = axisHexagonVertexes
        }

        for (i in 0 until axisHexagonVertexesArray.size - 1) {
            val innerVertexes = axisHexagonVertexesArray[i]!!
            val outerVertexes = axisHexagonVertexesArray[i + 1]!!

            for (j in innerVertexes.indices) {
                val beforeIndex = if (orientation == HexagonOrientation.FLAT_TOP)
                    (if (j > 0) j else innerVertexes.size) - 1 else j
                val currentIndex = if (orientation == HexagonOrientation.FLAT_TOP) j else (j + 1) % innerVertexes.size
                val afterIndex = if (orientation == HexagonOrientation.FLAT_TOP)
                    (j + 1) % innerVertexes.size else (j + 2) % innerVertexes.size

                val innerBefore = innerVertexes[beforeIndex]
                val innerCurrent = innerVertexes[currentIndex]
                val innerAfter = innerVertexes[afterIndex]

                val outerBefore = outerVertexes[beforeIndex]
                val outerCurrent = outerVertexes[currentIndex]
                val outerAfter = outerVertexes[afterIndex]

                val block = zone.blocks[j] as XZone.PolygonBlock

                if (i == 1) {
                    block.links.center.addVertexes(innerCurrent, outerCurrent)
                }

                val leftLink = XZone.Link()
                block.links.left.add(leftLink)

                // 左侧从轴线相交点逆时针旋转
                leftLink.addVertexes(middle(innerCurrent, innerBefore),
                                     innerCurrent,
                                     outerCurrent,
                                     middle(outerCurrent, outerBefore))

                val rightLink = XZone.Link()
                block.links.right.add(rightLink)

                // 右侧从轴线相交点顺时针旋转
                rightLink.addVertexes(middle(innerCurrent, innerAfter),
                                      innerCurrent,
                                      outerCurrent,
                                      middle(outerCurrent, outerAfter))
            }
        }

        return zone
    }

    private fun start_zone_1_animator(from: Float, to: Float) {
        start_zone_1_animator(from, to, null)
    }

    private fun start_zone_1_animator(from: Float, to: Float, listener: Animator.AnimatorListener?) {
        var current = from
        if (this.zone_1_animator != null) {
            current = this.zone_1_animator!!.getAnimatedValue() as Float

            stop_zone_1_animator()
        }

        this.zone_1_animator = ValueAnimator.ofFloat(current, to)
        this.zone_1_animator!!.duration = 80

        if (listener != null) {
            this.zone_1_animator!!.addListener(listener)
        }
        this.zone_1_animator!!.addUpdateListener(this.zone_1_animator_update_listener)

        this.zone_1_animator!!.start()
    }

    private fun stop_zone_1_animator() {
        if (this.zone_1_animator == null) {
            return
        }

        this.zone_1_animator!!.cancel()
        this.zone_1_animator = null
    }

    private fun on_zone_1_update_animation(animation: ValueAnimator) {
        invalidate()

        val origin = this.center_coordinate
        val orientation = this.orientation
        val zone_0_HexagonRadius = this.zone_0_HexagonRadius

        val zone_1_HexagonRadius = animation.getAnimatedValue() as Float
        this.inputting_zones[1] = create_zone_1(origin, orientation, zone_0_HexagonRadius, zone_1_HexagonRadius, true)
    }

    private fun middle(p1: PointF, p2: PointF): PointF {
        return PointF((p1.x + p2.x) / 2f, (p1.y + p2.y) / 2f)
    }

    private fun drawable(resId: Int): Drawable {
        return AppCompatResources.getDrawable(getContext(), resId)!!
    }

    private fun dimen(resId: Int): Float {
        return ScreenUtils.pxFromDimension(getContext(), resId)
    }

    private fun attrColor(resId: Int): Int {
        return ThemeUtils.getColorByAttrId(getContext(), resId)
    }

    private fun attrStr(resId: Int): String {
        return ThemeUtils.getStringByAttrId(getContext(), resId)
    }

    private fun <T> getAt(array: Array<T>, index: Int): T {
        val size = array.size
        val idx = getIndex(size, index)

        return array[idx]
    }

    private fun getIndex(size: Int, index: Int): Int {
        var idx = if (index < 0) size + index else index
        idx %= size

        if (this.reversed) {
            idx = if (size == 2) (size - 1 - index) % size else (size + (size / 2 - 1) - index) % size
        }
        return idx
    }

    private fun getBlockKey(blockIndex: BlockIndex?): BlockKey? {
        return getBlockKey(blockIndex, 0)
    }

    private fun getBlockKey(blockIndex: BlockIndex?, blockIndexDiff: Int): BlockKey? {
        if (blockIndex == null) {
            return null
        }

        when (blockIndex.zone) {
            0 -> return this.zone_0_key
            1 -> return getAt(this.zone_1_keys!!, blockIndex.block)
            2 -> {
                if (blockIndexDiff == 0) {
                    return null
                }

                val blockKeysArray = getBlockKeys_In_Zone_2(blockIndex.block, true)
                val blockKeys = blockKeysArray[getIndex(blockKeysArray.size, if (blockIndexDiff > 0) 1 else 0)]

                val nonNullBlockKeys = blockKeys.filter { !BlockKey.isNull(it) }.toTypedArray()
                val totalBlockKeys = nonNullBlockKeys.size
                if (totalBlockKeys == 0) {
                    return null
                }

                val blockKeyAbsIndex = Math.abs(blockIndexDiff) - 1
                val blockKeyIndex = blockKeyAbsIndex % totalBlockKeys

                return nonNullBlockKeys[blockKeyIndex]
            }
        }
        return null
    }

    private fun getActiveBlockKey_In_Zone_2(): BlockKey? {
        if (this.state.type != XPadState.Type.InputChars_Input_Doing) {
            return null
        }

        val stateData = this.state.data as XPadState.BlockData
        val blockKey = getBlockKey(BlockIndex(2, stateData.getStartBlock()), stateData.getBlockDiff())

        return if (BlockKey.isNull(blockKey) || blockKey!!.key!!.disabled) null else blockKey
    }

    private fun isActiveBlock_In_Zone_2(index: Int): Boolean {
        return this.state.type == XPadState.Type.InputChars_Input_Doing &&
            (this.state.data as XPadState.BlockData).getStartBlock() == index
    }

    private fun findBlockAt(x: Float, y: Float): BlockIndex? {
        val zones = determineZones()

        for (i in zones.indices) {
            val zone = zones[i]

            for (j in 0 until zone.blocks.size) {
                val block = zone.blocks[j]

                if (block.contains(PointF(x, y))) {
                    return BlockIndex(i, j)
                }
            }
        }
        return null
    }

    private fun determineZones(): Array<XZone> {
        return when (this.state.type) {
            XPadState.Type.Init, XPadState.Type.Editor_Edit_Doing -> this.zones
            else -> this.inputting_zones
        }
    }

    private fun getBlockKeys_In_Zone_2(blockIndex: Int, isActiveBlock: Boolean): Array<Array<BlockKey?>> {
        val blockKeysArray: Array<Array<BlockKey?>> = this.zone_2_keys!![getIndex(this.zone_2_keys!!.size, blockIndex)] as Array<Array<BlockKey?>>
        if (this.state.type != XPadState.Type.InputChars_Input_Doing || !isActiveBlock) {
            return blockKeysArray
        }

        val stateData = this.state.data as XPadState.BlockData
        val blockIndexDiff = stateData.getBlockDiff()
        if (blockIndexDiff == 0) {
            return blockKeysArray
        }

        val blockKeysIndex = if (blockIndexDiff > 0) 1 else 0
        var blockKeys: Array<BlockKey?> = blockKeysArray[getIndex(blockKeysArray.size, blockKeysIndex)]
        val nonNullBlockKeys = blockKeys.filter { !BlockKey.isNull(it) }.toTypedArray()
        val totalBlockKeys = nonNullBlockKeys.size
        if (totalBlockKeys == 0) {
            return blockKeysArray
        }

        val blockKeyAbsIndex = Math.abs(blockIndexDiff) - 1
        val replacementBlockKeyIndex = blockKeyAbsIndex / totalBlockKeys
        if (replacementBlockKeyIndex == 0) {
            return blockKeysArray
        }

        val newBlockKeysArray: Array<Array<BlockKey?>> = Array(blockKeysArray.size) { i ->
            blockKeysArray[i].copyOf(blockKeysArray[i].size)
        }

        blockKeys = newBlockKeysArray[getIndex(newBlockKeysArray.size, blockKeysIndex)]

        var changed = false
        for (i in blockKeys.indices) {
            val blockKey = blockKeys[i]

            if (!BlockKey.isNull(blockKey) &&
                blockKey!!.key is CharKey &&
                (blockKey.key as CharKey).hasReplacement()
            ) {
                val key = (blockKey.key as CharKey).createReplacementKey(replacementBlockKeyIndex)

                blockKeys[i] = BlockKey(blockKey, key)
                changed = true
            }
        }

        return if (changed) newBlockKeysArray else blockKeysArray
    }

    private fun onGesture_End(
        listener: KeyboardView.GestureListener?,
        data: ViewGestureDetector.GestureData, //
        simulationTerminated: Boolean
    ) {
        reset()

        var key = CtrlKey.build(CtrlKey.Type.NoOp)
        trigger_Gesture(listener, key, ViewGestureDetector.GestureType.PressEnd, data)

        if (simulationTerminated) {
            key = CtrlKey.build(CtrlKey.Type.XPad_Simulation_Terminated)
            trigger_Gesture(listener, key, ViewGestureDetector.GestureType.PressEnd, data)
        }
    }

    private fun onGesture_Over_Zone_0(
        listener: KeyboardView.GestureListener?,
        type: ViewGestureDetector.GestureType,
        data: ViewGestureDetector.GestureData
    ) {
        if (try_OnGesture_when_Editor_Edit_Doing(listener, type, data)) {
            return
        }

        if (this.state.type != XPadState.Type.Init) {
            return
        }

        val blockKey = this.zone_0_key

        when (type) {
            ViewGestureDetector.GestureType.PressStart -> {
                val zones = determineZones()
                val centerZone = zones[0]

                centerZone.press()
            }
            ViewGestureDetector.GestureType.SingleTap -> { // 用于播放双击提示音：两次单击音效
                trigger_Gesture(listener, blockKey, type, data)
            }
            ViewGestureDetector.GestureType.DoubleTap -> {
                trigger_Gesture(listener, blockKey, type, data)
                // Note：进入编辑器编辑状态会发生键盘切换，故而，需显式重置状态
                reset()
            }
            ViewGestureDetector.GestureType.MovingStart -> {
                this.state = XPadState(XPadState.Type.Editor_Edit_Doing)
                trigger_Gesture(listener, blockKey, type, data)
            }
            else -> {}
        }
    }

    private fun onGesture_Over_Zone_1(
        listener: KeyboardView.GestureListener?,
        type: ViewGestureDetector.GestureType,
        data: ViewGestureDetector.GestureData
    ) {
        if (try_OnGesture_when_Editor_Edit_Doing(listener, type, data)) {
            return
        }

        when (type) {
            ViewGestureDetector.GestureType.SingleTap -> {
                val blockKey = getBlockKey(this.active_block)
                if (BlockKey.isNull(blockKey)) {
                    return
                }

                trigger_Gesture(listener, blockKey, type, data)
            }
            ViewGestureDetector.GestureType.MovingStart -> {
                this.state = XPadState(XPadState.Type.InputChars_Input_Waiting)

                // 预备输入：减少定位输入分区的滑行距离
                start_zone_1_animator(this.zone_1_HexagonRadius, this.zone_1_HexagonRadius_input_waiting)

                val blockKey = getBlockKey(this.active_block)
                if (BlockKey.isNull(blockKey)) {
                    return
                }

                // 发送点击事件以触发通用的子键盘切换
                trigger_SingleTap_Gesture(listener, blockKey!!, data)
            }
            ViewGestureDetector.GestureType.Moving -> {
                if (this.state.type != XPadState.Type.InputChars_Input_Doing) {
                    return
                }

                // 再次进入第 2 分区，则表示当前输入已确定
                val blockKey = getActiveBlockKey_In_Zone_2()

                // 重置当前的状态数据：在获取 BlockKey 后再执行
                val stateData = this.state.data as XPadState.BlockData
                stateData.reset()

                if (BlockKey.isNull(blockKey)) {
                    return
                }

                trigger_SingleTap_Gesture(listener, blockKey!!, data)
            }
            else -> {}
        }
    }

    private fun onGesture_Over_Zone_2(
        listener: KeyboardView.GestureListener?,
        type: ViewGestureDetector.GestureType,
        data: ViewGestureDetector.GestureData
    ) {
        if (try_OnGesture_when_Editor_Edit_Doing(listener, type, data)) {
            return
        }

        if (type != ViewGestureDetector.GestureType.Moving) {
            return
        }

        val zones = determineZones()
        val blockIndex = this.active_block!!.block

        when (this.state.type) {
            XPadState.Type.InputChars_Input_Waiting -> {
                val level_2_zone = zones[2]
                val stateData = XPadState.BlockData(level_2_zone.blocks.size)
                this.state = XPadState(XPadState.Type.InputChars_Input_Doing, stateData)

                stateData.updateCurrentBlock(blockIndex)
            }
            XPadState.Type.InputChars_Input_Doing -> {
                (this.state.data as XPadState.BlockData).updateCurrentBlock(blockIndex)
            }
            else -> {}
        }
    }

    private fun try_OnGesture_when_Editor_Edit_Doing(
        listener: KeyboardView.GestureListener?,
        type: ViewGestureDetector.GestureType,
        data: ViewGestureDetector.GestureData
    ): Boolean {
        if (this.state.type != XPadState.Type.Editor_Edit_Doing) {
            return false
        }

        val blockKey = this.zone_0_key

        when (type) {
            ViewGestureDetector.GestureType.Moving -> {
                trigger_Gesture(listener, blockKey, type, data)
                return true
            }
            ViewGestureDetector.GestureType.MovingEnd -> {
                trigger_Gesture(listener, blockKey, type, data)
                reset()
                return true
            }
            else -> return false
        }
    }

    private fun trigger_Moving_Gesture(
        listener: KeyboardView.GestureListener?,
        key: Key?,
        data: ViewGestureDetector.GestureData
    ) {
        val movingData = ViewGestureDetector.MovingGestureData(data, Motion.none)
        trigger_Gesture(listener, key, ViewGestureDetector.GestureType.Moving, movingData)
    }

    private fun trigger_SingleTap_Gesture(
        listener: KeyboardView.GestureListener?,
        blockKey: BlockKey,
        data: ViewGestureDetector.GestureData
    ) {
        val tapData = ViewGestureDetector.SingleTapGestureData(data, 0)

        trigger_Gesture(listener, blockKey, ViewGestureDetector.GestureType.SingleTap, tapData)
    }

    private fun trigger_Gesture(
        listener: KeyboardView.GestureListener?,
        blockKey: BlockKey?,
        type: ViewGestureDetector.GestureType,
        data: ViewGestureDetector.GestureData
    ) {
        val key = if (!BlockKey.isNull(blockKey)) blockKey!!.key else null

        trigger_Gesture(listener, key, type, data)
    }

    private fun trigger_Gesture(
        listener: KeyboardView.GestureListener?,
        key: Key?,
        type: ViewGestureDetector.GestureType,
        data: ViewGestureDetector.GestureData
    ) {
        if (listener != null) {
            // Note：向外部传递的 GestureData 不需要做坐标转换
            listener.onGesture(key, type, data)
        }
    }

    // ====================================================================
    fun createGestureSimulator(): GestureSimulator {
        return GestureSimulator()
    }

    private fun get_center_coordinate(): PointF {
        return this.center_coordinate
    }

    private fun get_zone_1_keys(): Array<BlockKey?> {
        return this.zone_1_keys!!
    }

    private fun get_zone_2_keys(): Array<Array<Array<BlockKey?>>> {
        return this.zone_2_keys!!
    }
    // ====================================================================

    open class BlockIndex(
        @JvmField val zone: Int,
        @JvmField val block: Int,
    ) {
        override fun equals(other: Any?): Boolean {
            if (this === other) {
                return true
            }
            if (other == null || javaClass != other.javaClass) {
                return false
            }

            val that = other as BlockIndex
            return this.zone == that.zone && this.block == that.block
        }
    }

    private class BlockKey(
        zone: Int,
        block: Int,
        @JvmField val x: Int,
        @JvmField val y: Int,
        @JvmField val key: Key?,
    ) : BlockIndex(zone, block) {

        constructor(other: BlockKey, key: Key?) : this(other.zone, other.block, other.x, other.y, key)

        override fun equals(other: Any?): Boolean {
            if (this === other) {
                return true
            }
            if (other == null || javaClass != other.javaClass) {
                return false
            }

            val that = other as BlockKey
            return this.zone == that.zone &&
                this.block == that.block &&
                this.x == that.x &&
                this.y == that.y &&
                Objects.equals(this.key, that.key)
        }

        override fun hashCode(): Int {
            return Objects.hash(this.zone, this.block, this.x, this.y, this.key)
        }

        companion object {
            @JvmStatic
            fun isNull(blockKey: BlockKey?): Boolean {
                return blockKey == null || blockKey.key == null
            }
        }
    }

    private inner class Zone1AnimatorUpdateListener : ValueAnimator.AnimatorUpdateListener {
        override fun onAnimationUpdate(animation: ValueAnimator) {
            on_zone_1_update_animation(animation)
        }
    }

    inner class GestureSimulator {
        private val handler = GestureSimulatorHandler(this)

        private var stopped: Boolean = false

        fun stop() {
            this.handler.stop()

            this.stopped = true
            this@XPadView.simulating = false
        }

        fun isStopped(): Boolean {
            return this.stopped
        }

        fun input(startKey: Key?, targetKey: Key?, after: Runnable) {
            this.stopped = false
            this@XPadView.simulating = true

            doInput(startKey, targetKey, Runnable {
                after.run()
                this@XPadView.simulating = false
            })
        }

        fun input(targetKey: Key?, after: Runnable) {
            input(null, targetKey, after)
        }

        private fun doInput(startKey: Key?, targetKey: Key?, after: Runnable) {
            val endPoint = get_center_coordinate()

            // ==================================================================
            val gestures = ArrayList<Runnable>()

            if (startKey == null) {
                gestures.add {
                    val type = ViewGestureDetector.GestureType.PressStart
                    this@XPadView.trailer.onGesture(type, createGestureData(type, endPoint))
                }
            } else {
                gestures.add {
                    val startBlockKey = getMatchedBlockKey(startKey)
                    val startPoint = getBlockCenter(startBlockKey!!)

                    executeGesture(ViewGestureDetector.GestureType.PressEnd, startPoint)
                    executeGesture(ViewGestureDetector.GestureType.PressStart, startPoint)

                    executeGesture(ViewGestureDetector.GestureType.MovingStart, startPoint)
                    executeGesture(ViewGestureDetector.GestureType.Moving, startPoint)

                    executeGesture(ViewGestureDetector.GestureType.Moving, endPoint)
                }
            }

            gestures.addAll(createCharKeyGesture(targetKey))

            gestures.add {
                executeGesture(ViewGestureDetector.GestureType.Moving, endPoint)
            }

            if (startKey == null) {
                gestures.add {
                    var type = ViewGestureDetector.GestureType.PressEnd
                    this@XPadView.trailer.onGesture(type, createGestureData(type, endPoint))

                    type = ViewGestureDetector.GestureType.PressStart
                    this@XPadView.trailer.onGesture(type, createGestureData(type, endPoint))
                }
            } else {
                gestures.add {
                    executeGesture(ViewGestureDetector.GestureType.PressEnd, endPoint)
                }
            }

            // ============================================================
            gestures.add(after)

            executeGestures(gestures)
        }

        internal fun executeGestures(cbs: List<Runnable>) {
            if (cbs.isEmpty()) {
                return
            }

            val msg = this.handler.obtainMessage(GestureSimulatorHandler.MSG_TICK, cbs)
            this.handler.sendMessageDelayed(msg, 500)
        }

        private fun executeGesture(type: ViewGestureDetector.GestureType, point: PointF) {
            val offset = PointF(0f, 0f)
            val data = createGestureData(type, point)

            onGesture(null, type, data, offset, false)
        }

        private fun createCharKeyGesture(charKey: Key?): List<Runnable> {
            val charBlockKey = getMatchedBlockKey(charKey)
            val charBlockKeyAxis = charBlockKey!!.x
            val charBlockKeyCross = charBlockKey.y + 2

            val gestures = ArrayList<Runnable>()
            for (i in 0 until charBlockKeyCross) {
                val targetBlock = charBlockKey.block + if (charBlockKeyAxis == 0) -i else i
                val targetBlockIndex = BlockIndex(charBlockKey.zone, targetBlock)

                gestures.add {
                    val point = getBlockCenter(targetBlockIndex)
                    executeGesture(ViewGestureDetector.GestureType.Moving, point)
                }
            }
            return gestures
        }

        private fun createGestureData(
            type: ViewGestureDetector.GestureType, point: PointF
        ): ViewGestureDetector.GestureData {
            val data = ViewGestureDetector.GestureData(point.x, point.y, 0L)

            when (type) {
                ViewGestureDetector.GestureType.Moving,
                ViewGestureDetector.GestureType.MovingStart -> {
                    return ViewGestureDetector.MovingGestureData(data, Motion.none)
                }
                else -> {}
            }
            return data
        }

        private fun getBlockCenter(blockIndex: BlockIndex): PointF {
            val zones = determineZones()
            val blocks = zones[blockIndex.zone].blocks
            val index = getIndex(blocks.size, blockIndex.block)
            val block = blocks[index] as XZone.BaseBlock

            return block.links.center.center
        }

        private fun getMatchedBlockKey(key: Key?): BlockKey? {
            for (blockKey in get_zone_1_keys()) {
                if (BlockKey.isNull(blockKey)) {
                    continue
                }

                if (key is CtrlKey &&
                    key.type!!.match(blockKey!!.key) &&
                    key.option == (blockKey.key as CtrlKey).option
                ) {
                    return blockKey
                }
            }

            for (zone_2_key in get_zone_2_keys()) {
                for (blockKeys in zone_2_key) {
                    val nonNullBlockKeys = blockKeys.filter { !BlockKey.isNull(it) }.toTypedArray()
                    for (i in nonNullBlockKeys.indices) {
                        val blockKey = nonNullBlockKeys[i]!!

                        if (key!!.value == blockKey.key!!.value) {
                            return BlockKey(blockKey.zone, blockKey.block, blockKey.x, i, key)
                        } else if (blockKey.key is CharKey &&
                            (blockKey.key as CharKey).canReplaceTheKey(key)
                        ) {
                            return BlockKey(blockKey.zone, blockKey.block, blockKey.x,
                                            // Note：替换字符的输入位置需要环绕轴上字符一周
                                            i + nonNullBlockKeys.size, key)
                        }
                    }
                }
            }
            return null
        }
    }

    private class GestureSimulatorHandler(private val simulator: GestureSimulator) :
        Handler(Looper.getMainLooper()) {

        companion object {
            const val MSG_TICK: Int = 1
        }

        fun stop() {
            removeMessages(MSG_TICK)
        }

        override fun handleMessage(msg: Message) {
            if (msg.what == MSG_TICK) {
                val cbs = msg.obj as List<Runnable>
                val first = CollectionUtils.first(cbs)

                first!!.run()

                this.simulator.executeGestures(if (cbs.isEmpty()) cbs else cbs.subList(1, cbs.size))
            }
        }
    }
}
