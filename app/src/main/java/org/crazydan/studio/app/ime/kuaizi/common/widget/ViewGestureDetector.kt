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

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.os.SystemClock
import android.view.MotionEvent
import android.view.ViewConfiguration
import androidx.annotation.NonNull
import org.crazydan.studio.app.ime.kuaizi.common.Motion
import org.crazydan.studio.app.ime.kuaizi.common.Point
import org.crazydan.studio.app.ime.kuaizi.common.log.Logger
import org.crazydan.studio.app.ime.kuaizi.common.utils.CollectionUtils
import java.util.LinkedHashSet

/**
 * 手势检测器
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-07-13
 */
open class ViewGestureDetector(context: Context) {
    protected val log: Logger = Logger.getLogger(javaClass)

    private val listeners: MutableSet<Listener> = LinkedHashSet()
    private val movingTracker: MutableList<GestureData> = ArrayList()
    /** 判定移动的最小 距离 的阈值（单位：px） */
    private val movingDistanceThreshold: Int

    private var moving: Boolean = false
    private var longPressing: Boolean = false
    private var longPressHandler: LongPressHandler? = null

    private var latestPressStart: GestureData? = null
    private var latestSingleTap: SingleTapGestureData? = null

    interface Listener {
        fun onGesture(type: GestureType, data: GestureData)
    }

    init {
        // 参考 android.view.GestureDetector#init
        val configuration = ViewConfiguration.get(context)

        this.movingDistanceThreshold = configuration.scaledTouchSlop
    }

    fun addListener(listener: Listener): ViewGestureDetector {
        this.listeners.add(listener)
        return this
    }

    fun reset() {
        this.log.beginTreeLog("Gesture Reset")

        onGestureEnd(this.latestPressStart)

        this.log.endTreeLog()
    }

    open fun onTouchEvent(@NonNull e: MotionEvent) {
        var data = GestureData.from(e)

        this.log.beginTreeLog("Handle %s") { arrayOf<Any?>(getActionName(e)) }
            .debug("Gesture Data: %s") { arrayOf<Any?>(data) }

        when (e.action) {
            MotionEvent.ACTION_DOWN -> {
                // Note: 优先触发长按监听，以确保其在指定的延时后能够及时执行，
                // 而不会因为后续监听的执行导致其执行被延后
                startLongPress(data)
                onPressStart(data)
            }
            // Note: 有些机型会在 ACTION_DOWN 后立即触发 ACTION_MOVE
            MotionEvent.ACTION_MOVE -> {
                // Note: 移动开始时，可能还未触发长按监听，故而需显式取消长按监听
                if (this.moving && !this.longPressing) {
                    stopLongPress()
                }

                onMoving(data)
            }
            MotionEvent.ACTION_UP -> {
                // Note: ACTION_UP 会触发多次，需确保仅与最近的 ACTION_DOWN 相邻的才有效
                if (this.latestPressStart != null) {
                    if (!this.longPressing && !this.moving) {
                        onSingleTap(data)
                    } else if (!this.longPressing && isFlipping()) {
                        onFlipping(data)
                    }
                }

                onGestureEnd(data)
            }
            MotionEvent.ACTION_CANCEL -> {
                onGestureEnd(data)
            }
        }

        this.log.endTreeLog()
    }

    private fun onGestureEnd(data: GestureData?) {
        this.log.beginTreeLog("Gesture End")

        // Note: 先结束带定时任务的事件
        onLongPressEnd(data)
        onMovingEnd(data)

        onPressEnd(data)

        this.log.endTreeLog()
    }

    private fun onPressStart(data: GestureData) {
        this.latestPressStart = data

        triggerListeners(GestureType.PressStart, data)
    }

    private fun onPressEnd(data: GestureData?) {
        this.latestPressStart = null
        // Note: 最近的单击数据不能被重置，其将用于判断多次点击是否为有效的连击，如双击等
        //this.latestSingleTap = null;

        if (data != null) {
            triggerListeners(GestureType.PressEnd, data)
        }
    }

    private fun startLongPress(data: GestureData) {
        this.log.debug("Start Long Press")

        stopLongPress()

        val handler = getLongPressHandler()
        val msg = handler.obtainMessage(LongPressHandler.MSG_LONG_PRESS, data)

        handler.sendMessageDelayed(msg, LONG_PRESS_TIMEOUT_MILLS)
    }

    private fun startLongPressTick(data: LongPressTickGestureData) {
        if (!this.longPressing) {
            return
        }

        this.log.debug("Start Long Press Tick")

        val timeout = LONG_PRESS_TICK_TIMEOUT_MILLS
        val newData = LongPressTickGestureData(data, data.tick + 1, data.duration + timeout)

        val handler = getLongPressHandler()
        val msg = handler.obtainMessage(LongPressHandler.MSG_LONG_PRESS_TICK, newData)

        handler.sendMessageDelayed(msg, timeout)
    }

