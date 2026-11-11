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

package org.crazydan.studio.app.ime.kuaizi.ui.view

import android.content.Context
import android.util.AttributeSet
import android.view.View
import androidx.annotation.NonNull
import androidx.annotation.Nullable
import org.crazydan.studio.app.ime.kuaizi.R
import org.crazydan.studio.app.ime.kuaizi.common.log.Logger
import org.crazydan.studio.app.ime.kuaizi.common.utils.ScreenUtils
import org.crazydan.studio.app.ime.kuaizi.common.widget.recycler.RecyclerView
import org.crazydan.studio.app.ime.kuaizi.core.Key
import org.crazydan.studio.app.ime.kuaizi.core.key.XPadKey
import org.crazydan.studio.app.ime.kuaizi.ui.view.key.KeyViewHolder
import org.crazydan.studio.app.ime.kuaizi.ui.view.key.KeyboardViewAdapter
import org.crazydan.studio.app.ime.kuaizi.ui.view.key.KeyboardViewLayoutManager
import org.crazydan.studio.app.ime.kuaizi.ui.view.key.XPadKeyViewHolder
import org.hexworks.mixite.core.api.HexagonOrientation
import java.util.Objects

abstract class KeyboardViewBase(
    @NonNull context: Context,
    @Nullable attrs: AttributeSet?,
) : RecyclerView<KeyboardViewAdapter, Key>(context, attrs) {

    @JvmField
    protected val log: Logger = Logger.getLogger(javaClass)

    private val gridMaxPaddingRight: Float
    private val gridItemMinRadius: Float
    private val gridItemSpacing: Float

    private var gridItemOrientation: HexagonOrientation = HexagonOrientation.POINTY_TOP

    init {
        this.gridMaxPaddingRight = ScreenUtils.pxFromDimension(context, R.dimen.keyboard_right_spacing)
        this.gridItemMinRadius = ScreenUtils.pxFromDimension(context, R.dimen.key_view_bg_min_radius)
        this.gridItemSpacing = ScreenUtils.pxFromDimension(context, R.dimen.key_view_spacing)
    }

    override fun createAdapter(): KeyboardViewAdapter {
        return KeyboardViewAdapter()
    }

    override fun createLayoutManager(context: Context): LayoutManager {
        return KeyboardViewLayoutManager()
    }

    fun setGridItemOrientation(gridItemOrientation: HexagonOrientation) {
        this.gridItemOrientation = gridItemOrientation
    }

    /** 更新视图 */
    protected fun update(keys: Array<Array<Key?>>, isLeftHandMode: Boolean) {
        val columns = keys[0].size
        val rows = keys.size

        update(keys, columns, rows, isLeftHandMode)
    }

    /** 更新视图 */
    open fun update(keys: Array<Array<Key?>>, columns: Int, rows: Int, isLeftHandMode: Boolean) {
        val oldXPadKey = getAdapter().getXPadKey()
        // Note: 可能会切换到表情、符号等非 XPad 输入面板上，此时，XPad 是不可用的
        val newXPadKey = getXPadKeyFrom(keys)
        val xPadEnabled = newXPadKey != null
        val orientation = if (xPadEnabled) HexagonOrientation.FLAT_TOP else this.gridItemOrientation

        val layoutManager = layoutManager as KeyboardViewLayoutManager
        layoutManager.setReversed(isLeftHandMode)
        layoutManager.enableXPad(xPadEnabled)
        layoutManager.setGridItemOrientation(orientation)
        layoutManager.configGrid(columns, rows, this.gridItemMinRadius, this.gridItemSpacing, this.gridMaxPaddingRight)

        // Note: XPadKey 将根据其 #compareTo 接口的返回值确定是否重建视图，
        // 而该值始终返回 0，即，保持其视图不变
        getAdapter().updateItems(keys, orientation)

        // Note：若 XPadKey 发生了变化，则手动更新 XPad 视图的内部
        if (xPadEnabled && !Objects.equals(oldXPadKey, newXPadKey)) {
            val holder = getXPadKeyViewHolder(newXPadKey!!)
            holder?.bind(newXPadKey)
        }
    }

    fun getBottomSpacing(): Float {
        val layoutManager = layoutManager as KeyboardViewLayoutManager
        return layoutManager.getGridBottomPadding()
    }

    fun updateGridBottomReservedHeight(height: Float) {
        val layoutManager = layoutManager as KeyboardViewLayoutManager

        val oldHeight = layoutManager.getGridBottomReservedHeight()
        if (oldHeight != height) {
            layoutManager.setGridBottomReservedHeight(height)
            // 更新布局以显示实时效果
            requestLayout()
        }
    }

    /** Note: 若只是 [XPadKey] 内部的按键布局变化，则 [XPadKeyViewHolder] 将不会被重建 */
    fun getXPadKeyViewHolder(): XPadKeyViewHolder? {
        val xPadKey = getAdapter().getXPadKey()
        return getXPadKeyViewHolder(xPadKey)
    }

    private fun getXPadKeyViewHolder(xPadKey: XPadKey?): XPadKeyViewHolder? {
        val view = getItemViewByKey(xPadKey)
        // Note: 视图更新与数据绑定不是同步的，在不同键盘发生切换时，
        // 获取的视图类型与预期的会不一致，所以，需要对其做类型检查
        val holder = getVisibleKeyViewHolder(view)

        return if (holder is XPadKeyViewHolder) holder else null
    }

    /** 找到指定坐标下可见的 [KeyViewHolder] */
    fun findVisibleKeyViewHolderUnderLoose(x: Float, y: Float): KeyViewHolder<*>? {
        val layoutManager = layoutManager as KeyboardViewLayoutManager
        val child = layoutManager.findChildViewUnderLoose(x, y)

        return getVisibleKeyViewHolder(child)
    }

    private fun getVisibleKeyViewHolder(view: View?): KeyViewHolder<*>? {
        val holder = if (view != null) getChildViewHolder(view) as KeyViewHolder<*> else null

        return if (holder != null && !holder.isHidden()) holder else null
    }

    fun getItemViewByKey(key: Key?): View? {
        if (key == null) {
            return null
        }

        val layoutManager = layoutManager

        val total = layoutManager.childCount
        for (i in 0 until total) {
            val view = layoutManager.getChildAt(i)
            val holder = getVisibleKeyViewHolder(view)

            val viewKey = getAdapterItem(holder)
            if (Objects.equals(viewKey, key)) {
                return view
            }
        }
        return null
    }

    protected fun getXPadKeyFrom(keys: Array<Array<Key?>>): XPadKey? {
        for (key in keys) {
            for (k in key) {
                if (k is XPadKey) {
                    return k
                }
            }
        }
        return null
    }
}
