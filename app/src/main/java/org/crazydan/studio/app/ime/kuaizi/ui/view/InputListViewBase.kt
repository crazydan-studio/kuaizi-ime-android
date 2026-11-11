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
import android.graphics.Point
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup
import android.view.ViewParent
import androidx.annotation.Nullable
import org.crazydan.studio.app.ime.kuaizi.R
import org.crazydan.studio.app.ime.kuaizi.common.log.Logger
import org.crazydan.studio.app.ime.kuaizi.common.utils.ScreenUtils
import org.crazydan.studio.app.ime.kuaizi.common.utils.ViewUtils
import org.crazydan.studio.app.ime.kuaizi.common.widget.ViewGestureDetector
import org.crazydan.studio.app.ime.kuaizi.common.widget.recycler.RecyclerView
import org.crazydan.studio.app.ime.kuaizi.common.widget.recycler.RecyclerViewGestureDetector
import org.crazydan.studio.app.ime.kuaizi.common.widget.recycler.RecyclerViewLinearLayoutManager
import org.crazydan.studio.app.ime.kuaizi.core.InputFactory
import org.crazydan.studio.app.ime.kuaizi.core.input.InputViewData
import org.crazydan.studio.app.ime.kuaizi.core.input.MathExprInput
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsg
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgListener
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgType
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserInputMsg
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserInputMsgListener
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserInputMsgType.SingleTap_Input
import org.crazydan.studio.app.ime.kuaizi.core.msg.user.UserInputListInputMsgData
import org.crazydan.studio.app.ime.kuaizi.ui.view.input.InputListViewAdapter
import org.crazydan.studio.app.ime.kuaizi.ui.view.input.InputViewHolder

