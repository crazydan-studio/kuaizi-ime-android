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
import android.widget.LinearLayout
import androidx.annotation.NonNull
import androidx.annotation.Nullable
import androidx.recyclerview.widget.LinearLayoutManager
import org.crazydan.studio.app.ime.kuaizi.R
import org.crazydan.studio.app.ime.kuaizi.common.log.Logger
import org.crazydan.studio.app.ime.kuaizi.common.utils.ThemeUtils

/**
 * 轮播指示器
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-09-20
 */
class RecyclerPageIndicatorView(
    @NonNull context: Context,
    @Nullable attrs: AttributeSet?,
) : LinearLayout(context, attrs) {
    protected val log: Logger = Logger.getLogger(javaClass)

    /** 指示器的大小（dp） */
    private var dotSize: Int = 0
    /** 指示器间距（dp） */
    private var dotSpacing: Int = 0

    private var activeDot: Int = 0

    init {
        ThemeUtils.applyStyledAttrs(context, attrs, R.styleable.RecyclerPageIndicatorView) { typedArray ->
            val size = typedArray.getDimensionPixelSize(R.styleable.RecyclerPageIndicatorView_dot_size, 0)
            val spacing = typedArray.getDimensionPixelSize(R.styleable.RecyclerPageIndicatorView_dot_spacing, 0)

            setDotSize(size)
            setDotSpacing(spacing)
        }
    }

    fun setDotSize(dotSize: Int) {
        this.dotSize = dotSize
    }

    fun setDotSpacing(dotSpacing: Int) {
        this.dotSpacing = dotSpacing
    }

    fun attachTo(view: RecyclerPageView<*, *>) {
        this.activeDot = 0

        view.addOnScrollListener(RecyclerOnScrollListener())

        createDots(view)
    }

    private fun createDots(view: RecyclerPageView<*, *>) {
        val adapter = view.adapter
        assert(adapter != null)

        val updateDots = Runnable {
            createDots(view, adapter.itemCount)
            activateDot(view)
        }

        adapter.registerAdapterDataObserver(object : DefaultAdapterDataObserver() {
            override fun onChanged() {
                updateDots.run()
            }
        })

        updateDots.run()
    }

    /** 重建锚点 */
    private fun createDots(recycler: RecyclerPageView<*, *>, count: Int) {
        // 清空重建，以避免视图复用造成定位不准的问题
        removeAllViews()

        val size = this.dotSize
        if (size <= 0 || count <= 0) {
            return
        }

        for (i in 0 until count) {
            val view = createDot(recycler, i, i == this.activeDot)
            addView(view)
        }
    }

    private fun activateDot(view: RecyclerPageView<*, *>) {
        val position = view.activePagePosition
        activateDot(position)
    }

    private fun activateDot(position: Int) {
        if (this.activeDot == position || position < 0) {
            return
        }

        val oldActive = getChildAt(this.activeDot)
        oldActive?.setBackgroundResource(R.drawable.bg_dot_hole)

        val newActive = getChildAt(position) ?: return

        this.activeDot = position
        newActive.setBackgroundResource(R.drawable.bg_dot_full)
    }

    private fun createDot(view: RecyclerPageView<*, *>, position: Int, active: Boolean): View {
        val size = this.dotSize
        val spacing = this.dotSpacing

        // https://github.com/shichaohui/PageRecyelerViewDemo/blob/master/src/main/java/com/example/sch/myapplication/PageIndicatorView.java#L62
        val params = LayoutParams(size, size)
        params.setMargins(spacing, 0, spacing, 0)

        val dotView = View(context)
        dotView.setBackgroundResource(if (active) R.drawable.bg_dot_full else R.drawable.bg_dot_hole)
        dotView.layoutParams = params

        dotView.setOnClickListener { _ -> view.activatePage(position) }

        return dotView
    }

    private inner class RecyclerOnScrollListener : androidx.recyclerview.widget.RecyclerView.OnScrollListener() {
        private var dragging: Boolean = false

        override fun onScrollStateChanged(recyclerView: androidx.recyclerview.widget.RecyclerView, newState: Int) {
            if (newState == androidx.recyclerview.widget.RecyclerView.SCROLL_STATE_DRAGGING) {
                this.dragging = true
            } else if (newState == androidx.recyclerview.widget.RecyclerView.SCROLL_STATE_IDLE) {
                this.dragging = false
            }
        }

        /** 该接口在滚动过程中将被实时调用 */
        override fun onScrolled(recyclerView: androidx.recyclerview.widget.RecyclerView, dx: Int, dy: Int) {
            val layout = recyclerView.layoutManager as LinearLayoutManager

            // Note: 若是拖动，则需要以最终可见页为准，若是滚动，则以正在切换的页为准
            val position = if (this.dragging) {
                layout.findFirstCompletelyVisibleItemPosition()
            } else {
                layout.findFirstVisibleItemPosition()
            }

            // 激活滚动过程中切换的页的指示器
            activateDot(position)
        }
    }

    /** 确保监听函数均最终调用 [DefaultAdapterDataObserver.onChanged]，从而减少重载的接口数 */
    private abstract class DefaultAdapterDataObserver : androidx.recyclerview.widget.RecyclerView.AdapterDataObserver() {

        override fun onItemRangeChanged(positionStart: Int, itemCount: Int) {
            onChanged()
        }

        override fun onItemRangeChanged(positionStart: Int, itemCount: Int, payload: Any?) {
            onChanged()
        }

        override fun onItemRangeInserted(positionStart: Int, itemCount: Int) {
            onChanged()
        }

        override fun onItemRangeRemoved(positionStart: Int, itemCount: Int) {
            onChanged()
        }

        override fun onItemRangeMoved(fromPosition: Int, toPosition: Int, itemCount: Int) {
            onChanged()
        }
    }
}