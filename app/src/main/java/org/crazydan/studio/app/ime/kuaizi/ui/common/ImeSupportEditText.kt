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

package org.crazydan.studio.app.ime.kuaizi.ui.common

import android.content.Context
import android.text.Editable
import android.util.AttributeSet
import android.view.KeyEvent
import androidx.appcompat.widget.AppCompatEditText
import org.crazydan.studio.app.ime.kuaizi.common.Motion
import org.crazydan.studio.app.ime.kuaizi.common.utils.CollectionUtils
import org.crazydan.studio.app.ime.kuaizi.common.widget.EditorAction
import org.crazydan.studio.app.ime.kuaizi.common.widget.EditorSelection
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsg
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgType
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgListener
import org.crazydan.studio.app.ime.kuaizi.core.msg.input.EditorCursorMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.input.EditorEditMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.input.InputListCommitMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.input.InputListPairSymbolCommitMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.input.InputTextCommitMsgData

/** 支持 筷字输入法 输入的编辑框 */
class ImeSupportEditText(context: Context, attrs: AttributeSet?) : AppCompatEditText(context, attrs), InputMsgListener {
    /** 记录可撤回输入的选区信息 */
    private var editorChangeRevertion: EditorSelection.ChangeRevertion? = null

    init {
        // 禁止获取焦点时弹出系统输入法
        setShowSoftInputOnFocus(false)
    }

    override fun onMsg(msg: InputMsg) {
        when (msg.type) {
            InputMsgType.InputList_Commit_Doing -> {
                this.editorChangeRevertion = null

                val d: InputListCommitMsgData = msg.data()
                commitText(d.text!!, d.replacements, true)
            }
            InputMsgType.InputList_Committed_Revoke_Doing -> {
                revokeTextCommitting()
                this.editorChangeRevertion = null
            }
            InputMsgType.InputList_PairSymbol_Commit_Doing -> {
                this.editorChangeRevertion = null

                val d: InputListPairSymbolCommitMsgData = msg.data()
                commitPairSymbolText(d.left!!, d.right!!)
            }
            InputMsgType.InputFavorite_Text_Commit_Doing,
            InputMsgType.InputClip_Text_Commit_Doing -> {
                val d: InputTextCommitMsgData = msg.data()
                commitText(d.text!!, null, false)
            }
            InputMsgType.Editor_Cursor_Move_Doing -> {
                val d: EditorCursorMsgData = msg.data()
                moveCursor(d.anchor)
            }
            InputMsgType.Editor_Range_Select_Doing -> {
                val d: EditorCursorMsgData = msg.data()
                selectText(d.anchor)
            }
            InputMsgType.Editor_Edit_Doing -> {
                val d: EditorEditMsgData = msg.data()

                if (d.action != null && EditorAction.hasEditorEffect(d.action!!)) {
                    this.editorChangeRevertion = null
                }
                editText(d.action)
            }
            else -> {}
        }
    }

    private fun commitText(text: CharSequence, replacements: List<String>?, revertable: Boolean) {
        val before = EditorSelection.from(this)

        val start = before.start
        val end = before.end

        if (!CollectionUtils.isEmpty(replacements)) {
            val editable: Editable = this.text!!

            // Note：假设替换字符的长度均相同
            val replacementStartIndex = Math.max(0, start - text.length)
            val raw = editable.subSequence(replacementStartIndex, start)

            if (replacements!!.contains(raw.toString())) {
                replaceText(text, replacementStartIndex, start)
                return
            }
        }

        replaceText(text, start, end)

        // 移动到替换后的文本内容之后
        val offset = text.length
        setSelection(start + offset)

        if (revertable) {
            val after = EditorSelection.from(this)
            this.editorChangeRevertion = EditorSelection.ChangeRevertion(before, after)
        } else {
            this.editorChangeRevertion = null
        }
    }

    private fun commitPairSymbolText(left: CharSequence, right: CharSequence) {
        val selection = EditorSelection.from(this)

        val start = selection.start
        val end = selection.end

        // Note：先向选区尾部添加符号，以避免选区发生移动
        replaceText(right, end, end)
        replaceText(left, start, start)

        // 重新选中初始文本
        val offset = left.length
        setSelection(start + offset, end + offset)
    }

    private fun backspace() {
        sendKey(KeyEvent.KEYCODE_DEL)
    }

    private fun moveCursor(anchor: Motion?) {
        if (anchor == null || anchor.distance <= 0) {
            return
        }

        // Note: 发送按键事件方式可支持上下移动光标，以便于快速定位到目标位置
        var i = 0
        while (i < anchor.distance) {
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

    private fun selectText(anchor: Motion?) {
        if (anchor == null || anchor.distance <= 0) {
            return
        }

        // Note: 通过 shift + 方向键 的方式进行文本选择
        sendKeyDown(KeyEvent.KEYCODE_SHIFT_LEFT)
        moveCursor(anchor)
        sendKeyUp(KeyEvent.KEYCODE_SHIFT_LEFT)
    }

    private fun editText(action: EditorAction?) {
        when (action) {
            EditorAction.backspace -> backspace()
            EditorAction.select_all -> onTextContextMenuItem(android.R.id.selectAll)
            EditorAction.copy -> onTextContextMenuItem(android.R.id.copy)
            EditorAction.paste -> onTextContextMenuItem(android.R.id.paste)
            EditorAction.cut -> onTextContextMenuItem(android.R.id.cut)
            EditorAction.redo -> onTextContextMenuItem(android.R.id.redo)
            EditorAction.undo -> onTextContextMenuItem(android.R.id.undo)
            else -> {}
        }
    }

    private fun revokeTextCommitting() {
        val revertion = this.editorChangeRevertion
        if (revertion == null) {
            return
        }

        // 将 从编辑前的开始位置 到 编辑后的终点位置 之间的内容恢复为编辑前的内容
        replaceText(revertion.before.content!!, revertion.before.start, revertion.after.end)
        // 还原编辑前的选区
        setSelection(revertion.before.start, revertion.before.end)
    }

    private fun sendKey(code: Int) {
        sendKeyDown(code)
        sendKeyUp(code)
    }

    private fun sendKeyDown(code: Int) {
        dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
    }

    private fun sendKeyUp(code: Int) {
        dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
    }

    /** 替换指定范围内（posStart ~ posEnd）的文本 */
    private fun replaceText(text: CharSequence?, posStart: Int, posEnd: Int) {
        val editable: Editable = this.text!!
        assert(editable != null)

        val newText = text ?: ""

        editable.replace(posStart, posEnd, newText)
    }
}
