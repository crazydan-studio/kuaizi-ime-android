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
import android.util.AttributeSet
import android.view.View
import androidx.annotation.NonNull
import androidx.annotation.Nullable
import java.util.Objects

/**
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2024-12-29
 */
abstract class RecyclerView<A : RecyclerViewAdapter<I, *>, I>(
    @NonNull context: Context,
    @Nullable attrs: AttributeSet?,
) : androidx.recyclerview.widget.RecyclerView(context, attrs) {

    init {
        val adapter = createAdapter()
        setAdapter(adapter)

        val layoutManager = createLayoutManager(context)
        setLayoutManager(layoutManager)
    }

    /** 创建 [RecyclerViewAdapter] */
    protected abstract fun createAdapter(): A

    /** 创建 [LayoutManager] */
    protected abstract fun createLayoutManager(context: Context): LayoutManager

    /**
     * 在 [RecyclerViewGestureDetector] 中用于检查视图更新前后的
     * [RecyclerViewAdapter] 数据项是否相同
     * <p/>
     * 默认通过 [Objects.equals] 判断，且两个数据项均不为 null
     * <p/>
     * 仅在启用了 [RecyclerViewGestureDetector] 的情况下才需要重载该接口
     */
    protected open fun isSameAdapterItem(item1: I?, item2: I?): Boolean {
        return Objects.equals(item1, item2)
    }

    internal fun isSameAdapterItemForDetection(item1: I?, item2: I?): Boolean {
        return isSameAdapterItem(item1, item2)
    }

    @Suppress("UNCHECKED_CAST")
    override fun getAdapter(): A {
        return super.getAdapter() as A
    }

    override fun getLayoutManager(): LayoutManager {
        return super.getLayoutManager()!!
    }

    /** 获取与指定视图绑定的 [RecyclerViewAdapter] 数据项 */
    fun getAdapterItem(view: View?): I? {
        if (view == null) {
            return null
        }

        val holder = getChildViewHolder(view) as RecyclerViewHolder

        return getAdapterItem(holder)
    }

    /** 获取与指定 [RecyclerViewHolder] 绑定的 [RecyclerViewAdapter] 数据项 */
    @Suppress("UNCHECKED_CAST")
    fun getAdapterItem(holder: ViewHolder?): I? {
        val adapter = getAdapter()

        return adapter.getItem(holder) as I?
    }

    /** 查找与指定坐标下的视图所绑定的 [RecyclerViewAdapter] 数据项 */
    fun findAdapterItemUnder(x: Float, y: Float): I? {
        val view = findChildViewUnder(x, y)
        return getAdapterItem(view)
    }

    /** 查找与指定坐标下的视图所绑定的 [RecyclerViewAdapter] */
    @Suppress("UNCHECKED_CAST")
    fun <V : RecyclerViewHolder> findViewHolderUnder(x: Float, y: Float): V? {
        val view = findChildViewUnder(x, y)
        return if (view != null) getChildViewHolder(view) as V else null
    }
}