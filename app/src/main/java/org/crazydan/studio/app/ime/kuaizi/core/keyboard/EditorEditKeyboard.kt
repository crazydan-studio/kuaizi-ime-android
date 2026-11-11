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

package org.crazydan.studio.app.ime.kuaizi.core.keyboard

import org.crazydan.studio.app.ime.kuaizi.common.Motion
import org.crazydan.studio.app.ime.kuaizi.common.Point
import org.crazydan.studio.app.ime.kuaizi.core.KeyFactory
import org.crazydan.studio.app.ime.kuaizi.core.Keyboard
import org.crazydan.studio.app.ime.kuaizi.core.KeyboardContext
import org.crazydan.studio.app.ime.kuaizi.core.key.CtrlKey
import org.crazydan.studio.app.ime.kuaizi.core.keyboard.keytable.EditorKeyTable
import org.crazydan.studio.app.ime.kuaizi.core.keyboard.state.EditorEditStateData
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserKeyMsg
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserKeyMsgType
import org.crazydan.studio.app.ime.kuaizi.core.msg.user.UserFingerMovingMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.user.UserLongPressTickMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.user.UserKeyTickMsgData

/**
 * 编辑器 编辑键盘
 * <p/>
 * 内置对目标编辑器的光标移动和选区处理逻辑
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2025-02-01
 */
abstract class EditorEditKeyboard : BaseKeyboard() {

    override fun buildKeyFactory(context: KeyboardContext): KeyFactory {
        if (this.state.type != State.Type.Editor_Edit_Doing) {
            return do_BuildKeyFactory(context)!!
        }

        val keyTableConfig = createKeyTableConfig(context)
        val keyTable = EditorKeyTable.create(keyTableConfig)

        val stateData: EditorEditStateData = this.state.data()

        return object : KeyFactory.NoAnimation {
            override fun getKeys(): Array<Array<org.crazydan.studio.app.ime.kuaizi.core.Key?>> {
                var type = CtrlKey.Type.Editor_Cursor_Locator

                if (stateData.target == EditorEditStateData.Target.selection) {
                    type = CtrlKey.Type.Editor_Range_Selector
                }
                return keyTable.createGrid(type)
            }
        }
    }

    /** 构建 [State.Type.Editor_Edit_Doing] 状态以外的 [KeyFactory] */
    protected open fun do_BuildKeyFactory(context: KeyboardContext): KeyFactory? {
        return null
    }

    override fun onMsg(context: KeyboardContext, msg: UserKeyMsg) {
        if (this.state.type == State.Type.Editor_Edit_Doing) {
            on_Editor_Editing_Msg(context, msg)
        } else {
            on_UserKey_Msg(context, msg)
        }
    }

    /** 响应 [State.Type.Editor_Edit_Doing] 状态以外的 [UserKeyMsg] */
    protected open fun on_UserKey_Msg(context: KeyboardContext, msg: UserKeyMsg) {}

    override fun try_On_Common_CtrlKey_Msg(context: KeyboardContext, msg: UserKeyMsg): Boolean {
        val key: CtrlKey = context.key()
        // 仅处理定位按钮
        if (CtrlKey.Type.Editor_Cursor_Locator.match(key)) {
            return try_On_CtrlKey_Editor_Cursor_Locator_Msg(context, msg)
        }

        return super.try_On_Common_CtrlKey_Msg(context, msg)
    }

    protected open fun try_On_CtrlKey_Editor_Cursor_Locator_Msg(context: KeyboardContext, msg: UserKeyMsg): Boolean {
        when (msg.type) {
            UserKeyMsgType.Press_Key_Start -> {
                return true
            }
            UserKeyMsgType.SingleTap_Key -> {
                // 为双击提前播放音效
                play_SingleTick_InputAudio(context)
                return true
            }
            UserKeyMsgType.DoubleTap_Key -> {
                switch_Keyboard_To(context, Keyboard.Type.Editor)
                return true
            }
            UserKeyMsgType.LongPress_Key_Tick -> {
                do_Start_Editor_Editing(context, EditorEditStateData.Target.selection, msg.data<UserLongPressTickMsgData>().at!!)
                return true
            }
            UserKeyMsgType.FingerMoving_Start -> {
                start_Editor_Editing(context, msg.data<UserFingerMovingMsgData>().at!!)
                return true
            }
            else -> {}
        }

        return false
    }

    // ======================== Start: 编辑器编辑逻辑 ========================

    /** 仅处理光标移动 */
    protected fun start_Editor_Editing(context: KeyboardContext, from: Point) {
        val key: CtrlKey = context.key()

        val target: EditorEditStateData.Target = when (key.type) {
            CtrlKey.Type.Editor_Cursor_Locator -> EditorEditStateData.Target.cursor
            CtrlKey.Type.Editor_Range_Selector -> EditorEditStateData.Target.selection
            else -> {
                // 忽略非光标移动
                return
            }
        }

        do_Start_Editor_Editing(context, target, from)
    }

    protected fun do_Start_Editor_Editing(
        context: KeyboardContext, target: EditorEditStateData.Target, from: Point
    ) {
        this.log.debug("Start editor editing: key=%s, at=%s") { arrayOf<Any?>(context.key, from) }

        val stateData = EditorEditStateData(target, from)
        val state = State(State.Type.Editor_Edit_Doing, stateData, this.state)

        change_State_To(context, state)
    }

    protected fun stop_Editor_Editing(context: KeyboardContext) {
        this.log.debug("Stop editor editing: key=%s") { arrayOf<Any?>(context.key) }

        change_State_to_Previous(context)
    }

    protected fun on_Editor_Editing_Msg(context: KeyboardContext, msg: UserKeyMsg) {
        when (msg.type) {
            UserKeyMsgType.Press_Key_Start,
            UserKeyMsgType.LongPress_Key_Stop,
            UserKeyMsgType.FingerMoving_Stop -> {
                stop_Editor_Editing(context)
                return
            }
            UserKeyMsgType.FingerMoving -> {
                do_Editor_Cursor_Handling(context, msg)
            }
            else -> {}
        }
    }

    protected fun do_Editor_Cursor_Handling(context: KeyboardContext, msg: UserKeyMsg) {
        val stateData: EditorEditStateData = this.state.data()
        stateData.moveTo(msg.data<UserFingerMovingMsgData>().at!!)

        val motion = stateData.getMotion()
        // 根据单位移动距离计算得出光标的移动次数
        val anchor = Motion(motion, if (motion.distance >= context.movingThresholdInPx) 1f else 0f)
        if (anchor.distance < 1) {
            return
        }
        this.log.debug("Moving editor cursor: key=%s, anchor=%s") { arrayOf<Any?>(context.key, anchor) }

        // Note: 始终播放点击音效
        play_SingleTick_InputAudio(context, true)

        // 重新定位
        stateData.startAt(msg.data<UserFingerMovingMsgData>().at!!)

        when (stateData.target) {
            EditorEditStateData.Target.cursor -> {
                do_Editor_Cursor_Moving(context, anchor)
            }
            EditorEditStateData.Target.selection -> {
                do_Editor_Range_Selecting(context, anchor)
            }
        }
    }

    // ======================== End: 编辑器编辑逻辑 ========================
}