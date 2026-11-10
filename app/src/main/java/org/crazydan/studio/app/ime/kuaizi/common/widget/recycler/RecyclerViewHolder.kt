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

import android.animation.ArgbEvaluator
import android.animation.ObjectAnimator
import android.content.Context
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.annotation.NonNull
import org.crazydan.studio.app.ime.kuaizi.common.utils.ScreenUtils
import org.crazydan.studio.app.ime.kuaizi.common.utils.ThemeUtils
import org.crazydan.studio.app.ime.kuaizi.common.utils.ViewUtils
import java.util.function.Consumer

/**
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-07-07
 */
abstract class RecyclerViewHolder(@NonNull itemView: View) :
    androidx.recyclerview.widget.RecyclerView.ViewHolder(itemView) {

    fun getContext(): Context {
        return this.itemView.context
    }

    fun isHidden(): Boolean {
        return this.itemView.visibility == View.GONE
    }

    open fun disable() {
        setAlpha(0.4f)
    }

    open fun enable() {
        setAlpha(1.0f)
    }

    fun setTextColorByAttrId(view: TextView, attrId: Int?) {
        if (attrId != null) {
            val color = getColorByAttrId(attrId)
            view.setTextColor(color)
        }
    }

    fun setTextSizeByDimenId(view: TextView, dimenId: Int?) {
        if (dimenId != null) {
            val textSize = ScreenUtils.pxFromDimension(getContext(), dimenId)
            view.setTextSize(TypedValue.COMPLEX_UNIT_PX, textSize)
        }
    }

    fun setBackgroundColorByAttrId(view: View, attrId: Int?) {
        if (attrId != null) {
            val color = getColorByAttrId(attrId)
            view.setBackgroundColor(color)
        }
    }

    fun getColorByAttrId(attrId: Int): Int {
        return ThemeUtils.getColorByAttrId(getContext(), attrId)
    }

    fun getStringByAttrId(attrId: Int): String {
        return ThemeUtils.getStringByAttrId(getContext(), attrId)
    }

    open fun touchDown() {
        setScale(0.9f)
        disable()
    }

    open fun touchUp() {
        enable()
        setScale(1.0f)
    }

    fun setAlpha(alpha: Float) {
        // Note: RecyclerView 在显示子项目时，
        // 会通过 DefaultItemAnimator 动画将 this.itemView 的透明度设置为 1，
        // 故而，只能对 this.itemView 中的全部子视图修改透明度，从而实现对其的启用/禁用效果
        // https://stackoverflow.com/questions/8395168/android-get-children-inside-a-view
        val itemViewGroup = this.itemView as ViewGroup
        for (i in 0 until itemViewGroup.childCount) {
            val child = itemViewGroup.getChildAt(i)
            child.alpha = alpha
        }
    }

    fun setScale(scale: Float) {
        setScale(this.itemView, scale)
    }

    /** 背景色渐隐/显动画 */
    fun fadeBackgroundColor(view: View, fromAttrId: Int, toAttrId: Int) {
        val fromColor = getColorByAttrId(fromAttrId)
        val toColor = getColorByAttrId(toAttrId)

        if (ViewUtils.getBackgroundColor(view) == toColor) {
            return
        }

        // https://stackoverflow.com/questions/5200811/in-android-how-do-i-smoothly-fade-the-background-from-one-color-to-another-ho#answer-14282231
        val fade = ObjectAnimator.ofObject(view, "backgroundColor", ArgbEvaluator(), fromColor, toColor)
        fade.duration = 500
        fade.start()
    }

    /**
     * 在指定的视图就绪时，执行指定的函数
     * <p/>
     * [androidx.recyclerview.widget.RecyclerView] 的元素在做数据绑定时，其内部的子视图可能为 null，因此，需在子视图不为 null 时，再对其做相关操作
     */
    protected fun <V : View> whenViewReady(view: V?, consumer: Consumer<V>) {
        if (view != null) {
            consumer.accept(view)
        }
    }

    companion object {
        @JvmStatic
        fun setScale(view: View, scale: Float) {
            view.scaleX = scale
            view.scaleY = scale
        }
    }
}