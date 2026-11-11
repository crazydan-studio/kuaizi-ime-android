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
import android.graphics.Canvas
import android.util.AttributeSet
import androidx.annotation.NonNull
import androidx.annotation.Nullable
import androidx.recyclerview.widget.RecyclerView
import org.crazydan.studio.app.ime.kuaizi.IMEditorView
import org.crazydan.studio.app.ime.kuaizi.R
import org.crazydan.studio.app.ime.kuaizi.common.utils.ThemeUtils
import org.crazydan.studio.app.ime.kuaizi.common.widget.ViewGestureDetector
import org.crazydan.studio.app.ime.kuaizi.common.widget.recycler.RecyclerViewGestureDetector
import org.crazydan.studio.app.ime.kuaizi.common.widget.recycler.RecyclerViewGestureTrailer
import org.crazydan.studio.app.ime.kuaizi.conf.Config
import org.crazydan.studio.app.ime.kuaizi.conf.ConfigKey
import org.crazydan.studio.app.ime.kuaizi.core.Key
import org.crazydan.studio.app.ime.kuaizi.core.KeyFactory
import org.crazydan.studio.app.ime.kuaizi.core.key.CtrlKey
import org.crazydan.studio.app.ime.kuaizi.core.key.TypedKey
import org.crazydan.studio.app.ime.kuaizi.core.key.XPadKey
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsg
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgListener
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgType
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserKeyMsg
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserKeyMsgListener
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserKeyMsgType
import org.crazydan.studio.app.ime.kuaizi.core.msg.input.ConfigUpdateMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.input.InputCharsInputMsgData
import org.crazydan.studio.app.ime.kuaizi.ui.view.key.KeyboardViewKeyAnimator
import java.util.Objects

