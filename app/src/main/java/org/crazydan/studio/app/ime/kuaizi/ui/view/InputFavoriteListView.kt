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
import org.crazydan.studio.app.ime.kuaizi.common.widget.recycler.RecyclerView
import org.crazydan.studio.app.ime.kuaizi.common.widget.recycler.RecyclerViewLinearLayoutManager
import org.crazydan.studio.app.ime.kuaizi.core.input.InputFavorite
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserInputMsg
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserInputMsgListener
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserInputMsgType.SingleTap_Btn_Paste_InputFavorite
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserInputMsgType.SingleTap_Btn_Select_InputFavorite
import org.crazydan.studio.app.ime.kuaizi.core.msg.user.UserInputFavoriteMsgData
import org.crazydan.studio.app.ime.kuaizi.ui.view.input.InputFavoriteListViewAdapter

class InputFavoriteListView(
    @NonNull context: Context,
    @Nullable attrs: AttributeSet?,
) : RecyclerView<InputFavoriteListViewAdapter, InputFavorite>(context, attrs),
    InputFavoriteListViewAdapter.ItemListener {

    private var listener: UserInputMsgListener? = null

    override fun createAdapter(): InputFavoriteListViewAdapter {
        return InputFavoriteListViewAdapter(this)
    }

    override fun createLayoutManager(context: Context): LayoutManager {
        return RecyclerViewLinearLayoutManager(context, true)
    }

    fun count(): Int {
        return getAdapter().itemCount
    }

    fun isEmpty(): Boolean {
        return count() == 0
    }

    // =============================== Start: 消息处理 ===================================

    fun setListener(listener: UserInputMsgListener) {
        this.listener = listener
    }

    // -------------------------------------------

    override fun onItemCheck(position: Int, checked: Boolean) {
        val msg = UserInputMsg.build { b -> b.type(SingleTap_Btn_Select_InputFavorite) }

        this.listener!!.onMsg(msg)
    }

    override fun onItemPaste(position: Int) {
        val favorite = getAdapter().getItem(position)

        val data = UserInputFavoriteMsgData(position, favorite)
        val msg = UserInputMsg.build { b -> b.type(SingleTap_Btn_Paste_InputFavorite).data(data) }

        this.listener!!.onMsg(msg)
    }

    // =============================== End: 消息处理 ===================================
}
