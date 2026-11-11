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

package org.crazydan.studio.app.ime.kuaizi.ui.view.input

import android.view.View
import android.view.ViewGroup
import androidx.annotation.NonNull
import org.crazydan.studio.app.ime.kuaizi.R
import org.crazydan.studio.app.ime.kuaizi.common.widget.recycler.RecyclerViewAdapter
import org.crazydan.studio.app.ime.kuaizi.core.input.InputFavorite
import java.util.ArrayList
import java.util.Objects

class InputFavoriteListViewAdapter(private val listener: ItemListener) :
    RecyclerViewAdapter<InputFavorite, InputFavoriteViewHolder>(ItemUpdatePolicy.differ) {
    private val selected: MutableList<Int> = ArrayList()

    fun updateItem(newItem: InputFavorite) {
        for (i in this.items.indices) {
            val item = this.items[i]

            if (Objects.equals(item.id, newItem.id)) {
                updateItem(i, newItem)
                break
            }
        }
    }

    override fun updateItems(newItems: MutableList<InputFavorite>?): MutableList<InputFavorite> {
        this.selected.clear()
        return super.updateItems(newItems)
    }

    override fun clearItems() {
        this.selected.clear()
        super.clearItems()
    }

    /** @return 已选中项的 [InputFavorite.id] */
    fun getSelectedItems(): MutableList<Int> {
        return ArrayList(this.selected)
    }

    override fun removeItems(positions: MutableList<Int>) {
        val ids = positions
        val positionsToRemove = ArrayList<Int>(ids.size)
        for (i in this.items.indices) {
            val item = this.items[i]

            if (ids.contains(item.id)) {
                positionsToRemove.add(i)
            }
        }

        this.selected.removeAll(ids)
        super.removeItems(positionsToRemove)
    }

    override fun onBindViewHolder(@NonNull holder: InputFavoriteViewHolder, position: Int) {
        val item = getItem(position)!!
        val selected = this.selected.contains(item.id)

        holder.bind(item, selected, { checked ->
            if (checked) {
                this.selected.add(item.id!!)
            } else {
                this.selected.remove(item.id)
            }

            this.listener.onItemCheck(position, checked)
        }, {
            this.listener.onItemPaste(position)
        })
    }

    @NonNull
    override fun onCreateViewHolder(@NonNull parent: ViewGroup, viewType: Int): InputFavoriteViewHolder {
        val view = inflateItemView(parent, R.layout.input_favorite_view)
        return InputFavoriteViewHolder(view)
    }

    interface ItemListener {

        fun onItemCheck(position: Int, checked: Boolean)

        fun onItemPaste(position: Int)
    }
}
