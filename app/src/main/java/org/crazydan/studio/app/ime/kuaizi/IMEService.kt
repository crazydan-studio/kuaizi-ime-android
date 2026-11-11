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

package org.crazydan.studio.app.ime.kuaizi

import android.inputmethodservice.InputMethodService
import android.text.InputType
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.ExtractedTextRequest
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodSubtype
import org.crazydan.studio.app.ime.kuaizi.common.Motion
import org.crazydan.studio.app.ime.kuaizi.common.log.Logger
import org.crazydan.studio.app.ime.kuaizi.common.utils.ObjectUtils
import org.crazydan.studio.app.ime.kuaizi.common.utils.SystemUtils
import org.crazydan.studio.app.ime.kuaizi.common.widget.EditorAction
import org.crazydan.studio.app.ime.kuaizi.common.widget.EditorSelection
import org.crazydan.studio.app.ime.kuaizi.conf.ConfigChangeListener
import org.crazydan.studio.app.ime.kuaizi.conf.ConfigKey
import org.crazydan.studio.app.ime.kuaizi.core.Keyboard
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsg
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgListener
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserInputMsg
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserKeyMsg
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserMsgListener
import org.crazydan.studio.app.ime.kuaizi.core.msg.input.EditorCursorMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.input.EditorEditMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.input.InputListCommitMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.input.InputListPairSymbolCommitMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.input.InputTextCommitMsgData

/**
 * 输入法生命周期: https://stackoverflow.com/questions/19961618/inputmethodservice-lifecycle-bug#answer-66238856
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-06-29
 */
class IMEService : InputMethodService(), UserMsgListener, InputMsgListener, ConfigChangeListener {
    protected val log: Logger = Logger.getLogger(javaClass)

    private var imeConfig: IMEConfig? = null
    private var ime: IMEditor? = null
    private var imeView: IMEditorView? = null

    private var prevFieldId: Int = 0
    /** 记录可撤回输入的选区信息 */
    private var editorChangeRevertion: EditorSelection.ChangeRevertion? = null

    // =============================== Start: 生命周期 ===================================

    /** 系统输入法切换到本输入法时调用 */
    override fun onCreate() {
        super.onCreate()

        this.imeConfig = IMEConfig.create(applicationContext)
        this.imeConfig!!.setListener(this)
    }

    /** 切换到其他系统输入法时调用 */
    override fun onDestroy() {
        ObjectUtils.invokeWhenNonNull(this.ime) { ime -> ime.destroy() }
        ObjectUtils.invokeWhenNonNull(this.imeView) { view -> view.close() }
        ObjectUtils.invokeWhenNonNull(this.imeConfig) { config -> config.destroy() }

        this.ime = null
        this.imeView = null
        this.imeConfig = null
        this.editorChangeRevertion = null

        super.onDestroy()
    }

    /**
     * 启动输入，先于 [onCreateInputView] 和 [onStartInputView] 调用
     * <p/>
     * Note: 不可进行视图渲染相关的调用；该接口在显示和隐藏键盘时均会被调用；
     */
    override fun onStartInput(attribute: EditorInfo, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
    }

    /** 输入法视图只创建一次 */
    override fun onCreateInputView(): View {
        val runtimeConfig = this.imeConfig!!.mutable()

        this.ime = IMEditor.create(runtimeConfig)
        this.imeView = layoutInflater.inflate(R.layout.ime_inflate_view, null) as IMEditorView

        // 通过当前层向逻辑层和视图层分别转发用户消息和输入消息
        this.ime!!.setListener(this)
        this.imeView!!.setListener(this)

        // 视图与逻辑层共享配置，在逻辑层对配置的修改将对视图层可见，
        // 故而，临时性配置变更全部在逻辑层内处理，视图内部状态的更新，则由视图独自处理
        this.imeView!!.setConfig(runtimeConfig.immutable())

        return this.imeView!!
    }

