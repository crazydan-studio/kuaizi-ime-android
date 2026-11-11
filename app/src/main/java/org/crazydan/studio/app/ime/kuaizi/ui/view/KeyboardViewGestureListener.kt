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

import android.graphics.PointF
import org.crazydan.studio.app.ime.kuaizi.common.widget.ViewGestureDetector
import org.crazydan.studio.app.ime.kuaizi.core.Key
import org.crazydan.studio.app.ime.kuaizi.core.key.CtrlKey
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserKeyMsg
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserKeyMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserKeyMsgType
import org.crazydan.studio.app.ime.kuaizi.core.msg.user.UserFingerFlippingMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.user.UserFingerMovingMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.user.UserLongPressTickMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.user.UserSingleTapMsgData
import org.crazydan.studio.app.ime.kuaizi.ui.view.key.KeyViewHolder
import org.crazydan.studio.app.ime.kuaizi.ui.view.key.XPadKeyViewHolder

class KeyboardViewGestureListener(
    private val keyboardView: KeyboardView,
) : ViewGestureDetector.Listener, KeyboardView.GestureListener {

    // ======================== Start: 响应按键手势消息 =========================

    override fun onGesture(
        key: Key?,
        type: ViewGestureDetector.GestureType,
        data: ViewGestureDetector.GestureData
    ) {
        when (type) {
            ViewGestureDetector.GestureType.PressStart -> {
                fire_UserKeyMsg_with_NonNullKey(UserKeyMsgType.Press_Key_Start, key, data)
            }
            ViewGestureDetector.GestureType.PressEnd -> {
                fire_UserKeyMsg_with_NonNullKey(UserKeyMsgType.Press_Key_Stop, key, data)
            }
            ViewGestureDetector.GestureType.LongPressStart -> {
                fire_UserKeyMsg_with_NonNullKey(UserKeyMsgType.LongPress_Key_Start, key, data)
            }
            ViewGestureDetector.GestureType.LongPressTick -> {
                fire_UserKeyMsg_with_NonNullKey(UserKeyMsgType.LongPress_Key_Tick, key, data)
            }
            ViewGestureDetector.GestureType.LongPressEnd -> {
                fire_UserKeyMsg(UserKeyMsgType.LongPress_Key_Stop, null, data)
            }
            ViewGestureDetector.GestureType.SingleTap -> {
                fire_UserKeyMsg_with_NonNullKey(UserKeyMsgType.SingleTap_Key, key, data)
            }
            ViewGestureDetector.GestureType.DoubleTap -> {
                fire_UserKeyMsg_with_NonNullKey(UserKeyMsgType.DoubleTap_Key, key, data)
            }
            ViewGestureDetector.GestureType.MovingStart -> {
                fire_UserKeyMsg_with_NonNullKey(UserKeyMsgType.FingerMoving_Start, key, data)
            }
            ViewGestureDetector.GestureType.Moving -> {
                fire_UserKeyMsg(UserKeyMsgType.FingerMoving, key, data)
            }
            ViewGestureDetector.GestureType.MovingEnd -> {
                fire_UserKeyMsg(UserKeyMsgType.FingerMoving_Stop, key, data)
            }
            ViewGestureDetector.GestureType.Flipping -> {
                fire_UserKeyMsg(UserKeyMsgType.FingerFlipping, key, data)
            }
            else -> {}
        }
    }

    /** 仅在 [Key] 不为 null 时才发送 [UserKeyMsg] */
    private fun fire_UserKeyMsg_with_NonNullKey(
        msgType: UserKeyMsgType,
        key: Key?,
        data: ViewGestureDetector.GestureData
    ) {
        if (key != null) {
            fire_UserKeyMsg(msgType, key, data)
        }
    }

    /** 发送 [UserKeyMsg] 消息，且不限定 [Key] 是否为 null */
    private fun fire_UserKeyMsg(
        msgType: UserKeyMsgType,
        key: Key?,
        data: ViewGestureDetector.GestureData
    ) {
        var msgData: UserKeyMsgData = UserKeyMsgData(key, data.at)

        when (msgType) {
            UserKeyMsgType.SingleTap_Key -> {
                val tapData = data as ViewGestureDetector.SingleTapGestureData
                msgData = UserSingleTapMsgData(key, tapData.at, tapData.tick)
            }
            UserKeyMsgType.LongPress_Key_Tick -> {
                val tickData = data as ViewGestureDetector.LongPressTickGestureData
                msgData = UserLongPressTickMsgData(key, tickData.at, tickData.tick, tickData.duration)
            }
            UserKeyMsgType.FingerMoving -> {
                val movingData = data as ViewGestureDetector.MovingGestureData
                msgData = UserFingerMovingMsgData(key, movingData.at, movingData.motion)
            }
            UserKeyMsgType.FingerFlipping -> {
                val motion = (data as ViewGestureDetector.FlippingGestureData).motion
                msgData = UserFingerFlippingMsgData(key, motion)
            }
            else -> {}
        }

        val finalMsgData = msgData
        val msg = UserKeyMsg.build { b -> b.type(msgType).data(finalMsgData) }
        this.keyboardView.onMsg(msg)
    }

    // ======================== End: 响应按键手势消息 =========================

    // ======================== Start: 响应视图的手势消息 =========================

    private var prevKeyViewHolder: KeyViewHolder<*>? = null
    private var movingOverXPadKeyViewHolder: KeyViewHolder<*>? = null

    override fun onGesture(type: ViewGestureDetector.GestureType, data: ViewGestureDetector.GestureData) {
        val keyViewHolder = getKeyViewHolder(data)

        val oldKeyViewHolder = this.prevKeyViewHolder
        this.prevKeyViewHolder = keyViewHolder

        // 处理普通键盘的按键发生切换的情况
        if (oldKeyViewHolder != null && oldKeyViewHolder != keyViewHolder) {
            onPressEnd(oldKeyViewHolder, ViewGestureDetector.GestureType.PressEnd, data)
        }

        // Note：需要处理 MovingEnd 事件发生在 X 面板以外的情况
        if (try_OnXPadGesture(keyViewHolder, type, data)) {
            when (type) {
                ViewGestureDetector.GestureType.MovingStart ->
                    this.movingOverXPadKeyViewHolder = keyViewHolder
                ViewGestureDetector.GestureType.PressEnd,
                ViewGestureDetector.GestureType.MovingEnd ->
                    this.movingOverXPadKeyViewHolder = null
                else -> {}
            }
            return
        } else {
            val xPadKeyViewHolder = this.movingOverXPadKeyViewHolder
            when (type) {
                ViewGestureDetector.GestureType.PressEnd -> {
                    this.movingOverXPadKeyViewHolder = null
                    try_OnXPadGesture(xPadKeyViewHolder, type, data)
                }
                ViewGestureDetector.GestureType.MovingEnd -> {
                    try_OnXPadGesture(xPadKeyViewHolder, type, data)
                }
                else -> {}
            }
        }

        when (type) {
            // 处理普通键盘的按键按压和弹起
            ViewGestureDetector.GestureType.PressStart -> {
                onPressStart(keyViewHolder, type, data)
                return
            }
            ViewGestureDetector.GestureType.PressEnd -> {
                onPressEnd(keyViewHolder, type, data)
                return
            }
            else -> {
                val key = getKey(keyViewHolder)
                onGesture(key, type, data)
            }
        }
    }

    private fun try_OnXPadGesture(
        holder: KeyViewHolder<*>?,
        type: ViewGestureDetector.GestureType,
        data: ViewGestureDetector.GestureData
    ): Boolean {
        if (holder !is XPadKeyViewHolder) {
            return false
        }

        val x = holder.itemView.x
        val y = holder.itemView.y
        val offset = PointF(-x, -y)

        val disableTrailer = this.keyboardView.isGestureTrailerDisabled()
        holder.getXPad().onGesture(this, type, data, offset, disableTrailer)

        return true
    }

    private fun onPressStart(
        holder: KeyViewHolder<*>?,
        type: ViewGestureDetector.GestureType,
        data: ViewGestureDetector.GestureData
    ) {
        val key = getKey(holder)

        if (isAvailableKey(key)) {
            holder?.touchDown()
        }
        onGesture(key, type, data)
    }

    private fun onPressEnd(
        holder: KeyViewHolder<*>?,
        type: ViewGestureDetector.GestureType,
        data: ViewGestureDetector.GestureData
    ) {
        val key = getKey(holder)

        if (isAvailableKey(key)) {
            holder?.touchUp()
        }
        onGesture(key, type, data)
    }

    private fun isAvailableKey(key: Key?): Boolean {
        return key != null && !CtrlKey.Type.NoOp.match(key) && !key.disabled
    }

    private fun getKeyViewHolder(data: ViewGestureDetector.GestureData): KeyViewHolder<*>? {
        return if (data == null) null else this.keyboardView.findVisibleKeyViewHolderUnderLoose(data.at.x, data.at.y)
    }

    private fun getKey(holder: KeyViewHolder<*>?): Key? {
        return this.keyboardView.getAdapterItem(holder)
    }

    // ======================== End: 响应视图的手势消息 =========================
}
