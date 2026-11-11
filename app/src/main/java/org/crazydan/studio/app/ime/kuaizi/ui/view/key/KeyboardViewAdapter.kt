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

package org.crazydan.studio.app.ime.kuaizi.ui.view.key

import android.content.Context
import android.view.View
import android.view.ViewGroup
import androidx.annotation.NonNull
import androidx.recyclerview.widget.RecyclerView
import org.crazydan.studio.app.ime.kuaizi.R
import org.crazydan.studio.app.ime.kuaizi.common.widget.recycler.RecyclerViewAdapter
import org.crazydan.studio.app.ime.kuaizi.core.Key
import org.crazydan.studio.app.ime.kuaizi.core.key.CtrlKey
import org.crazydan.studio.app.ime.kuaizi.core.key.InputWordKey
import org.crazydan.studio.app.ime.kuaizi.core.key.MathOpKey
import org.crazydan.studio.app.ime.kuaizi.core.key.SymbolKey
import org.crazydan.studio.app.ime.kuaizi.core.key.XPadKey
import org.hexworks.mixite.core.api.HexagonOrientation
import java.util.ArrayList
import java.util.Objects

class KeyboardViewAdapter : RecyclerViewAdapter<Key, KeyViewHolder<*>>(ItemUpdatePolicy.manual) {
    private var orientation: HexagonOrientation? = null

    /** 更新按键表，并对发生变更的按键发送变更消息，以仅对变化的按键做渲染 */
    fun updateItems(keys: Array<Array<Key?>>, orientation: HexagonOrientation?) {
        val oldOrientation = this.orientation
        this.orientation = orientation

        @Suppress("UNCHECKED_CAST")
        val newItems: MutableList<Key> = keys.flatMap { row -> row.toList() }.toMutableList() as MutableList<Key>

        val oldItems = super.updateItems(newItems)

        if (!Objects.equals(oldOrientation, this.orientation)) {
            // Note：若正六边形方向或者主题样式发生了变化，则始终更新视图
            updateItemsByFull(oldItems, newItems)
        } else {
            updateItemsByDiffer(oldItems, newItems)
        }
    }

    override fun onBindViewHolder(@NonNull holder: KeyViewHolder<*>, position: Int) {
        val item = getItem(position)

        bindKeyView(holder, item, this.orientation)
    }

    override fun getItemViewType(position: Int): Int {
        val item = getItem(position)

        return getKeyViewType(item)
    }

    @NonNull
    override fun onCreateViewHolder(@NonNull parent: ViewGroup, viewType: Int): KeyViewHolder<*> {
        val context = parent.context

        return createKeyViewHolder(context, parent, viewType)
    }

    fun getXPadKey(): XPadKey? {
        for (key in this.items) {
            if (key is XPadKey) {
                return key
            }
        }
        return null
    }

    companion object {
        private const val VIEW_TYPE_CHAR_KEY = 0
        private const val VIEW_TYPE_CTRL_KEY = 1
        private const val VIEW_TYPE_NULL_KEY = 2
        private const val VIEW_TYPE_INPUT_WORD_KEY = 3
        private const val VIEW_TYPE_TOGGLE_PINYIN_SPELL_KEY = 4
        private const val VIEW_TYPE_SYMBOL_KEY = 6
        private const val VIEW_TYPE_MATH_OP_KEY = 7
        private const val VIEW_TYPE_XPAD_KEY = 8

        @JvmStatic
        fun getKeyViewType(key: Key?): Int {
            if (key == null) {
                return VIEW_TYPE_NULL_KEY
            } else if (key is CtrlKey) {
                if (key.type == CtrlKey.Type.Toggle_Pinyin_Spell) {
                    return VIEW_TYPE_TOGGLE_PINYIN_SPELL_KEY
                }
                return VIEW_TYPE_CTRL_KEY
            } else if (key is InputWordKey) {
                return VIEW_TYPE_INPUT_WORD_KEY
            } else if (key is SymbolKey) {
                return VIEW_TYPE_SYMBOL_KEY
            } else if (key is MathOpKey) {
                return VIEW_TYPE_MATH_OP_KEY
            } else if (key is XPadKey) {
                return VIEW_TYPE_XPAD_KEY
            }
            return VIEW_TYPE_CHAR_KEY
        }

        /** 注：创建的视图未附加到 root 上 */
        private fun createKeyViewHolder(context: Context, root: ViewGroup, viewType: Int): KeyViewHolder<*> {
            return when (viewType) {
                VIEW_TYPE_CTRL_KEY -> {
                    val view = RecyclerViewAdapter.inflateItemView(context, root, R.layout.key_ctrl_view)
                    CtrlKeyViewHolder(view)
                }
                VIEW_TYPE_TOGGLE_PINYIN_SPELL_KEY -> {
                    val view = RecyclerViewAdapter.inflateItemView(context, root, R.layout.key_ctrl_toggle_pinyin_spell_view)
                    CtrlKeyPinyinToggleViewHolder(view)
                }
                VIEW_TYPE_INPUT_WORD_KEY -> {
                    val view = RecyclerViewAdapter.inflateItemView(context, root, R.layout.key_char_input_word_view)
                    InputWordKeyViewHolder(view)
                }
                VIEW_TYPE_SYMBOL_KEY -> {
                    val view = RecyclerViewAdapter.inflateItemView(context, root, R.layout.key_char_view)
                    SymbolKeyViewHolder(view)
                }
                VIEW_TYPE_MATH_OP_KEY -> {
                    val view = RecyclerViewAdapter.inflateItemView(context, root, R.layout.key_char_view)
                    MathOpKeyViewHolder(view)
                }
                VIEW_TYPE_XPAD_KEY -> {
                    val view = RecyclerViewAdapter.inflateItemView(context, root, R.layout.key_xpad_view)
                    XPadKeyViewHolder(view)
                }
                VIEW_TYPE_NULL_KEY -> {
                    val view = RecyclerViewAdapter.inflateItemView(context, root, R.layout.key_null_view)
                    NullKeyViewHolder(view)
                }
                else -> {
                    val view = RecyclerViewAdapter.inflateItemView(context, root, R.layout.key_char_view)
                    CharKeyViewHolder(view)
                }
            }
        }

        private fun bindKeyView(holder: KeyViewHolder<*>, key: Key?, orientation: HexagonOrientation?) {
            if (key == null) {
                (holder as NullKeyViewHolder).bind()
            } else if (key is CtrlKey) {
                if (key.type == CtrlKey.Type.Toggle_Pinyin_Spell) {
                    (holder as CtrlKeyPinyinToggleViewHolder).bind(key, orientation)
                } else {
                    (holder as CtrlKeyViewHolder).bind(key, orientation)
                }
            } else if (key is InputWordKey) {
                (holder as InputWordKeyViewHolder).bind(key, orientation)
            } else if (key is XPadKey) {
                (holder as XPadKeyViewHolder).bind(key)
            } else {
                holder.bind(key, orientation)
            }
        }
    }
}