    /** 每次弹出键盘时调用 */
    override fun onStartInputView(attribute: EditorInfo, restarting: Boolean) {
        val oldPrevFieldId = this.prevFieldId
        // Note: 熄屏前后同一编辑组件的 id 会发生变化，会导致亮屏后输入丢失
        this.prevFieldId = attribute.fieldId

        var resetInputting = oldPrevFieldId != this.prevFieldId
        var singleLineInputting = false
        var passwordInputting = false

        // Note: 默认保持键盘类型不变
        var keyboardType = Keyboard.Type.Keep_Current
        // Note: 默认仅由 latin 和 pinyin 键盘输入
        if (this.ime!!.getKeyboardType() != Keyboard.Type.Latin) {
            keyboardType = Keyboard.Type.Pinyin
        }

        when (attribute.inputType and InputType.TYPE_MASK_CLASS) {
            InputType.TYPE_CLASS_NUMBER,
            InputType.TYPE_CLASS_DATETIME,
            InputType.TYPE_CLASS_PHONE -> {
                keyboardType = Keyboard.Type.Number
                // 输入数字的情况下，应该强制清空输入列表
                resetInputting = true
            }
            InputType.TYPE_CLASS_TEXT -> {
                val variation = attribute.inputType and InputType.TYPE_MASK_VARIATION
                if (variation == InputType.TYPE_TEXT_VARIATION_PASSWORD
                    || variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                    || variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
                ) {
                    keyboardType = Keyboard.Type.Latin
                    singleLineInputting = true
                    passwordInputting = true
                    // 清空输入列表，以确保采用直输模式
                    resetInputting = true
                }

                if (variation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
                    || variation == InputType.TYPE_TEXT_VARIATION_URI
                    || variation == InputType.TYPE_TEXT_VARIATION_FILTER
                    || (attribute.inputType and InputType.TYPE_TEXT_FLAG_AUTO_COMPLETE) != 0
                ) {
                    singleLineInputting = true
                }
            }
            else -> {}
        }

        doStartInput(keyboardType, singleLineInputting, passwordInputting, resetInputting)
    }

    /** 响应系统对键盘类型的修改 */
    override fun onCurrentInputMethodSubtypeChanged(subtype: InputMethodSubtype) {
        // Note: 切换系统键盘时，视图可能还未创建
        if (this.ime == null) {
            return
        }

        doStartInput(Keyboard.Type.By_ImeSubtype, null, null, false)
    }

    /** 关闭输入：暂时退出编辑，但会恢复编辑 */
    override fun onFinishInputView(finishingInput: Boolean) {
        ObjectUtils.invokeWhenNonNull(this.ime) { ime -> ime.close() }
        ObjectUtils.invokeWhenNonNull(this.imeView) { view -> view.close() }

        super.onFinishInputView(finishingInput)
    }

    /** 输入结束：彻底退出编辑。注意，熄屏/亮屏也会调用该接口 */
    override fun onFinishInput() {
        // Note: 在 #onCreateInputView 之前，该接口也会被调用
        ObjectUtils.invokeWhenNonNull(this.ime) { ime -> ime.exit() }

        this.editorChangeRevertion = null

        super.onFinishInput()
    }

    private fun doStartInput(
        keyboardType: Keyboard.Type,
        useSingleLineInputting: Boolean?, usePasswordInputting: Boolean?,
        resetInputting: Boolean,
    ) {
        this.editorChangeRevertion = null

        val context = applicationContext
        val imeSubtype = IMESubtype.from(context)
        val orientation = Keyboard.Orientation.from(context)
        this.imeConfig!!.set(ConfigKey.ime_subtype, imeSubtype)
        this.imeConfig!!.set(ConfigKey.orientation, orientation)
        this.imeConfig!!.set(ConfigKey.single_line_input, useSingleLineInputting, true)
        this.imeConfig!!.set(ConfigKey.disable_input_key_popup_tips, usePasswordInputting, true)

        // Note: 不重置输入列表，以避免误操作导致输入被清空
        this.ime!!.start(context, keyboardType, false /*resetInputting*/)
    }

    // =============================== End: 生命周期 ===================================

    // =============================== Start: 消息处理 ===================================

    override fun onChanged(key: ConfigKey, oldValue: Any?, newValue: Any?) {
        // Note: 配置变更也可能发生在输入法未初始化时
        ObjectUtils.invokeWhenNonNull(this.ime) { ime -> ime.onChanged(key, oldValue, newValue) }
    }

    override fun onMsg(msg: UserInputMsg) {
        this.log.beginTreeLog("Dispatch %s to %s") {
            arrayOf<Any?>(msg.javaClass, this.ime!!.javaClass)
        }

        this.ime!!.onMsg(msg)

        this.log.endTreeLog()
    }

    override fun onMsg(msg: UserKeyMsg) {
        this.log.beginTreeLog("Dispatch %s to %s") {
            arrayOf<Any?>(msg.javaClass, this.ime!!.javaClass)
        }

        this.ime!!.onMsg(msg)

        this.log.endTreeLog()
    }

    override fun onMsg(msg: InputMsg) {
        this.log.beginTreeLog("Dispatch %s to %s") {
            arrayOf<Any?>(msg.javaClass, this.imeView!!.javaClass)
        }

        this.imeView!!.onMsg(msg)

        this.log.endTreeLog()
        /////////////////////////////////////////////////////////////////
        this.log.beginTreeLog("Handle %s") { arrayOf<Any?>(msg.javaClass) }
            .debug("Message Type: %s") { arrayOf<Any?>(msg.type) }
            .debug("Message Data: %s") { arrayOf<Any?>(msg.data<InputMsgData>()) }

        handleMsg(msg)

        this.log.endTreeLog()
    }

