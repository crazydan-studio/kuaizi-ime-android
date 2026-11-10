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

package org.crazydan.studio.app.ime.kuaizi.common.widget.recycler

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import java.util.Objects

/**
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-07-07
 */
abstract class RecyclerViewAdapter<I, H : RecyclerView.ViewHolder> protected constructor(
    private val itemUpdatePolicy: ItemUpdatePolicy,
) : RecyclerView.Adapter<H>() {
    @JvmField
    protected var items: MutableList<I> = ArrayList()

    // =================== Start: 数据绑定 ==================

    /**
     * 更新数据项列表
     *
     * @return 更新前的数据项列表
     */
    open fun updateItems(newItems: MutableList<I>?): MutableList<I> {
        val oldItems = this.items
        @Suppress("UNCHECKED_CAST")
        this.items = (newItems ?: ArrayList()) as MutableList<I>

        when (this.itemUpdatePolicy) {
            ItemUpdatePolicy.full -> {
                updateItemsByFull(oldItems, newItems)
            }
            ItemUpdatePolicy.differ -> {
                updateItemsByDiffer(oldItems, newItems)
            }
            ItemUpdatePolicy.manual -> {
                // 以重载接口方式实现
            }
        }
        return oldItems
    }

    override fun getItemCount(): Int {
        return this.items.size
    }

    /** 根据 [RecyclerView.ViewHolder] 获取与其绑定的数据项 */
    fun getItem(holder: RecyclerView.ViewHolder?): I? {
        val position = if (holder != null) holder.adapterPosition else -1

        return getItem(position)
    }

    /** 获取指定位置的数据项 */
    fun getItem(position: Int): I? {
        return if (position < 0 || position >= this.items.size) null else this.items[position]
    }

    /** 在指定位置新增数据项 */
    fun addItem(position: Int, item: I) {
        this.items.add(position, item)
        notifyItemInserted(position)
    }

    /** 在指定位置更新数据项 */
    fun updateItem(position: Int, item: I) {
        this.items[position] = item
        notifyItemChanged(position)
    }

    /** 删除指定位置的数据项 */
    open fun removeItems(positions: MutableList<Int>) {
        // 从高位向低位做删除，以确保待删除数据的位置不变
        positions.stream().sorted { a, b -> b - a }.forEach { position ->
            this.items.removeAt(position)
            notifyItemRemoved(position)
        }
    }

    /** 清空数据项 */
    open fun clearItems() {
        updateItems(null)
    }

    /** 根据新旧列表更新差异数据项 */
    protected open fun updateItemsByDiffer(oldItems: List<I>?, newItems: List<I>?) {
        updateItemsByComparator(oldItems, newItems) { o, n ->
            if (o is Comparable<*> && n is Comparable<*>) {
                @Suppress("UNCHECKED_CAST")
                return@updateItemsByComparator (o as Comparable<I>).compareTo(n)
            }
            if (Objects.equals(o, n)) 0 else -1
        }
    }

    /** 根据新旧列表更新全部数据项 */
    protected open fun updateItemsByFull(oldItems: List<I>?, newItems: List<I>?) {
        updateItemsByComparator(oldItems, newItems) { _, _ -> -1 }
    }

    /** 根据新旧列表更新数据项：指定差异判定函数 */
    private fun updateItemsByComparator(
        oldItems: List<I>?, newItems: List<I>?, comparator: Comparator<I>
    ) {
        val oldItemsSize = oldItems?.size ?: 0
        val newItemsSize = newItems?.size ?: 0

        if (oldItemsSize > newItemsSize) {
            // 从尾部向头部做删除，以确保待删除数据的位置不变
            for (i in oldItemsSize - 1 downTo newItemsSize) {
                notifyItemRemoved(i)
            }
        } else if (oldItemsSize < newItemsSize) {
            for (i in oldItemsSize until newItemsSize) {
                notifyItemInserted(i)
            }
        }

        val size = Math.min(oldItemsSize, newItemsSize)
        for (i in 0 until size) {
            val oldItem = oldItems!![i]
            val newItem = newItems!![i]

            if (comparator.compare(oldItem, newItem) != 0) {
                notifyItemChanged(i)
            }
        }
    }

    // =================== End: 数据绑定 ==================

    // =================== Start: 视图相关 ==================

    /** 数据项更新策略 */
    protected enum class ItemUpdatePolicy {
        /** 全量更新 */
        full,
        /** 差异更新 */
        differ,
        /** 自行确定 */
        manual,
    }

    companion object {

        @JvmStatic
        protected fun inflateItemView(parent: ViewGroup, itemViewResId: Int): View {
            return inflateItemView(parent.context, parent, itemViewResId)
        }

        @JvmStatic
        protected fun inflateItemView(context: Context, parent: ViewGroup, itemViewResId: Int): View {
            return LayoutInflater.from(context).inflate(itemViewResId, parent, false)
        }
    }

    // =================== End: 视图相关 ==================
}