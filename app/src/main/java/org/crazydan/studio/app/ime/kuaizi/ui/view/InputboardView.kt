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
import android.view.animation.Animation
import android.view.animation.AnimationUtils
import androidx.annotation.NonNull
import androidx.annotation.Nullable
import org.crazydan.studio.app.ime.kuaizi.R
import org.crazydan.studio.app.ime.kuaizi.common.utils.SystemUtils
import org.crazydan.studio.app.ime.kuaizi.common.utils.ThemeUtils
import org.crazydan.studio.app.ime.kuaizi.common.utils.ViewUtils
import org.crazydan.studio.app.ime.kuaizi.common.widget.EditorAction
import org.crazydan.studio.app.ime.kuaizi.conf.ConfigKey
import org.crazydan.studio.app.ime.kuaizi.core.Inputboard
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsg
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgType
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserInputMsg
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserInputMsgType.SingleTap_Btn_Cancel_Clean_InputList
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserInputMsgType.SingleTap_Btn_Clean_InputList
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserInputMsgType.SingleTap_Btn_Close_Keyboard
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserInputMsgType.SingleTap_Btn_Editor_Action
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserInputMsgType.SingleTap_Btn_Open_Favoriteboard
import org.crazydan.studio.app.ime.kuaizi.core.msg.user.UserEditorActionSingleTapMsgData
import java.util.HashMap

