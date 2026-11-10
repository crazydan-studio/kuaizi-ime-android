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

package org.crazydan.studio.app.ime.kuaizi.common

import java.util.Objects

/**
 * 坐标点（只读）
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2025-02-02
 */
class Point(
    @JvmField val x: Float,
    @JvmField val y: Float,
) {

    fun motion(to: Point): Motion {
        val dx = (to.x - this.x).toDouble()
        val dy = (to.y - this.y).toDouble()
        val distance = Math.hypot(dx, dy)
        val angle = Math.toDegrees(Math.acos(dx / distance))

        val direction: Motion.Direction
        // Note: 屏幕绘图坐标与空间坐标存在上下翻转关系
        //  ----- x
        //  |
        //  |
        //  y
        if (angle >= 45 && angle < 45 + 90) {
            direction = if (dy > 0) Motion.Direction.down else Motion.Direction.up
        } else if (angle >= 45 + 90 && angle <= 180) {
            direction = Motion.Direction.left
        } else {
            direction = Motion.Direction.right
        }

        return Motion(direction, distance.toInt().toFloat())
    }

    override fun equals(o: Any?): Boolean {
        if (this === o) {
            return true
        }
        if (o == null || javaClass != o.javaClass) {
            return false
        }

        val that = o as Point
        return java.lang.Float.compare(this.x, that.x) == 0 && java.lang.Float.compare(this.y, that.y) == 0
    }

    override fun hashCode(): Int {
        return Objects.hash(this.x, this.y)
    }

    override fun toString(): String {
        return "{x=" + this.x + ", y=" + this.y + '}'
    }
}