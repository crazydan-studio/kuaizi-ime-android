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
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import androidx.annotation.NonNull

/**
 * 绘制滑屏轨迹
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-10-27
 */
open class ViewGestureTrailer : ViewGestureDetector.Listener {
    private val trailPath: Path = Path()
    private val trailPaint: Paint = Paint()
    private val trailPathPos: FloatArray = FloatArray(2)
    private val trailPathMeasure: PathMeasure = PathMeasure()

    private var disabled: Boolean = false
    private var started: Boolean = false

    val isDisabled: Boolean
        get() = this.disabled

    fun setDisabled(disabled: Boolean) {
        this.disabled = disabled
    }

    fun setColor(color: Int) {
        this.trailPaint.color = color
    }

    fun draw(@NonNull canvas: Canvas) {
        if (this.disabled || !this.started) {
            return
        }

        // https://github.com/8VIM/8VIM/blob/master/8vim/src/main/java/inc/flide/vim8/views/mainkeyboard/XpadView.java#L407
        this.trailPathMeasure.setPath(this.trailPath, false)

        val pathLength = this.trailPathMeasure.length
        for (i in 1..TRAIL_STEPS.toInt()) {
            val distance = pathLength - i * TRAIL_STEP_DISTANCE
            if (distance < 0) {
                continue
            }

            val trailRadius = (TRAIL_MAX_RADIUS * (1 - i.toFloat() / TRAIL_STEPS)).toFloat()
            this.trailPathMeasure.getPosTan(distance, this.trailPathPos, null)

            val x = this.trailPathPos[0]
            val y = this.trailPathPos[1]

            canvas.drawCircle(x, y, trailRadius, this.trailPaint)
        }
    }

    override fun onGesture(type: ViewGestureDetector.GestureType, data: ViewGestureDetector.GestureData) {
        when (type) {
            ViewGestureDetector.GestureType.PressStart -> {
                start(data)
            }
            ViewGestureDetector.GestureType.MovingStart,
            ViewGestureDetector.GestureType.Moving -> {
                moving(data)
            }
            ViewGestureDetector.GestureType.MovingEnd,
            ViewGestureDetector.GestureType.PressEnd -> {
                stop()
            }
            else -> {}
        }
    }

    private fun start(gesture: ViewGestureDetector.GestureData) {
        this.started = true
        this.trailPath.reset()

        this.trailPath.moveTo(gesture.at.x, gesture.at.y)
    }

    private fun moving(gesture: ViewGestureDetector.GestureData) {
        if (!this.started) {
            return
        }

        this.trailPath.lineTo(gesture.at.x, gesture.at.y)
    }

    private fun stop() {
        this.started = false
        this.trailPath.reset()
    }

    companion object {
        private const val TRAIL_STEPS: Short = 100
        private const val TRAIL_STEP_DISTANCE: Byte = 5
        private const val TRAIL_MAX_RADIUS: Byte = 8
    }
}