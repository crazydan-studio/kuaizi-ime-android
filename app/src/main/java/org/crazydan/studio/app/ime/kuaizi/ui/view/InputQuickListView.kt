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
import androidx.annotation.NonNull
import androidx.annotation.Nullable
import org.crazydan.studio.app.ime.kuaizi.common.utils.ObjectUtils
import org.crazydan.studio.app.ime.kuaizi.common.widget.ViewGestureDetector
import org.crazydan.studio.app.ime.kuaizi.common.widget.recycler.RecyclerView
import org.crazydan.studio.app.ime.kuaizi.common.widget.recycler.RecyclerViewGestureDetector
import org.crazydan.studio.app.ime.kuaizi.common.widget.recycler.RecyclerViewHolder
import org.crazydan.studio.app.ime.kuaizi.common.widget.recycler.RecyclerViewLinearLayoutManager
import org.crazydan.studio.app.ime.kuaizi.core.input.InputClip
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserInputMsg
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserInputMsgListener
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserInputMsgType.SingleTap_InputClip
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserInputMsgType.SingleTap_InputCompletion
import org.crazydan.studio.app.ime.kuaizi.core.msg.user.UserInputClipMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.user.UserInputCompletionMsgData
import org.crazydan.studio.app.ime.kuaizi.ui.view.input.InputQuickListViewAdapter
import org.crazydan.studio.app.ime.kuaizi.ui.view.input.quick.InputQuickViewData

class InputQuickListView(
    @NonNull context: Context,
    @Nullable attrs: AttributeSet?,
) : RecyclerView<InputQuickListViewAdapter, InputQuickViewData>(context, attrs),
    ViewGestureDetector.Listener {

    private var listener: UserInputMsgListener? = null

    init {
        val gesture = RecyclerViewGestureDetector<InputQuickViewData>(context, this)
        gesture.addListener(this)
    }

    override fun createAdapter(): InputQuickListViewAdapter {
        return InputQuickListViewAdapter()
    }

    override fun createLayoutManager(context: Context): LayoutManager {
        return RecyclerViewLinearLayoutManager(context)
    }

    // =============================== Start: 消息处理 ===================================

    fun setListener(listener: UserInputMsgListener) {
        this.listener = listener
    }

    /** 向上传递 [UserInputMsg] 消息 */
    override fun onGesture(type: ViewGestureDetector.GestureType, data: ViewGestureDetector.GestureData) {
        if (type != ViewGestureDetector.GestureType.SingleTap) {
            return
        }

        val holder = findViewHolderUnder<RecyclerViewHolder>(data.at.x, data.at.y)
        if (holder == null) {
            return
        }

        val position = holder.adapterPosition
        val item = getAdapter().getItem(position)

        var msg: UserInputMsg? = null
        when (item!!.type) {
            InputQuickViewData.Type.input_completion -> {
                val msgData = UserInputCompletionMsgData(position)
                msg = UserInputMsg.build { b -> b.type(SingleTap_InputCompletion).data(msgData) }
            }
            InputQuickViewData.Type.input_clip -> {
                val msgData = UserInputClipMsgData(position, item.data as InputClip)
                msg = UserInputMsg.build { b -> b.type(SingleTap_InputClip).data(msgData) }
            }
            else -> {}
        }

        ObjectUtils.invokeWhenNonNull(msg) { m -> this.listener!!.onMsg(m) }
    }

    // =============================== End: 消息处理 ===================================

    fun update(dataList: List<*>?) {
        val newItems = InputQuickViewData.from(dataList)
        val oldItems = getAdapter().updateItems(newItems.toMutableList())

        // 在发生变化时复位滚动位置
        if (newItems != oldItems) {
            layoutManager.scrollToPosition(0)
        }
    }

    override fun setLayoutDirection(layoutDirection: Int) {
        super.setLayoutDirection(layoutDirection)

        // Note: 触发布局方向的切换动画
        if (getAdapter().itemCount > 0) {
            getAdapter().notifyItemChanged(0)
        }
    }
}