    private fun handleMsg(msg: InputMsg) {
        when (msg.type) {
            org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgType.InputList_Commit_Doing -> {
                this.editorChangeRevertion = null

                val d: InputListCommitMsgData = msg.data()
                commitText(d.text!!, d.replacements!!)
            }
            org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgType.InputList_Committed_Revoke_Doing -> {
                revokeTextCommitting()
                this.editorChangeRevertion = null
            }
            org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgType.InputList_PairSymbol_Commit_Doing -> {
                this.editorChangeRevertion = null

                val d: InputListPairSymbolCommitMsgData = msg.data()
                commitPairSymbolText(d.left!!, d.right!!)
            }
            org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgType.Editor_Cursor_Move_Doing -> {
                moveCursor(msg.data())
            }
            org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgType.InputFavorite_Text_Commit_Doing,
            org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgType.InputClip_Text_Commit_Doing -> {
                val d: InputTextCommitMsgData = msg.data()
                commitText(d.text!!, d.oneByOne, false)
            }
            org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgType.Editor_Range_Select_Doing -> {
                selectText(msg.data())
            }
            org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgType.Editor_Edit_Doing -> {
                val d: EditorEditMsgData = msg.data()

                if (d.action != null && EditorAction.hasEditorEffect(d.action!!)) {
                    this.editorChangeRevertion = null
                }
                editText(d.action!!)
            }
            org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgType.IME_Switch_Doing -> {
                switchIme()
            }
            org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgType.Keyboard_Close_Doing -> {
                // Note: 在高版本 Android 中，其可能无法隐藏窗口，原因未知
                hideWindow()
                // Note: 发送退出按键消息，其行为由编辑器决定，可能会导致已输入内容丢失
                //sendKey(KeyEvent.KEYCODE_BACK);
            }
            else -> {
                this.log.warn("Ignore message %s") { arrayOf<Any?>(msg.type) }
            }
        }
    }

    // =============================== End: 消息处理 ===================================

    private fun backspace() {
        // Note: 发送按键事件的兼容性更好，可由组件处理删除操作
        sendKey(KeyEvent.KEYCODE_DEL)
    }

    private fun switchIme() {
        SystemUtils.switchIme(applicationContext)
    }

    private fun moveCursor(data: EditorCursorMsgData) {
        val anchor = data.anchor
        if (anchor == null || anchor.distance <= 0) {
            return
        }

        val ic = currentInputConnection ?: return

        // Note: 发送按键事件方式可支持上下移动光标，以便于快速定位到目标位置
        var i = 0
        while (i < anchor.distance) {
            val extractedText = ic.getExtractedText(ExtractedTextRequest(), 0)
            // 已失去焦点
            if (extractedText == null) {
                break
            }

            var needToStop = false
            // 光标移动不能超出当前的编辑区域
            // Note: 通过方向键做文本选择不会超出编辑区域，故而，仅需检查光标移动，确保其不超过文本的首尾位置
            when (anchor.direction) {
                Motion.Direction.up, Motion.Direction.left -> {
                    needToStop = extractedText.selectionStart == 0 && extractedText.selectionEnd == 0
                }
                Motion.Direction.right, Motion.Direction.down -> {
                    val end = extractedText.text.length
                    needToStop = extractedText.selectionStart == end && extractedText.selectionEnd == end
                }
                else -> {}
            }

            if (needToStop) {
                break
            }

            when (anchor.direction) {
                Motion.Direction.up -> sendKey(KeyEvent.KEYCODE_DPAD_UP)
                Motion.Direction.down -> sendKey(KeyEvent.KEYCODE_DPAD_DOWN)
                Motion.Direction.left -> sendKey(KeyEvent.KEYCODE_DPAD_LEFT)
                Motion.Direction.right -> sendKey(KeyEvent.KEYCODE_DPAD_RIGHT)
                else -> {}
            }

            i++
        }
    }

    private fun selectText(data: EditorCursorMsgData) {
        val anchor = data.anchor
        if (anchor == null || anchor.distance <= 0) {
            return
        }

        // Note: 通过 shift + 方向键 的方式进行文本选择
        sendKeyDown(KeyEvent.KEYCODE_SHIFT_LEFT)
        moveCursor(data)
        sendKeyUp(KeyEvent.KEYCODE_SHIFT_LEFT)
    }