class InputboardView(
    @NonNull context: Context,
    @Nullable attrs: AttributeSet?,
) : BaseMsgListenerView(context, attrs) {

    private val inputListView: InputListView
    private val tools: BtnTools

    private var state: State = State(State.Type.Init)

    init {
        // Note: 所布局的视图将作为当前视图的子视图插入，而不会替换当前视图
        View.inflate(context, R.layout.ime_board_input_view, this)

        val enterAnimResId = ThemeUtils.getResourceByAttrId(context, R.attr.anim_fade_in)
        val enterAnim = AnimationUtils.loadAnimation(context, enterAnimResId)
        this.tools = BtnTools(enterAnim)

        this.inputListView = findViewById(R.id.input_list)
        this.inputListView.setListener(this)

        this.tools.addGroup(BtnGroupType.inputbar, findViewById(R.id.inputbar))
        this.tools.addGroup(BtnGroupType.toolbar, findViewById(R.id.toolbar))

        this.tools.showToolbar = Btn(this, R.id.btn_show_toolbar) { onShowToolbar(it) }
        this.tools.hideToolbar = Btn(this, R.id.btn_hide_toolbar) { onHideToolbar(it) }

        this.tools.settings = Btn(this, R.id.btn_open_settings) { onShowPreferences(it) }
        this.tools.favoriteboard = Btn(this, R.id.btn_open_favoriteboard) { onOpenFavoriteboard(it) }
        this.tools.switchIme = Btn(this, R.id.btn_switch_ime) { onSwitchIme(it) }
        this.tools.closeKeyboard = Btn(this, R.id.btn_close_keyboard) { onCloseKeyboard(it) }

        this.tools.editorCopy = Btn(this, R.id.btn_editor_copy) { onEditorCopy(it) }
        this.tools.editorPaste = Btn(this, R.id.btn_editor_paste) { onEditorPaste(it) }
        this.tools.editorCut = Btn(this, R.id.btn_editor_cut) { onEditorCut(it) }
        this.tools.editorSelectAll = Btn(this, R.id.btn_editor_select_all) { onEditorSelectAll(it) }
        this.tools.editorUndo = Btn(this, R.id.btn_editor_undo) { onEditorUndo(it) }
        this.tools.editorRedo = Btn(this, R.id.btn_editor_redo) { onEditorRedo(it) }

        this.tools.cleanInputList = Btn(this, R.id.btn_clean_input_list) { onCleanInputList(it) }
        this.tools.cancelCleanInputList = Btn(this, R.id.btn_cancel_clean_input_list) { onCancelCleanInputList(it) }
    }

    fun update() {
        updateToolsByState(false)
    }

    // =============================== Start: 消息处理 ===================================

    /** 响应 [InputMsg] 消息：向下传递消息给内部视图 */
    override fun onMsg(msg: InputMsg) {
        handleMsg(msg)

        this.inputListView.onMsg(msg)
    }

    private fun handleMsg(msg: InputMsg) {
        when (msg.type) {
            // 忽略不更改输入面板状态的消息
            InputMsgType.InputFavorite_Save_Done,
            InputMsgType.InputClip_CanBe_Favorite,
            InputMsgType.Editor_Cursor_Move_Doing,
            InputMsgType.Editor_Range_Select_Doing,
            InputMsgType.Editor_Edit_Doing,
            InputMsgType.InputAudio_Play_Doing,
            InputMsgType.InputChars_Input_Popup_Show_Doing,
            InputMsgType.InputChars_Input_Popup_Hide_Doing -> {
                return
            }
            else -> {}
        }

        if (msg.inputList!!.frozen) {
            this.state = State(State.Type.Input_Freeze_Doing)
        } else if (!msg.inputList!!.empty) {
            this.state = State(State.Type.Input_Doing)
        } else if (msg.inputList!!.canCancelClean) {
            this.state = State(State.Type.Input_Cleaned_Cancel_Waiting)
        } else {
            this.state = State(State.Type.Init)
        }

        updateToolsByState(false)
    }

    /**
     * 根据输入面板状态更新工具状态
     * <p/>
     * 仅显示和隐藏工具栏时，才需要动画效果
     */
    private fun updateToolsByState(animation: Boolean) {
        this.tools.reset()

        this.tools.favoriteboard.disabled = false
        this.tools.settings.disabled = this.config!!.bool(ConfigKey.disable_settings_btn) == true
        this.tools.switchIme.disabled = this.config!!.bool(ConfigKey.disable_switch_ime_btn) == true
        this.tools.closeKeyboard.disabled = this.config!!.bool(ConfigKey.disable_close_keyboard_btn) == true

        when (this.state.type) {
            State.Type.Init -> {
                this.tools.activeGroup(BtnGroupType.toolbar)

                this.tools.switchIme.shown = true
                this.tools.closeKeyboard.shown = true
            }
            State.Type.Input_Freeze_Doing -> {
                this.tools.activeGroup(BtnGroupType.inputbar)

                this.tools.switchIme.shown = true
                this.tools.closeKeyboard.shown = true
            }
            State.Type.Input_Doing -> {
                this.tools.activeGroup(BtnGroupType.inputbar)

                this.tools.showToolbar.shown = true
                this.tools.cleanInputList.shown = true
            }
            State.Type.Input_Cleaned_Cancel_Waiting -> {
                this.tools.activeGroup(BtnGroupType.inputbar)

                this.tools.showToolbar.shown = true
                this.tools.cancelCleanInputList.shown = true
            }
            State.Type.Toolbar_Show_Doing -> {
                this.tools.activeGroup(BtnGroupType.toolbar)

                this.tools.hideToolbar.shown = true
            }
        }

        this.tools.update(animation)
    }

    // =============================== End: 消息处理 ===================================

    // ==================== Start: 按键事件处理 ==================

    private fun toggleDisableBtn(btn: View, disabled: Boolean, listener: View.OnClickListener?) {
        if (disabled) {
            btn.alpha = 0.4f
            btn.setOnClickListener(null)
        } else {
            btn.alpha = 1.0f
            btn.setOnClickListener(listener)
        }
    }

    private fun toggleShowBtn(btn: View, shown: Boolean, listener: View.OnClickListener?) {
        if (shown) {
            ViewUtils.show(btn)
            btn.setOnClickListener(listener)
        } else {
            ViewUtils.hide(btn)
            btn.setOnClickListener(null)
        }
    }

    private fun onShowToolbar(v: View) {
        this.state = State(State.Type.Toolbar_Show_Doing, this.state)
        updateToolsByState(true)
    }

    private fun onHideToolbar(v: View) {
        this.state = this.state.prev!!
        updateToolsByState(true)
    }

    private fun onShowPreferences(v: View) {
        SystemUtils.showAppPreferences(getContext())
    }

    private fun onSwitchIme(v: View) {
        SystemUtils.switchIme(getContext())
    }

    private fun onCleanInputList(v: View) {
        val msg = UserInputMsg.build { b -> b.type(SingleTap_Btn_Clean_InputList) }
        onMsg(msg)
    }

    private fun onCancelCleanInputList(v: View) {
        val msg = UserInputMsg.build { b -> b.type(SingleTap_Btn_Cancel_Clean_InputList) }
        onMsg(msg)
    }

    private fun onCloseKeyboard(v: View) {
        val msg = UserInputMsg.build { b -> b.type(SingleTap_Btn_Close_Keyboard) }
        onMsg(msg)
    }

    private fun onOpenFavoriteboard(v: View) {
        val msg = UserInputMsg.build { b -> b.type(SingleTap_Btn_Open_Favoriteboard) }
        onMsg(msg)
    }

    private fun onEditorCopy(v: View) {
        fire_Editor_Action_Msg(EditorAction.copy)
    }

    private fun onEditorPaste(v: View) {
        fire_Editor_Action_Msg(EditorAction.paste)
    }

    private fun onEditorCut(v: View) {
        fire_Editor_Action_Msg(EditorAction.cut)
    }

    private fun onEditorSelectAll(v: View) {
        fire_Editor_Action_Msg(EditorAction.select_all)
    }

    private fun onEditorUndo(v: View) {
        fire_Editor_Action_Msg(EditorAction.undo)
    }

    private fun onEditorRedo(v: View) {
        fire_Editor_Action_Msg(EditorAction.redo)
    }

    private fun fire_Editor_Action_Msg(action: EditorAction) {
        val data = UserEditorActionSingleTapMsgData(action)
        val msg = UserInputMsg.build { b -> b.type(SingleTap_Btn_Editor_Action).data(data) }

        onMsg(msg)
    }

    // ==================== End: 按键事件处理 ==================

    private class State(
        @JvmField val type: Type,
        @JvmField val prev: State?,
    ) {
        constructor(type: Type) : this(type, null)

        enum class Type {
            /** 初始 */
            Init,
            /** 输入冻结中 */
            Input_Freeze_Doing,
            /** 输入中 */
            Input_Doing,
            /** 等待撤销对输入的清空操作 */
            Input_Cleaned_Cancel_Waiting,
            /** 工具栏显示中 */
            Toolbar_Show_Doing,
        }
    }

    private inner class BtnTools(private val enterAnim: Animation) {
        private val groups: MutableMap<BtnGroupType, View> = HashMap()

        private var activeGroup: BtnGroupType? = null

        // <<<<<<<<<<<<<< 输入栏按钮
        lateinit var switchIme: Btn
        lateinit var showToolbar: Btn

        lateinit var hideToolbar: Btn
        lateinit var closeKeyboard: Btn

        lateinit var cleanInputList: Btn
        lateinit var cancelCleanInputList: Btn
        // >>>>>>>>>>>>>>

        // <<<<<<<<<<<<<< 工具栏按钮
        lateinit var favoriteboard: Btn
        lateinit var editorCopy: Btn
        lateinit var editorPaste: Btn
        lateinit var editorCut: Btn
        lateinit var editorSelectAll: Btn
        lateinit var editorUndo: Btn
        lateinit var editorRedo: Btn

        lateinit var settings: Btn
        // >>>>>>>>>>>>>>

        fun addGroup(type: BtnGroupType, view: View) {
            this.groups[type] = view
        }

        fun activeGroup(type: BtnGroupType) {
            this.activeGroup = type
        }

        private fun getBtnInToolbar(): Array<Btn> {
            return arrayOf(
                this.favoriteboard,
                this.editorCopy,
                this.editorPaste,
                this.editorCut,
                this.editorSelectAll,
                this.editorUndo,
                this.editorRedo,
                this.settings,
            )
        }

        private fun getBtnInInputbar(): Array<Btn> {
            return arrayOf(
                this.switchIme,
                this.showToolbar,
                this.hideToolbar,
                this.closeKeyboard,
                this.cleanInputList,
                this.cancelCleanInputList,
            )
        }

        fun reset() {
            this.activeGroup = null

            // 工具栏中的按钮：默认均显示且启用
            for (btn in getBtnInToolbar()) {
                btn.shown = true
                btn.disabled = false
            }

            // 其他按钮：默认均不显示且禁用
            for (btn in getBtnInInputbar()) {
                btn.shown = false
                btn.disabled = false
            }
        }

        fun update(animation: Boolean) {
            val activeGroupView = this.groups[this.activeGroup]
            if (activeGroupView == null) {
                return
            }

            showGroupView(activeGroupView, animation)

            // /////////////////////////////////////////
            for (btn in getBtnInInputbar()) {
                toggleShowBtn(btn.view, btn.shown, btn.listener)
                toggleDisableBtn(btn.view, btn.disabled, btn.listener)
            }
            for (btn in getBtnInToolbar()) {
                toggleShowBtn(btn.view, btn.shown, btn.listener)
                toggleDisableBtn(btn.view, btn.disabled, btn.listener)
            }
        }

        private fun showGroupView(groupView: View, animation: Boolean) {
            for (view in this.groups.values) {
                if (view != groupView) {
                    ViewUtils.hide(view)
                }
            }

            if (ViewUtils.isVisible(groupView)) {
                return
            }

            if (animation) {
                this.enterAnim.setAnimationListener(object : Animation.AnimationListener {
                    override fun onAnimationStart(animation: Animation) {}

                    override fun onAnimationEnd(animation: Animation) {
                        this@BtnTools.enterAnim.setAnimationListener(null)
                    }

                    override fun onAnimationRepeat(animation: Animation) {}
                })

                groupView.startAnimation(this.enterAnim)
            }

            // Note: 只有已显示的视图才能应用动画
            ViewUtils.show(groupView)
        }
    }

    private enum class BtnGroupType {
        inputbar,
        toolbar,
    }

    private class Btn(
        @JvmField val view: View,
        @JvmField val listener: View.OnClickListener?,
    ) {
        @JvmField
        var disabled: Boolean = false
        @JvmField
        var shown: Boolean = false

        constructor(rootView: View, viewId: Int, listener: View.OnClickListener) :
            this(rootView.findViewById(viewId), listener)
    }
}