abstract class InputListViewBase(
    context: Context,
    @Nullable attrs: AttributeSet?,
) : RecyclerView<InputListViewAdapter, InputViewData>(context, attrs),
    ViewGestureDetector.Listener, InputMsgListener {

    @JvmField
    protected val log: Logger = Logger.getLogger(javaClass)

    private var positionInParent: Int = -1

    private var listener: UserInputMsgListener? = null

    init {
        // Note：取消动画以确保输入能够直接显隐，不做淡化
        setItemAnimator(null)

        val gesture = RecyclerViewGestureDetector<InputViewData>(context, this)
        gesture.addListener(this)
    }

    override fun createAdapter(): InputListViewAdapter {
        return InputListViewAdapter()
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

        val position = findInputPositionUnder(data.at.x, data.at.y)

        val msgData = UserInputListInputMsgData(this.positionInParent, position)
        val msg = UserInputMsg.build { b -> b.type(SingleTap_Input).data(msgData) }
        fire_UserInputMsg(msg)
    }

    /** 响应来自上层派发的 [InputMsg] 消息 */
    override fun onMsg(msg: InputMsg) {
        // Note: 作为与算术输入视图的公共逻辑，仅针对 Input_Choose_Done 的处理，其余消息各自单独处理
        when (msg.type) {
            InputMsgType.Input_Choose_Done -> {
                // 若首次选中算术表达式，则需保持滚动条不动。
                // 因为在算术表达式长度超出可见区域时，
                // 滚动条移动会造成算术表达式视图直接接收 ACTION_CANCEL
                // 事件而丢失 ACTION_UP 事件，从而不能触发单击消息并进而选中算术表达式中的目标输入。
                // 注：事件是从上层 InputList 传递到嵌套 InputList 的，
                // 所以，无法优先处理嵌套 InputList 的事件
                val needToLockScrolling = msg.data<org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgData>().input is MathExprInput

                this.log.debug("Update view for message %s with locking scrolling: %s") {
                    arrayOf<Any?>(msg.type, needToLockScrolling)
                }

                update(msg.inputFactory, needToLockScrolling)
            }
            else -> {}
        }
    }

    /** 发送 [UserInputMsg] 消息 */
    protected fun fire_UserInputMsg(msg: UserInputMsg) {
        if (this.listener != null) {
            this.listener!!.onMsg(msg)
            return
        }

        // Note: 被嵌套的视图不绑定监听器，需通过其上层视图转发
        var parent: ViewParent = this
        while (parent.parent != null) {
            parent = parent.parent
            if (parent is InputListViewBase) {
                parent.fire_UserInputMsg(msg)
                break
            }
        }
    }

    // =============================== End: 消息处理 ===================================

    // =============================== Start: 更新视图 ===================================

    /** 设置当前视图对应的输入在上层输入列表中的位置 */
    fun setPositionInParent(positionInParent: Int) {
        this.positionInParent = positionInParent
    }

    fun update(inputFactory: InputFactory?) {
        update(inputFactory, false)
    }

    fun update(inputFactory: InputFactory?, needToLockScrolling: Boolean) {
        if (inputFactory == null) {
            return
        }

        val dataList = inputFactory.getInputs()
        update(dataList, needToLockScrolling)
    }

    fun update(dataList: List<InputViewData>, needToLockScrolling: Boolean) {
        getAdapter().updateItems(dataList.toMutableList())

        if (!needToLockScrolling) {
            scrollToSelectedInput(dataList)
        }
    }

    // =============================== End: 更新视图 ===================================

    /** 滚动到选中输入的位置，确保其处于可见区域 */
    protected open fun scrollToSelectedInput(dataList: List<InputViewData>) {
        val selectedData = dataList.first { d -> d.hasPending }
        val view = getSelectedInputView(selectedData)

        var offset = 0
        if (view != null) {
            val parentLocation = ViewUtils.getLocationOnScreen(this)
            val parentWidth = measuredWidth
            val parentPadding = paddingLeft + paddingRight
            val parentLeft = parentLocation.x
            val parentRight = parentLeft + parentWidth

            val viewLocation = ViewUtils.getLocationOnScreen(view)
            val viewWidth = view.measuredWidth
            val viewLeft = viewLocation.x
            val viewRight = viewLeft + viewWidth
            val viewMaxRight = viewRight + parentPadding

            // 项目宽度超出可见区域，则滚动位置需移至其尾部
            if (viewWidth + parentPadding > parentWidth) {
                offset = viewMaxRight - parentRight

                // 已经移动完成，则不做处理。用于处理多次相邻调用的情况
                if (offset == 0) {
                    return
                }
            }
            // 若项目已在可见区域内，且其右侧加上空白后未超出可见区域，则不需要滚动
            else if (viewLeft >= parentLeft) {
                offset = viewMaxRight - parentRight

                if (offset <= 0) {
                    return
                }
            }
        }

        val position = selectedData.position
        if (offset == 0) {
            scrollToPosition(position)
        } else {
            scrollBy(offset, 0)
        }
    }

    /** 找到指定坐标下的输入位置 */
    private fun findInputPositionUnder(x: Float, y: Float): Int {
        val view = findChildViewUnder(x, y)
        val holder = view?.let { getChildViewHolder(it) as InputViewHolder }

        // Note: 当前的 Gap 空格通过 Gap 视图的内边距实现，其他输入的宽度均为其实际显示宽度，
        // Gap 与其他视图之间不存在透明区域，故而，在指定位置下得到的输入视图即为实际的目标视图

        // 当 Gap 上正在输入时，其输入采用的是 CharInputViewHolder，
        // 并在其根视图的左右加上 margin 作为左右两侧的 Gap 间隔，但此时其左右并没有 Gap，
        // 也就没有相应的视图，此时点击其左右两侧的间隔区域，将找不到预期的 Gap 视图，
        // 因此，需要扩大查找范围，以确保能够找到 Gap 的输入视图
        if (holder == null) {
            val gap = ScreenUtils.pxFromDimension(getContext(), R.dimen.gap_input_width)
            val leftInput = findInputUnderByRange(x, y, -2 * gap)
            val rightInput = findInputUnderByRange(x, y, 2 * gap)

            // Note: 同一时刻只有一个输入为待输入状态
            if (leftInput != null && leftInput.hasPending) {
                // 当前位置在 Gap 输入视图的右侧
                return UserInputListInputMsgData.POSITION_RIGHT_IN_GAP_INPUT_PENDING
            } else if (rightInput != null && rightInput.hasPending) {
                // 当前位置在 Gap 输入视图的左侧
                return UserInputListInputMsgData.POSITION_LEFT_IN_GAP_INPUT_PENDING
            }
        }

        if (holder == null) {
            return if (x < paddingStart) UserInputListInputMsgData.POSITION_START_IN_INPUT_LIST else UserInputListInputMsgData.POSITION_END_IN_INPUT_LIST
        } else {
            return holder.adapterPosition
        }
    }

    /** 获取选中输入的视图，若选中输入为算术输入，则获取其内部所选中的输入视图 */
    private fun getSelectedInputView(selectedData: InputViewData): View? {
        val layoutManager = layoutManager
        var view = layoutManager.findViewByPosition(selectedData.position)

        if (view == null || selectedData.type != InputViewData.Type.MathExpr) {
            return view
        }

        // 查找算术输入的内部视图：嵌套唯一的 InputListView
        val viewGroup = view as ViewGroup
        for (i in 0 until viewGroup.childCount) {
            val child = viewGroup.getChildAt(i)

            if (child is InputListViewReadonly) {
                val ro = child
                val selected = selectedData.inputs!!.first { d -> d.hasPending }

                return ro.layoutManager.findViewByPosition(selected.position)
            }
        }
        return null
    }

    /** 从某一点开始，在指定的位置范围内查找输入 */
    private fun findInputUnderByRange(x: Float, y: Float, range: Float): InputViewData? {
        // 按 1dp 的间隔逼近查找
        var delta = ScreenUtils.dpToPx(1f)
        if (range < 0) {
            delta = -delta
        }

        var dx = delta
        while (if (range < 0) dx > range else dx < range) {
            val input = findAdapterItemUnder(x + dx, y)

            if (input != null) {
                return input
            }
            dx += delta
        }
        return null
    }
}