    private fun editText(action: EditorAction) {
        when (action) {
            EditorAction.backspace -> backspace()
            EditorAction.select_all -> super.onExtractTextContextMenuItem(android.R.id.selectAll)
            EditorAction.copy -> super.onExtractTextContextMenuItem(android.R.id.copy)
            EditorAction.paste -> super.onExtractTextContextMenuItem(android.R.id.paste)
            EditorAction.cut -> super.onExtractTextContextMenuItem(android.R.id.cut)
            EditorAction.redo -> super.onExtractTextContextMenuItem(android.R.id.redo)
            EditorAction.undo -> super.onExtractTextContextMenuItem(android.R.id.undo)
            else -> {}
        }
    }

    private fun revokeTextCommitting() {
        // Note: 撤销由编辑器控制，其可能会撤销间隔时间较短的多个输入，
        // 故而，只能采用记录输入前的范围，再还原的方式实现输入的撤回
        //editEditor(EditorEditAction.undo);
        val revertion = this.editorChangeRevertion
        if (revertion == null) {
            return
        }

        val ic = currentInputConnection ?: return

        // 将 从编辑前的开始位置 到 编辑后的终点位置 之间的内容恢复为编辑前的内容
        replaceText(ic, revertion.before.content!!, revertion.before.start, revertion.after.end)
        // 还原编辑前的选区
        ic.setSelection(revertion.before.start, revertion.before.end)
    }

    private fun commitText(text: CharSequence, replacements: List<String>) {
        val ic = currentInputConnection ?: return

        // Note: 假设替换字符的长度均相同
        val raw = ic.getTextBeforeCursor(text.length, 0)
        // 替换字符
        if (raw != null && replacements.contains(raw.toString())) {
            replaceTextBeforeCursor(ic, text, raw.length)
        } else {
            // 输入字符
            commitText(text, false, true)
        }
    }

    private fun commitPairSymbolText(left: CharSequence, right: CharSequence) {
        val ic = currentInputConnection ?: return

        val selection = EditorSelection.from(ic)
        val start = selection.start
        val end = selection.end

        // Note: 仅包含多个编辑动作时，才启用编辑批处理
        ic.beginBatchEdit()

        // Note: 先向选区尾部添加符号，以避免选区发生移动
        addText(ic, right, end)
        addText(ic, left, start)

        // 重新选中初始文本
        val offset = left.length
        ic.setSelection(start + offset, end + offset)

        ic.endBatchEdit()
    }

    private fun commitText(text: CharSequence, oneByOne: Boolean, revertable: Boolean) {
        val ic = currentInputConnection ?: return

        if (text.length == 1) {
            val ch = text[0]
            // 单个字符需以事件形式发送，才能被所有组件识别
            sendKeyChar(ch)
        } else {
            val before = EditorSelection.from(ic)

            if (!oneByOne) {
                addText(ic, text)
            } else {
                for (i in text.indices) {
                    val ch = text[i]
                    sendKeyChar(ch)
                }
            }

            val after = EditorSelection.from(ic)

            if (revertable) {
                this.editorChangeRevertion = EditorSelection.ChangeRevertion(before, after)
            } else {
                this.editorChangeRevertion = null
            }
        }
    }

    private fun sendKey(code: Int) {
        sendKeyDown(code)
        sendKeyUp(code)
    }

    private fun sendKeyDown(code: Int) {
        val ic = currentInputConnection
        ic?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
    }

    private fun sendKeyUp(code: Int) {
        val ic = currentInputConnection
        ic?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
    }

    /** 在光标位置添加文本 */
    private fun addText(ic: InputConnection, text: CharSequence?) {
        val newText = text ?: ""

        // Note: 第二个参数必须为 1，
        // 若设置为0，则浏览器页面的输入框的光标位置不会移动到插入文本之后，
        // 而若设置为文本长度，则某些 app 会将光标移动两倍文本长度
        ic.commitText(newText, 1)
    }

    /** 向指定位置添加文本 */
    private fun addText(ic: InputConnection, text: CharSequence, pos: Int) {
        replaceText(ic, text, pos, pos)
    }

    /** 替换光标之前指定长度的文本 */
    private fun replaceTextBeforeCursor(ic: InputConnection, text: CharSequence, length: Int) {
        val selection = EditorSelection.from(ic)

        val start = selection.start
        replaceText(ic, text, start - length, start)
    }

    /** 替换指定范围内的文本 */
    private fun replaceText(ic: InputConnection, text: CharSequence, posStart: Int, posEnd: Int) {
        // 移动光标到指定位置
        ic.setSelection(posStart, posEnd)

        addText(ic, text)
    }
}