open class KeyboardView(
    @NonNull context: Context,
    @Nullable attrs: AttributeSet?,
) : KeyboardViewBase(context, attrs), UserKeyMsgListener, InputMsgListener {

    private val gesture: RecyclerViewGestureDetector<Key>
    private val gestureTrailer: RecyclerViewGestureTrailer
    private val animator: KeyboardViewKeyAnimator

    private var config: Config? = null
    private var listener: UserKeyMsgListener? = null

    /** 与 [Key] 相关的手势消息监听器 */
    interface GestureListener {
        fun onGesture(
            key: Key?,
            type: ViewGestureDetector.GestureType,
            data: ViewGestureDetector.GestureData
        )
    }

    init {
        this.animator = KeyboardViewKeyAnimator()
        setItemAnimator(this.animator)

        val gestureTrailer = RecyclerViewGestureTrailer(this, true)
        addItemDecoration(object : RecyclerView.ItemDecoration() {
            override fun onDrawOver(canvas: Canvas, parent: RecyclerView, state: RecyclerView.State) {
                gestureTrailer.draw(canvas)
            }
        })

        val trailColor = ThemeUtils.getColorByAttrId(context, R.attr.gesture_trail_color)
        this.gestureTrailer = gestureTrailer
        this.gestureTrailer.setColor(trailColor)

        val gestureListener = KeyboardViewGestureListener(this)
        this.gesture = RecyclerViewGestureDetector(context, this)
        // Note：确保先处理视图消息，再处理轨迹消息，因为前者会对轨迹做禁用处理
        this.gesture.addListener(gestureListener)
            .addListener(gestureTrailer)
    }

    fun setConfig(config: Config) {
        this.config = config
    }

    fun isGestureTrailerDisabled(): Boolean {
        return this.config!!.bool(ConfigKey.disable_gesture_slipping_trail) == true
    }

    override fun isSameAdapterItem(key1: Key?, key2: Key?): Boolean {
        if (key1 == null || key2 == null ||
            key1.javaClass != key2.javaClass ||
            !Objects.equals(key1.value, key2.value)
        ) {
            return false
        }

        if (key1 is TypedKey<*>) {
            if (key1 is CtrlKey &&
                !Objects.equals(key1.option, (key2 as CtrlKey).option)
            ) {
                return false
            }
            return Objects.equals(key1.type, (key2 as TypedKey<*>).type)
        }
        // Note: XPadKey 始终视为相同，以确保其视图不会被重建，其内部按键的变化，
        // 直接获取其视图进行重绘即可
        else if (key1 is XPadKey) {
            return true
        }

        // Note: SymbolKey/InputWordKey 可以根据其 value 值确定数据相同性，
        // 具体见其 Builder 处理 value 的逻辑
        return true
    }

    // =============================== Start: 视图更新 ===================================

    private fun reset() {
        // TODO 在 RecyclerViewGestureDetector 会根据模型变化而重置手势状态，
        //  不需要再显式重置了？：仍需继续测试和观察
        // Note: 在 XPad 模式下，对于其内部键盘的切换，不能重置手势，
        // 否则，在键盘切换时将不能同时启动划圈动作，因为，重置将导致手势被打断
        //this.gesture.reset();
        this.animator.reset()

        // Note：不清空按键，以避免子键盘切换过程中出现闪动
        //updateKeys(new Key[][] {});
    }

    private fun update(keyFactory: KeyFactory?) {
        if (keyFactory == null) {
            return
        }

        val keys = keyFactory.getKeys()

        val animationDisabled = keyFactory is KeyFactory.NoAnimation
        if (animationDisabled) {
            setItemAnimator(null)

            // Note：post 的参数是在当前渲染线程执行完毕后再调用的，
            // 因此，在无动效的按键渲染完毕后可以恢复原动画设置，
            // 确保其他需要动画的按键能够正常显示动画效果
            post { setItemAnimator(this.animator) }
        }

        val leftHandMode = keyFactory is KeyFactory.LeftHandMode
        super.update(keys, leftHandMode)
    }

    // =============================== End: 视图更新 ===================================

    // =============================== Start: 消息处理 ===================================

    fun setListener(listener: UserKeyMsgListener) {
        this.listener = listener
    }

    /** 响应按键点击、双击等消息，并向上传递 [UserKeyMsg] 消息 */
    override fun onMsg(msg: UserKeyMsg) {
        this.log.beginTreeLog("Handle %s") { arrayOf<Any?>(msg.javaClass) }
            .debug("Message Type: %s") { arrayOf<Any?>(msg.type) }
            .debug("Message Data: %s") { arrayOf<Any?>(msg.data()) }

        handleMsg(msg)

        this.log.endTreeLog()
        //////////////////////////////////////////////////////////////////////
        this.log.beginTreeLog("Dispatch %s to %s") { arrayOf<Any?>(msg.javaClass, this.listener!!.javaClass) }

        this.listener!!.onMsg(msg)

        this.log.endTreeLog()
    }

    /** 响应来自上层派发的 [InputMsg] 消息 */
    override fun onMsg(msg: InputMsg) {
        this.log.beginTreeLog("Handle %s") { arrayOf<Any?>(msg.javaClass) }
            .debug("Message Type: %s") { arrayOf<Any?>(msg.type) }
            .debug("Message Data: %s") { arrayOf<Any?>(msg.data()) }

        when (msg.type) {
            InputMsgType.Config_Update_Done -> {
                val data: ConfigUpdateMsgData = msg.data()
                when (data.configKey) {
                    // Note: 仅关注与键盘布局相关的配置更新
                    ConfigKey.enable_x_input_pad,
                    ConfigKey.enable_latin_use_pinyin_keys_in_x_input_pad -> {
                        // ignore
                    }
                    else -> {
                        this.log.warn("Ignore configuration %s") { arrayOf<Any?>(data.configKey) }
                            .endTreeLog()
                        return
                    }
                }
            }
            InputMsgType.Keyboard_Switch_Done,
            InputMsgType.Keyboard_Start_Done,
            InputMsgType.Keyboard_HandMode_Switch_Done -> {
                val config = this.config!!
                if (config.bool(ConfigKey.disable_key_animation) == true) {
                    setItemAnimator(null)
                } else {
                    setItemAnimator(this.animator)
                }
                reset()

                this.log.debug("Do reset for message %s") { arrayOf<Any?>(msg.type) }
            }
            InputMsgType.InputChars_Input_Doing -> {
                // 滑屏输入显示轨迹
                val data: InputCharsInputMsgData = msg.data()
                if (data.inputMode == InputCharsInputMsgData.InputMode.slip &&
                    !isGestureTrailerDisabled()
                ) {
                    this.gestureTrailer.setDisabled(false)

                    this.log.debug("Enable gesture trailer for message %s") { arrayOf<Any?>(msg.type) }
                }
            }
            // Note: 不影响按键布局的消息，直接返回
            InputMsgType.IME_Switch_Doing,
            InputMsgType.InputAudio_Play_Doing,
            //
            InputMsgType.Keyboard_Switch_Doing,
            InputMsgType.Keyboard_Start_Doing,
            InputMsgType.Keyboard_Close_Done,
            InputMsgType.Keyboard_Exit_Done,
            InputMsgType.Keyboard_HandMode_Switch_Doing,
            InputMsgType.Keyboard_XPad_Simulation_Terminated,
            //
            InputMsgType.InputList_Clean_Done,
            InputMsgType.InputList_Cleaned_Cancel_Done,
            //
            InputMsgType.InputCompletion_Create_Done,
            InputMsgType.InputCompletion_Apply_Done,
            //
            InputMsgType.Input_Choose_Doing,
            InputMsgType.InputChars_Input_Popup_Hide_Doing,
            InputMsgType.InputChars_Input_Popup_Show_Doing,
            //
            InputMsgType.InputFavorite_Query_Doing,
            InputMsgType.InputFavorite_Query_Done,
            InputMsgType.InputFavorite_Paste_Done,
            InputMsgType.InputFavorite_Delete_Done,
            InputMsgType.InputFavorite_Clear_All_Done,
            InputMsgType.InputFavorite_Save_Done,
            InputMsgType.InputFavorite_Text_Commit_Doing,
            //
            InputMsgType.InputClip_Text_Commit_Doing,
            InputMsgType.InputClip_Discard_Done,
            InputMsgType.InputClip_Apply_Done,
            InputMsgType.InputClip_Create_Done,
            InputMsgType.InputClip_CanBe_Favorite -> {
                this.log.warn("Ignore message %s") { arrayOf<Any?>(msg.type) }
                    .endTreeLog()
                return
            }
            else -> {
                // ignore
            }
        }

        this.log.debug("Update view for message %s") { arrayOf<Any?>(msg.type) }

        update(msg.keyFactory)

        this.log.endTreeLog()
    }

    private fun handleMsg(msg: UserKeyMsg) {
        val data: org.crazydan.studio.app.ime.kuaizi.core.msg.UserKeyMsgData = msg.data()
        when (msg.type) {
            UserKeyMsgType.FingerMoving_Start -> {
                // 对光标移动和文本选择按键禁用轨迹
                if ((CtrlKey.Type.Editor_Cursor_Locator.match(data.key) ||
                        CtrlKey.Type.Editor_Range_Selector.match(data.key)) &&
                    !isGestureTrailerDisabled()
                ) {
                    this.gestureTrailer.setDisabled(false)

                    this.log.debug("Enable gesture trailer for message %s") { arrayOf<Any?>(msg.type) }
                }
            }
            UserKeyMsgType.FingerMoving_Stop -> {
                // 确保已绘制的轨迹被重绘，以避免出现轨迹残留
                if (!this.gestureTrailer.isDisabled) {
                    invalidate()
                }
                this.gestureTrailer.setDisabled(true)

                this.log.debug("Disable gesture trailer for message %s") { arrayOf<Any?>(msg.type) }
            }
            else -> {
                this.log.warn("Ignore message %s") { arrayOf<Any?>(msg.type) }
            }
        }
    }

    // =============================== End: 消息处理 ===================================
}