    private fun stopLongPress() {
        this.longPressing = false

        if (this.longPressHandler != null) {
            this.log.debug("Stop Long Press Handler")

            this.longPressHandler!!.stop()
            this.longPressHandler = null
        }
    }

    private fun onLongPressStart(data: GestureData) {
        this.longPressing = true

        val newData = GestureData.newFrom(data)
        triggerListeners(GestureType.LongPressStart, newData)

        // 事件处理完后，再准备首次触发 tick
        val tickData = LongPressTickGestureData(data, 0, 0)
        startLongPressTick(tickData)
    }

    private fun onLongPressTick(data: LongPressTickGestureData) {
        if (!this.longPressing) {
            return
        }

        // 若发生了移动，则需要更新 tick 事件发生位置
        var tickData = data
        val size = this.movingTracker.size
        if (size > 0) {
            val end = this.movingTracker[size - 1]

            tickData = LongPressTickGestureData(end, data.tick, data.duration)
        }

        // 分发当前 tick 事件
        val newData = LongPressTickGestureData.newFrom(tickData)
        triggerListeners(GestureType.LongPressTick, newData)

        // 事件处理完后，再准备触发下一个 tick
        startLongPressTick(tickData)
    }

    private fun onLongPressEnd(data: GestureData?) {
        val hasLongPressing = this.longPressing
        stopLongPress()

        if (hasLongPressing && data != null) {
            triggerListeners(GestureType.LongPressEnd, data)
        }
    }

    private fun onSingleTap(data: GestureData) {
        var tapData = SingleTapGestureData(data, 0)

        val latestTapData = this.latestSingleTap
        val isContinuousTap = latestTapData != null
            && data.timestamp - latestTapData.timestamp < DOUBLE_TAP_TIMEOUT_MILLS
        if (isContinuousTap) {
            val start = this.latestSingleTap
            val motion = createMotion(data, start)

            // 仅在相同位置的点击才做次数累加
            if (motion.distance < this.movingDistanceThreshold * 1.5) {
                tapData = SingleTapGestureData(data, latestTapData.tick + 1)
            }
        }

        this.latestSingleTap = tapData

        // Note：双击也会触发两次单击事件，且均先于双击事件触发
        triggerListeners(GestureType.SingleTap, tapData)

        // 仅连续单击中的第二次才触发双击事件
        if (tapData.tick == 1) {
            triggerListeners(GestureType.DoubleTap, data)
        }
    }

    private fun onMoving(data: GestureData) {
        var movingData = data
        // Note: PressStart、MovingStart、Flipping 均须发生在相同的位置上
        if (!this.moving && this.movingTracker.isEmpty()) {
            // Note: 在一次完整的 按下 到 释放 的过程中，可能发生 #reset() 重置的情况，
            // 这时，需忽略对移动手势的处理
            if (this.latestPressStart == null) {
                return
            }
            movingData = this.latestPressStart!!
        }

        // 跳过最后位置不变的轨迹点
        val last = CollectionUtils.last(this.movingTracker)
        if (last != null && last.at == movingData.at) {
            return
        }
        this.movingTracker.add(movingData)

        val size = this.movingTracker.size
        if (size < 2) {
            return
        }

        val start = this.movingTracker[0]
        val end = this.movingTracker[size - 1]
        val motion = createMotion(end, start)

        // 移动开始
        if (!this.moving && motion.distance > this.movingDistanceThreshold) {
            this.moving = true

            // Note: MovingStart 需从事件初始发生位置开始触发，
            // 然后，再继续触发当前点的 Moving 事件
            triggerListeners(GestureType.MovingStart, start)
        }

        if (this.moving) {
            val newData = MovingGestureData(movingData, motion)

            triggerListeners(GestureType.Moving, newData)
        }
    }

    private fun onMovingEnd(data: GestureData?) {
        val hasMoving = this.moving
        this.moving = false
        this.movingTracker.clear()

        if (hasMoving && data != null) {
            triggerListeners(GestureType.MovingEnd, data)
        }
    }

    private fun onFlipping(data: GestureData) {
        val size = this.movingTracker.size
        val start = this.movingTracker[0]
        // Note: g2 应该始终与 data 相同
        val end = this.movingTracker[size - 1]

        val motion = createMotion(end, start)
        if (motion.distance <= 0) {
            return
        }

        // Note: 坐标位置设置为事件初始发生位置
        val newData = FlippingGestureData(start, motion)

        triggerListeners(GestureType.Flipping, newData)
    }

    private fun isFlipping(): Boolean {
        val size = this.movingTracker.size
        if (size < 2) {
            return false
        }

        val start = this.movingTracker[0]
        val end = this.movingTracker[size - 1]

        return end.timestamp - start.timestamp < FLIPPING_TIMEOUT_MILLS
    }

    private fun triggerListeners(type: GestureType, data: GestureData) {
        for (listener in this.listeners) {
            this.log.beginTreeLog("Dispatch %s to %s") { arrayOf<Any?>(type, listener.javaClass) }

            listener.onGesture(type, data)

            this.log.endTreeLog()
        }
    }

