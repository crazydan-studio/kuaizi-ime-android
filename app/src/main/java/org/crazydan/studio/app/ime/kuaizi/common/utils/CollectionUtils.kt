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

import java.util.Objects
import java.util.function.Supplier

/**
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-07-26
 */
object CollectionUtils {

    @JvmStatic
    fun <T> contains(array: Array<T>?, el: T?): Boolean {
        if (array == null || el == null) {
            return false
        }

        for (t in array) {
            if (Objects.equals(t, el)) {
                return true
            }
        }
        return false
    }

    @JvmStatic
    fun <T> isEmpty(c: Array<T>?): Boolean {
        return c == null || c.isEmpty()
    }

    @JvmStatic
    fun <T> isEmpty(c: Collection<T>?): Boolean {
        return c == null || c.isEmpty()
    }

    @JvmStatic
    fun <T> first(c: Collection<T>?): T? {
        return if (isEmpty(c)) null else c?.iterator()?.next()
    }

    @JvmStatic
    fun <T> last(c: Collection<T>?): T? {
        return if (isEmpty(c)) {
            null
        } else if (c!!.size == 1) {
            first(c)
        } else {
            c.stream().reduce { _, next -> next }.orElse(null)
        }
    }

    /** 通过 对象引用 是否相等确定指定元素在列表中的位置 */
    @JvmStatic
    fun <T> indexOfRef(list: List<T>, element: T?): Int {
        return indexOfRef(list, element, 0)
    }

    /** 通过 对象引用 是否相等确定指定元素在列表中的位置 */
    @JvmStatic
    fun <T> indexOfRef(list: List<T>, element: T?, fromIndex: Int): Int {
        for (i in fromIndex until list.size) {
            if (list[i] === element) {
                return i
            }
        }
        return -1
    }

    /** 返回的为新建的 List 实例，可直接做元素增删 */
    @JvmStatic
    fun <T> subList(list: List<T>, start: Int, end: Int): List<T> {
        if (start < 0 || end < 0 || start >= list.size || start >= end) {
            return ArrayList()
        }
        return ArrayList(list.subList(start, Math.min(end, list.size)))
    }

    /**
     * 向列表填充指定元素直到满足指定大小
     *
     * @return 填充后的原始列表
     */
    @JvmStatic
    fun <E, T : MutableCollection<E>> fillToSize(c: T, e: E, untilSize: Int): T {
        val size = c.size

        if (size < untilSize) {
            for (i in size until untilSize) {
                c.add(e)
            }
        }
        return c
    }

    /**
     * 从 <code>source</code> 向 <code>target</code> 补充元素，
     * 直到元素数量小于或等于 <code>top</code> 数
     * <p/>
     * 直接修改 <code>target</code>，且返回值也为该参数本身
     */
    @JvmStatic
    fun <T> topPatch(target: MutableList<T>, top: Int, supplier: Supplier<Collection<T>>): List<T> {
        if (top == 0) {
            target.clear()
            return target
        }

        var lostCount = top - target.size
        if (lostCount > 0) {
            val it = supplier.get().iterator()
            while (it.hasNext() && lostCount > 0) {
                val e = it.next()
                if (target.contains(e)) {
                    continue
                }

                target.add(e)
                lostCount--
            }
        } else if (lostCount < 0) {
            val it = target.iterator()
            val total = target.size
            var i = 0
            while (i < total && it.hasNext()) {
                it.next()

                if (i >= top) {
                    it.remove()
                }
                i++
            }
            return target
        }
        return target
    }
}