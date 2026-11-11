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

package org.crazydan.studio.app.ime.kuaizi.core.keyboard.state

import org.crazydan.studio.app.ime.kuaizi.core.input.CharInput
import org.crazydan.studio.app.ime.kuaizi.core.keyboard.State

/**
 * 分页状态数据
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-08-28
 */
abstract class PagingStateData<T> protected constructor(
    /** 分页数据所针对的输入 */
    @JvmField val input: CharInput,
    /** 分页大小 */
    private val pageSize: Int,
) : State.Data {
    /** 分页开始序号 */
    private var pageStart: Int = 0

    /** 获取用于分页的全量数据 */
    abstract fun getPagingData(): List<T>

    /** 获取用于分页的数据总量 */
    fun getPagingDataSize(): Int {
        return getPagingData().size
    }

    /** 获取分页大小：单页的数据量 */
    fun getPageSize(): Int {
        return this.pageSize
    }

    /** 获取当前分页的数据起始序号 */
    fun getPageStart(): Int {
        correctPageStart()

        return this.pageStart
    }

    fun resetPageStart() {
        this.pageStart = 0
    }

    /**
     * 下一页
     *
     * @return 若有翻页，则返回 <code>true</code>
     */
    fun nextPage(): Boolean {
        val total = getPagingDataSize()
        var start = this.pageStart + getPageSize()

        if (start >= total) {
            // 进行轮播
            start = 0
        }
        return updatePageStart(start)
    }

    /**
     * 上一页
     *
     * @return 若有翻页，则返回 <code>true</code>
     */
    fun prevPage(): Boolean {
        val pageSize = getPageSize()
        var start = this.pageStart - pageSize

        if (start < 0) {
            start = getLastPageStart()
        }
        return updatePageStart(start)
    }

    /** 纠正分页起始序号 */
    private fun correctPageStart() {
        val total = getPagingDataSize()
        var start = this.pageStart

        // 若起始序号超过数据总量，则回到最后一页
        if (start >= total) {
            start = getLastPageStart()
        }
        updatePageStart(start)
    }

    private fun updatePageStart(start: Int): Boolean {
        if (this.pageStart != start) {
            this.pageStart = start
            return true
        }
        return false
    }

    private fun getLastPageStart(): Int {
        val total = getPagingDataSize()
        val pageSize = getPageSize()

        val left = total % pageSize
        return if (left > 0) {
            total - left
        } else {
            // Note：total 可能为 0
            Math.max(0, total - pageSize)
        }
    }
}