    private fun createMotion(newData: GestureData, oldData: GestureData?): Motion {
        if (oldData == null) {
            return Motion.none
        }

        return oldData.at.motion(newData.at)
    }

    private fun getLongPressHandler(): LongPressHandler {
        if (this.longPressHandler == null) {
            this.longPressHandler = LongPressHandler(this)
        }
        return this.longPressHandler!!
    }

    protected open fun getActionName(e: MotionEvent): String? {
        return when (e.action) {
            MotionEvent.ACTION_DOWN -> "ACTION_DOWN"
            MotionEvent.ACTION_MOVE -> "ACTION_MOVE"
            MotionEvent.ACTION_UP -> "ACTION_UP"
            MotionEvent.ACTION_CANCEL -> "ACTION_CANCEL"
            else -> null
        }
    }

    enum class GestureType {
        /** 开始按压 */
        PressStart,
        /** 结束按压 */
        PressEnd,
        /** 开始长按 */
        LongPressStart,
        /** 长按 tick */
        LongPressTick,
        /** 结束长按 */
        LongPressEnd,
        /** 单击 */
        SingleTap,
        /** 双击 */
        DoubleTap,
        /** 开始移动 */
        MovingStart,
        /** 移动: 手指在屏幕上移动 */
        Moving,
        /** 结束移动 */
        MovingEnd,
        /** 翻动: 在一段时间内完成手指按下、移动到抬起的过程，期间没有其他动作 */
        Flipping,
    }

    open class GestureData(
        @JvmField val at: Point,
        @JvmField val timestamp: Long,
    ) {

        constructor(x: Float, y: Float, timestamp: Long) : this(Point(x, y), timestamp)

        override fun toString(): String {
            return "{x=" + this.at.x + ", y=" + this.at.y + ", timestamp=" + this.timestamp + '}'
        }

        companion object {
            @JvmStatic
            fun newFrom(g: GestureData, x: Float, y: Float): GestureData {
                return GestureData(x, y, g.timestamp)
            }

            /** 事件位置不变，仅修改时间戳为当前时间 */
            @JvmStatic
            fun newFrom(g: GestureData): GestureData {
                return GestureData(g.at, SystemClock.uptimeMillis())
            }

            @JvmStatic
            fun from(e: MotionEvent): GestureData {
                return GestureData(e.x, e.y, e.eventTime)
            }
        }
    }

    class MovingGestureData(g: GestureData, @JvmField val motion: Motion) :
        GestureData(g.at, g.timestamp) {

        override fun toString(): String {
            return "{motion=" + this.motion + '}'
        }
    }

    class FlippingGestureData(g: GestureData, @JvmField val motion: Motion) :
        GestureData(g.at, g.timestamp) {

        override fun toString(): String {
            return "{motion=" + this.motion + '}'
        }
    }

    open class TickGestureData(g: GestureData, @JvmField val tick: Int) :
        GestureData(g.at, g.timestamp) {

        override fun toString(): String {
            return "{tick=" + this.tick + '}'
        }
    }

    class LongPressTickGestureData(
        g: GestureData, tick: Int, @JvmField val duration: Long
    ) : TickGestureData(g, tick) {

        companion object {
            /** 事件位置、tick、duration 不变，仅修改时间戳为当前时间 */
            @JvmStatic
            fun newFrom(g: LongPressTickGestureData): LongPressTickGestureData {
                return LongPressTickGestureData(GestureData.newFrom(g), g.tick, g.duration)
            }
        }
    }

    class SingleTapGestureData(g: GestureData, tick: Int) : TickGestureData(g, tick)

    private class LongPressHandler(private val detector: ViewGestureDetector) :
        Handler(Looper.getMainLooper()) {

        companion object {
            const val MSG_LONG_PRESS = 1
            const val MSG_LONG_PRESS_TICK = 2
        }

        fun stop() {
            removeMessages(MSG_LONG_PRESS_TICK)
            removeMessages(MSG_LONG_PRESS)
        }

        override fun handleMessage(msg: Message) {
            when (msg.what) {
                MSG_LONG_PRESS -> this.detector.onLongPressStart(msg.obj as GestureData)
                MSG_LONG_PRESS_TICK -> this.detector.onLongPressTick(
                    msg.obj as LongPressTickGestureData
                )
            }
        }
    }

    companion object {
        /** 确定长按的超时时间 */
        private const val LONG_PRESS_TIMEOUT_MILLS: Long = 200
        /** 确定长按 tick 的超时时间 */
        private const val LONG_PRESS_TICK_TIMEOUT_MILLS: Long = 100
        /** 确定双击的超时时间 */
        private const val DOUBLE_TAP_TIMEOUT_MILLS: Long = 300
        /** 确定滑动的超时时间 */
        private const val FLIPPING_TIMEOUT_MILLS: Long = 400
    }
}