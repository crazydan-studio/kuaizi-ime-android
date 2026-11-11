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
import android.widget.TextView
import androidx.annotation.NonNull
import androidx.annotation.Nullable
import org.crazydan.studio.app.ime.kuaizi.R
import org.crazydan.studio.app.ime.kuaizi.common.utils.ObjectUtils
import org.crazydan.studio.app.ime.kuaizi.common.utils.ViewUtils
import org.crazydan.studio.app.ime.kuaizi.common.widget.DialogConfirm
import org.crazydan.studio.app.ime.kuaizi.common.widget.ViewClosable
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsg
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserInputMsg
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserInputMsgType
import org.crazydan.studio.app.ime.kuaizi.core.msg.input.InputFavoriteDeleteMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.input.InputFavoriteMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.user.UserInputDeleteMsgData
import org.crazydan.studio.app.ime.kuaizi.ui.view.input.InputFavoriteListViewAdapter

class FavoriteboardView(
    @NonNull context: Context,
    @Nullable attrs: AttributeSet?,
) : BaseMsgListenerView(context, attrs), ViewClosable {
    private val favoriteListView: InputFavoriteListView
    private val titleView: TextView
    private val warningView: TextView
    private val dataPaneView: View

    private val deleteSelectedBtnView: TextView
    private val clearAllBtnView: TextView

    private var deleteSelectedConfirm: DialogConfirm? = null
    private var clearAllConfirm: DialogConfirm? = null

    init {
        // Note: 所布局的视图将作为当前视图的子视图插入，而不会替换当前视图
        View.inflate(context, R.layout.ime_board_favorite_view, this)

        this.titleView = findViewById(R.id.title)
        this.warningView = findViewById(R.id.warning)
        this.dataPaneView = findViewById(R.id.data_pane)
        this.deleteSelectedBtnView = findViewById(R.id.btn_delete_selected)
        this.clearAllBtnView = findViewById(R.id.btn_clear_all)

        this.favoriteListView = findViewById(R.id.favorite_list)
        this.favoriteListView.setListener(this)

        val closeBtnView = findViewById<View>(R.id.btn_close)
        closeBtnView.setOnClickListener { v -> onCloseFavoriteboard(v) }
    }

    override fun update() {
    }

    override fun close() {
        this.favoriteListView.adapter.clearItems()

        ObjectUtils.invokeWhenNonNull(this.deleteSelectedConfirm) { d -> d.dismiss() }
        ObjectUtils.invokeWhenNonNull(this.clearAllConfirm) { d -> d.dismiss() }

        this.deleteSelectedConfirm = null
        this.clearAllConfirm = null
    }

    override fun onMsg(msg: UserInputMsg) {
        when (msg.type) {
            // 仅内部处理的消息，不必向上传递
            UserInputMsgType.SingleTap_Btn_Select_InputFavorite -> {
                on_SingleTap_Select_InputFavorite_Msg()
            }
            else -> {
                super.onMsg(msg)
            }
        }
    }

    override fun onMsg(msg: InputMsg) {
        this.log.beginTreeLog("Handle %s") { arrayOf<Any?>(msg.javaClass) }
            .debug("Message Type: %s") { arrayOf<Any?>(msg.type) }
            .debug("Message Data: %s") { arrayOf<Any?>(msg.data<org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgData>()) }

        val adapter = this.favoriteListView.adapter
        when (msg.type) {
            org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgType.InputFavorite_Paste_Done -> {
                val data: InputFavoriteMsgData = msg.data()
                adapter.updateItem(data.favorite!!)
            }
            org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgType.InputFavorite_Save_Done -> {
                val data: InputFavoriteMsgData = msg.data()
                adapter.addItem(0, data.favorite!!)
            }
            org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgType.InputFavorite_Delete_Done -> {
                val data: InputFavoriteDeleteMsgData = msg.data()
                adapter.removeItems(data.ids as MutableList<Int>)
            }
            org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgType.InputFavorite_Clear_All_Done -> {
                adapter.clearItems()
            }
            org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgType.InputFavorite_Query_Done -> {
                val data: InputFavoriteMsgData = msg.data()
                adapter.updateItems(data.favorites as MutableList<org.crazydan.studio.app.ime.kuaizi.core.input.InputFavorite>)
            }
            else -> {
                this.log.warn("Ignore message %s") { arrayOf<Any?>(msg.type) }
            }
        }

        val amount = this.favoriteListView.count()
        updateViewsByFavoriteAmount(amount)

        this.log.endTreeLog()
    }

    private fun on_SingleTap_Select_InputFavorite_Msg() {
        updateBtnStatus()
    }

    private fun onCloseFavoriteboard(v: View) {
        val msg = UserInputMsg.build { b -> b.type(UserInputMsgType.SingleTap_Btn_Close_Favoriteboard) }
        onMsg(msg)
    }

    private fun onDeleteSelected(v: View) {
        val selected = this.favoriteListView.adapter.getSelectedItems()
        if (selected.isEmpty()) {
            return
        }

        this.deleteSelectedConfirm = DialogConfirm.with(this)
            .setMessage(R.string.text_confirm_delete_selected)
            .setPositiveButton(R.string.btn_confirm) { _ ->
                val data = UserInputDeleteMsgData(selected)
                val msg = UserInputMsg.build { b ->
                    b.type(UserInputMsgType.SingleTap_Btn_Delete_Selected_InputFavorite).data(data)
                }

                onMsg(msg)
            }
            .setNegativeButton(R.string.btn_cancel, null)
            .show()
    }

    private fun onClearAll(v: View) {
        this.clearAllConfirm = DialogConfirm.with(this)
            .setMessage(R.string.text_confirm_clear_all)
            .setPositiveButton(R.string.btn_confirm) { _ ->
                val msg = UserInputMsg.build { b -> b.type(UserInputMsgType.SingleTap_Btn_Clear_All_InputFavorite) }
                onMsg(msg)
            }
            .setNegativeButton(R.string.btn_cancel, null)
            .show()
    }

    private fun updateViewsByFavoriteAmount(amount: Int) {
        val title = textWithNumber(R.string.title_favorites, amount)
        this.titleView.text = title

        val showWarning = amount == 0
        ViewUtils.visible(this.warningView, showWarning)
        ViewUtils.visible(this.dataPaneView, !showWarning)

        updateBtnStatus()
    }

    private fun updateBtnStatus() {
        val selected = this.favoriteListView.adapter.getSelectedItems()
        val total = selected.size
        val disabled = total == 0

        updateBtn(
            this.deleteSelectedBtnView,
            textWithNumber(R.string.btn_delete_selected, total),
            disabled
        ) { v -> onDeleteSelected(v) }

        updateBtn(
            this.clearAllBtnView,
            context.getString(R.string.btn_clear_all),
            this.favoriteListView.isEmpty()
        ) { v -> onClearAll(v) }
    }

    private fun updateBtn(view: TextView, text: CharSequence?, disabled: Boolean, listener: View.OnClickListener) {
        var newText = text
        if (disabled) {
            view.alpha = .1f
            view.setOnClickListener(null)
        } else {
            newText = ViewUtils.parseHtml("<a href='#'>" + text + "</a>")

            view.alpha = 1f
            view.setOnClickListener(listener)
        }

        view.text = newText
    }

    private fun textWithNumber(resId: Int, number: Int): CharSequence {
        return context.getString(resId, if (number > 999) "999+" else number)
    }
}
