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

package org.crazydan.studio.app.ime.kuaizi.core.keyboard.keytable

import org.crazydan.studio.app.ime.kuaizi.core.Key
import org.crazydan.studio.app.ime.kuaizi.core.Keyboard
import org.crazydan.studio.app.ime.kuaizi.core.input.InputWord
import org.crazydan.studio.app.ime.kuaizi.core.key.CtrlKey
import org.crazydan.studio.app.ime.kuaizi.core.keyboard.KeyTable
import org.crazydan.studio.app.ime.kuaizi.core.keyboard.KeyTableConfig
import org.crazydan.studio.app.ime.kuaizi.dict.Symbol
import org.crazydan.studio.app.ime.kuaizi.dict.SymbolGroup

/**
 * [Keyboard.Type.Symbol] 和 [Keyboard.Type.Emoji] 的按键布局
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-08-31
 */
class SymbolEmojiKeyTable protected constructor(config: KeyTableConfig) : KeyTable(config) {

    override fun initGrid(): Array<Array<Key?>> {
        return arrayOfNulls<Array<Key?>>(6).map { arrayOfNulls<Key>(8) }.toTypedArray()
    }

    /** 表情符号按键的分页大小 */
    fun getEmojiGridPageSize(): Int {
        return countGridSize(getLevelKeyCoords())
    }

    /** 创建表情符号按键 */
    fun createEmojiGrid(
        groups: List<String>, words: List<InputWord>, selectedGroup: String, startIndex: Int
    ): Array<Array<Key?>> {
        val gridKeys = createEmptyGrid()

        val dataSize = words.size
        val pageSize = getEmojiGridPageSize()
        val currentPage = if (dataSize == 0) 0 else startIndex / pageSize + 1
        val totalPage = Math.ceil(dataSize / (pageSize * 1.0)).toInt()

        val index_mid = getGridMiddleColumnIndex()
        val index_end = getGridLastColumnIndex()

        gridKeys[0][0] = noopCtrlKey(currentPage.toString() + "/" + totalPage)
        gridKeys[4][0] = switcherCtrlKey(Keyboard.Type.Symbol)

        gridKeys[2][index_end] = if (this.config.charInputSelected) {
            ctrlKey(CtrlKey.Type.DropInput)
        } else {
            ctrlKey(CtrlKey.Type.Backspace)
        }
        gridKeys[3][index_mid] = ctrlKey(CtrlKey.Type.Editor_Cursor_Locator)
        gridKeys[3][index_end] = if (this.config.hasInputs) ctrlKey(CtrlKey.Type.Commit_InputList) else enterCtrlKey()
        gridKeys[4][index_end] = ctrlKey(CtrlKey.Type.Space)
        gridKeys[5][index_end] = ctrlKey(CtrlKey.Type.Exit)

        val groupKeyCoords = getGroupKeyCoords()
        var j = 0
        for (i in groupKeyCoords.indices) {
            if (j >= groups.size) {
                break
            }
            val keyCoord = groupKeyCoords[i]
            val group = groups[j]
            val selected = group == selectedGroup

            val option = CtrlKey.Option(group)

            val key = ctrlKey(CtrlKey.Type.Toggle_Emoji_Group) { b ->
                b.option(option).label(group).disabled(selected)
            }
            fillGridKeyByCoord(gridKeys, keyCoord, key)
            j++
        }

        val levelKeyCoords = getLevelKeyCoords()
        fillGridLevelKeysByCoord(gridKeys, levelKeyCoords, words, startIndex) { word, level ->
            inputWordKey(word, level)
        }

        return gridKeys
    }

    /** 标点符号按键的分页大小 */
    fun getSymbolGridPageSize(): Int {
        return countGridSize(getLevelKeyCoords())
    }

    /** 创建标点符号按键 */
    fun createSymbolGrid(symbolGroup: SymbolGroup, onlyPair: Boolean, startIndex: Int): Array<Array<Key?>> {
        val gridKeys = createEmptyGrid()

        val symbols = if (onlyPair) {
            symbolGroup.symbols.filter { symbol -> symbol is Symbol.Pair }
        } else {
            symbolGroup.symbols.toList()
        }

        val dataSize = symbols.size
        val pageSize = getEmojiGridPageSize()
        val currentPage = if (dataSize == 0) 0 else startIndex / pageSize + 1
        val totalPage = Math.ceil(dataSize / (pageSize * 1.0)).toInt()

        val index_mid = getGridMiddleColumnIndex()
        val index_end = getGridLastColumnIndex()

        gridKeys[0][0] = noopCtrlKey(currentPage.toString() + "/" + totalPage)
        gridKeys[3][0] = switcherCtrlKey(Keyboard.Type.Emoji)

        gridKeys[2][index_end] = if (this.config.charInputSelected) {
            ctrlKey(CtrlKey.Type.DropInput)
        } else {
            ctrlKey(CtrlKey.Type.Backspace)
        }
        gridKeys[3][index_mid] = ctrlKey(CtrlKey.Type.Editor_Cursor_Locator)
        gridKeys[3][index_end] = if (this.config.hasInputs) ctrlKey(CtrlKey.Type.Commit_InputList) else enterCtrlKey()
        gridKeys[4][index_end] = ctrlKey(CtrlKey.Type.Space)
        gridKeys[5][index_end] = ctrlKey(CtrlKey.Type.Exit)

        val groupKeyCoords = getGroupKeyCoords()
        var j = 0
        for (i in groupKeyCoords.indices) {
            if (j >= SymbolGroup.entries.size) {
                break
            }
            val keyCoord = groupKeyCoords[i]
            val group = SymbolGroup.entries[j]
            val selected = group == symbolGroup

            val option = CtrlKey.Option(group)

            val key = ctrlKey(CtrlKey.Type.Toggle_Symbol_Group) { b ->
                b.option(option).label(group.groupName).disabled(selected)
            }
            fillGridKeyByCoord(gridKeys, keyCoord, key)
            j++
        }

        val levelKeyCoords = getLevelKeyCoords()
        fillGridLevelKeysByCoord(gridKeys, levelKeyCoords, symbols, startIndex) { symbol, level ->
            symbolKey(symbol, level)
        }

        return gridKeys
    }

    private fun getGroupKeyCoords(): Array<GridCoord> {
        return arrayOf(
            coord(1, 7), coord(0, 7),
            //
            coord(0, 6), coord(0, 5),
            //
            coord(0, 4), coord(0, 3),
            //
            coord(0, 2), coord(0, 1),
            //
            coord(1, 0), coord(2, 0),
        )
    }

    companion object {
        @JvmStatic
        fun create(config: KeyTableConfig): SymbolEmojiKeyTable {
            return SymbolEmojiKeyTable(config)
        }
    }
}