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

import org.crazydan.studio.app.ime.kuaizi.R
import org.crazydan.studio.app.ime.kuaizi.core.Key
import org.crazydan.studio.app.ime.kuaizi.core.Keyboard
import org.crazydan.studio.app.ime.kuaizi.core.input.InputWord
import org.crazydan.studio.app.ime.kuaizi.core.key.CharKey
import org.crazydan.studio.app.ime.kuaizi.core.key.CtrlKey
import org.crazydan.studio.app.ime.kuaizi.core.key.InputWordKey
import org.crazydan.studio.app.ime.kuaizi.core.key.SymbolKey
import org.crazydan.studio.app.ime.kuaizi.core.key.XPadKey
import org.crazydan.studio.app.ime.kuaizi.dict.Symbol
import java.util.HashMap
import java.util.function.BiFunction
import java.util.function.Consumer

/**
 * [键盘][Keyboard]的按键表
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-07-06
 */
abstract class KeyTable protected constructor(@JvmField protected val config: KeyTableConfig) {

    // ======================= Start: 网格 =======================

    /** 统计网格的大小 */
    protected fun <T> countGridSize(grid: Array<Array<T>>): Int {
        var size = 0

        for (row in grid) {
            size += row.size
        }
        return size
    }

    protected abstract fun initGrid(): Array<Array<Key?>>

    protected fun createEmptyGrid(): Array<Array<Key?>> {
        val gridKeys = initGrid()
        gridKeys.forEach { row -> row.fill(noopCtrlKey()) }

        return gridKeys
    }

    protected fun getGridFirstColumnIndex(): Int {
        return 0
    }

    protected fun getGridLastColumnIndex(): Int {
        return initGrid()[0].size - 1
    }

    protected fun getGridMiddleColumnIndex(): Int {
        val length = initGrid()[0].size

        return if (length % 2 == 0) {
            length / 2
        } else {
            length / 2 + 1
        }
    }

    /** 根据网格坐标向网格填充按键 */
    protected fun fillGridKeyByCoord(gridKeys: Array<Array<Key?>>, coord: GridCoord, key: Key?) {
        val row = coord.row
        val column = coord.column

        gridKeys[row][column] = key
    }

    /** 根据网格坐标向网格填充按键 */
    protected fun fillGridKeysByCoord(gridKeys: Array<Array<Key?>>, keyCoords: Array<GridCoord>, keys: Array<Key?>) {
        for (i in keyCoords.indices) {
            val coord = keyCoords[i]
            val key = keys[i]

            fillGridKeyByCoord(gridKeys, coord, key)
        }
    }

    /** 根据网格坐标向网格填充等级按键 */
    protected fun fillGridLevelKeysByCoord(
        gridKeys: Array<Array<Key?>>, levelKeyCoords: Array<Array<GridCoord>>, keys: Array<Key?>
    ) {
        var dataIndex = 0
        for (coords in levelKeyCoords) {
            for (coord in coords) {
                if (dataIndex >= keys.size) {
                    break
                }

                val key = keys[dataIndex++]
                fillGridKeyByCoord(gridKeys, coord, key)
            }
        }
    }

    /** 根据网格坐标向网格填充等级按键 */
    protected fun <T> fillGridLevelKeysByCoord(
        gridKeys: Array<Array<Key?>>, levelKeyCoords: Array<Array<GridCoord>>,
        dataList: List<T>, startIndex: Int,
        keyCreator: BiFunction<T, Int, Key>,
    ) {
        val dataSize = dataList.size
        var dataIndex = startIndex

        var level = 0
        while (level < levelKeyCoords.size && dataSize > 0) {
            val keyCoords = levelKeyCoords[level]
            for (keyCoord in keyCoords) {
                if (dataIndex >= dataSize) {
                    break
                }

                val data = dataList[dataIndex++]
                if (data != null) {
                    val key = keyCreator.apply(data, level)
                    fillGridKeyByCoord(gridKeys, keyCoord, key)
                }
            }
            level++
        }
    }

    // ======================= End: 网格 =======================

    // ======================= Start: 坐标 =======================

    /** 创建[网格坐标][GridCoord] */
    fun coord(row: Int, column: Int): GridCoord {
        return coord(row, column, 0)
    }

    /** 创建[网格坐标][GridCoord] */
    fun coord(row: Int, column: Int, layer: Int): GridCoord {
        return GridCoord(row, column, layer)
    }

    protected fun getLevelKeyCoords(): Array<Array<GridCoord>> {
        return getLevelKeyCoords(false)
    }

    protected fun getLevelKeyCoords(containsMiddle: Boolean): Array<Array<GridCoord>> {
        return arrayOf(
            // level 1
            arrayOf(
                coord(1, 6), coord(1, 5),
                //
                coord(1, 4), coord(1, 3),
                //
                coord(1, 2), coord(1, 1),
            ),
            // level 2
            arrayOf(
                coord(2, 6), coord(2, 5),
                //
                coord(2, 4), coord(2, 3),
                //
                coord(2, 2), coord(2, 1),
            ),
            // level 3
            if (containsMiddle) {
                arrayOf(
                    coord(3, 6), coord(3, 5),
                    //
                    coord(3, 4), coord(3, 3),
                    //
                    coord(3, 2), coord(3, 1),
                )
            } else {
                arrayOf(
                    coord(3, 6), coord(3, 5),
                    //
                    coord(3, 3), coord(3, 2),
                    //
                    coord(3, 1),
                )
            },
            // level 4
            arrayOf(
                coord(4, 6), coord(4, 5),
                //
                coord(4, 4), coord(4, 3),
                //
                coord(4, 2), coord(4, 1),
            ),
            // level 5
            arrayOf(
                coord(5, 6), coord(5, 5),
                //
                coord(5, 4), coord(5, 3),
                //
                coord(5, 2), coord(5, 1),
            ),
        )
    }

    // ======================= End: 坐标 =======================

    // ======================= Start: 按键 =======================

    fun enterCtrlKey(): CtrlKey {
        val style = if (this.config.useSingleLineInputMode) key_ctrl_ok_style else null

        return ctrlKey(CtrlKey.Type.Enter, style, CtrlKey.Builder.noop)
    }

    /** 创建 键盘切换 控制按键 */
    fun switcherCtrlKey(type: Keyboard.Type): CtrlKey {
        return switcherCtrlKey(type, CtrlKey.Builder.noop)
    }

    /** 创建 键盘切换 控制按键 */
    fun switcherCtrlKey(type: Keyboard.Type, icon: Int): CtrlKey {
        return switcherCtrlKey(type, icon, CtrlKey.Builder.noop)
    }

    fun switcherCtrlKey(type: Keyboard.Type, icon: Int, c: Consumer<CtrlKey.Builder>): CtrlKey {
        return switcherCtrlKey(type) { b ->
            b.icon(icon)
            c.accept(b)
        }
    }

    private fun switcherCtrlKey(type: Keyboard.Type, c: Consumer<CtrlKey.Builder>): CtrlKey {
        val option = CtrlKey.Option(type)

        var style: Key.Style? = null
        when (type) {
            Keyboard.Type.Math -> style = Key.Style.withIcon(R.drawable.ic_calculator, R.attr.key_bg_color)
            Keyboard.Type.Latin -> style = Key.Style.withIcon(R.drawable.ic_switch_to_latin, R.attr.key_bg_color)
            Keyboard.Type.Pinyin -> style = Key.Style.withIcon(R.drawable.ic_switch_to_pinyin, R.attr.key_bg_color)
            Keyboard.Type.Emoji -> style = Key.Style.withIcon(R.drawable.ic_emoji, R.attr.key_bg_color)
            Keyboard.Type.Symbol -> style = Key.Style.withIcon(R.drawable.ic_symbol, R.attr.key_bg_color)
            else -> {}
        }

        return ctrlKey(CtrlKey.Type.Switch_Keyboard, style) { b ->
            b.option(option)
            c.accept(b)
        }
    }

    /** 占位按键，且不触发事件 */
    fun noopCtrlKey(): CtrlKey {
        return noopCtrlKey(null)
    }

    /** 占位按键，且不触发事件 */
    fun noopCtrlKey(label: String?): CtrlKey {
        return ctrlKey(CtrlKey.Type.NoOp) { b -> b.label(label) }
    }

    fun ctrlKey(type: CtrlKey.Type): CtrlKey {
        return ctrlKey(type, CtrlKey.Builder.noop)
    }

    fun ctrlKey(type: CtrlKey.Type, c: Consumer<CtrlKey.Builder>): CtrlKey {
        return ctrlKey(type, null, c)
    }

    fun alphabetKey(value: String, vararg replacements: String): CharKey {
        return alphabetKey(value) { b -> b.replacements(*replacements) }
    }

    open fun alphabetKey(value: String, c: Consumer<CharKey.Builder>): CharKey {
        return charKey(CharKey.Type.Alphabet, value, c)
    }

    open fun symbolKey(value: String, vararg replacements: String): CharKey {
        return symbolKey(value) { b -> b.replacements(*replacements) }
    }

    open fun symbolKey(value: String, c: Consumer<CharKey.Builder>): CharKey {
        return charKey(CharKey.Type.Symbol, value, c)
    }

    open fun numberKey(value: String): CharKey {
        return numberKey(value, CharKey.Builder.noop)
    }

    open fun numberKey(value: String, c: Consumer<CharKey.Builder>): CharKey {
        return charKey(CharKey.Type.Number, value, c)
    }

    fun emojiKey(value: String): CharKey {
        return charKey(CharKey.Type.Emoji, value, CharKey.Builder.noop)
    }

    private fun charKey(type: CharKey.Type, value: String, c: Consumer<CharKey.Builder>): CharKey {
        var color: Key.Color? = null
        when (type) {
            CharKey.Type.Emoji -> {
                color = key_char_emoji_color
            }
            CharKey.Type.Symbol -> {
                color = key_char_symbol_color
            }
            else -> {
                for ((chars, keyColor) in char_key_color_palette) {
                    if (chars.contains(value)) {
                        color = keyColor
                        break
                    }
                }
            }
        }

        val finalColor = color
        return CharKey.build { b ->
            b.type(type).value(value).label(value).color(finalColor)
            c.accept(b)
        }
    }

    private fun ctrlKey(type: CtrlKey.Type, style: Key.Style?, c: Consumer<CtrlKey.Builder>): CtrlKey {
        var icon: Int? = null
        var color: Key.Color? = null

        var finalStyle = style
        if (finalStyle == null) {
            finalStyle = ctrl_key_styles[type]
        }

        if (finalStyle != null) {
            color = finalStyle.color
            when (this.config.keyboardHandMode) {
                Keyboard.HandMode.left -> {
                    icon = finalStyle.icon.left
                }
                Keyboard.HandMode.right -> {
                    icon = finalStyle.icon.right
                }
                else -> {}
            }
        }

        val finalIcon = icon
        val finalColor = color
        return CtrlKey.build { b ->
            b.type(type).icon(finalIcon).color(finalColor)
            c.accept(b)
        }
    }

    fun inputWordKey(word: InputWord, level: Int): InputWordKey {
        return inputWordKey(word, level, InputWordKey.Builder.noop)
    }

    protected fun inputWordKey(word: InputWord, level: Int, c: Consumer<InputWordKey.Builder>): InputWordKey {
        val color = key_input_word_level_colors[level]

        return InputWordKey.build { b ->
            b.word(word).color(color)
            c.accept(b)
        }
    }

    protected fun symbolKey(symbol: Symbol, level: Int): SymbolKey {
        val color = key_input_word_level_colors[level]

        return SymbolKey.build { b -> b.symbol(symbol).color(color) }
    }

    // ======================= End: 按键 =======================

    // ======================= Start: X Pad 按键 =======================

    /** 创建以[初始][createXPadKey]的 [XPadKey] 为中心的按键布局 */
    protected fun createXPadGrid(): Array<Array<Key?>> {
        return createXPadGrid(createXPadKey()!!)
    }

    /** 创建以 [XPadKey] 为中心的按键布局 */
    protected fun createXPadGrid(xPadKey: XPadKey): Array<Array<Key?>> {
        return arrayOf(
            arrayOf(
                ctrlKey(CtrlKey.Type.Switch_HandMode),
                //
                null, null, null, null, null, null,
                //
                null,
            ),
            arrayOf(
                null,
                //
                null, null, null, null, null, null,
                //
                null,
            ),
            arrayOf(
                switcherCtrlKey(Keyboard.Type.Emoji),
                //
                null, null, null, null, null, null,
                //
                ctrlKey(CtrlKey.Type.Backspace),
            ),
            arrayOf(
                switcherCtrlKey(Keyboard.Type.Symbol),
                //
                null, null, null, xPadKey, null, null,
                //
                if (this.config.hasInputs) ctrlKey(CtrlKey.Type.Commit_InputList) else enterCtrlKey(),
            ),
            arrayOf(
                ctrlKey(CtrlKey.Type.RevokeInput) { b -> b.disabled(!this.config.hasRevokableInputsCommit) },
                //
                null, null, null, null, null, null,
                //
                ctrlKey(CtrlKey.Type.Space),
            ),
        )
    }

    /** 创建初始状态的 XPad 按键 */
    protected open fun createXPadKey(): XPadKey? {
        return null
    }

    /**
     * @param zone_2_keys
     *         按键布局规则：<ul>
     *         <li>拇指遮挡部分不放置或少放置输入按键，最好仅放置不常用的空格或回删等功能按键；</li>
     *         <li>常用输入按键尽可能放置在辐射轴线的第一的位置，且按顺时针输入为最佳方向；</li>
     *         <li>数字类按键最好全部向顺时针方向输入，以便于顺畅地连续输入。其余符号按键向逆时针方向输入；</li>
     *         <li>按键均往辐射轴线的外侧排列，以留下更多的视觉空间，从而降低手指遮挡概率；</li>
     *         </ul>
     */
    protected fun xPadKey(activeKeyboard: Keyboard.Type, zone_2_keys: Array<Array<Array<Key?>>>): XPadKey {
        val zone_1_keys: Array<Key?> = arrayOf(
            switcherCtrlKey(Keyboard.Type.Latin, R.drawable.ic_latin) { b ->
                b.disabled(activeKeyboard == Keyboard.Type.Latin)
            },
            switcherCtrlKey(Keyboard.Type.Pinyin, R.drawable.ic_pinyin) { b ->
                b.disabled(activeKeyboard == Keyboard.Type.Pinyin)
            },
            switcherCtrlKey(Keyboard.Type.Number, R.drawable.ic_number) { b ->
                b.disabled(activeKeyboard == Keyboard.Type.Number)
            },
            null,
            null,
            switcherCtrlKey(Keyboard.Type.Math, R.drawable.ic_math) { b ->
                b.disabled(activeKeyboard == Keyboard.Type.Math)
            },
        )

        return XPadKey.build { b ->
            b.zone_0_key(ctrlKey(CtrlKey.Type.Editor_Cursor_Locator))
                .zone_1_keys(zone_1_keys)
                .zone_2_keys(zone_2_keys)
        }
    }

    // ======================= End: X Pad 按键 =======================

    class GridCoord(
        @JvmField val row: Int,
        @JvmField val column: Int,
        @JvmField val layer: Int,
    )

    companion object {
        /** [CharKey] 按键的配色 */
        @JvmField
        val key_char_color: Key.Color = Key.Color.create(R.attr.key_fg_color, R.attr.key_bg_color)
        /** 特殊的 [CharKey] 按键的配色 */
        @JvmField
        val key_char_special_color: Key.Color = Key.Color.create(
            R.attr.key_special_fg_color, R.attr.key_bg_color
        )
        /** [CharKey.Type.Symbol] 按键的配色 */
        @JvmField
        val key_char_symbol_color: Key.Color = Key.Color.create(
            R.attr.key_char_symbol_fg_color, R.attr.key_bg_color
        )
        /** [CharKey.Type.Emoji] 按键的配色 */
        @JvmField
        val key_char_emoji_color: Key.Color = key_char_symbol_color

        private val key_char_level_0_color = Key.Color.create(R.attr.key_char_level_0_fg_color, R.attr.key_char_level_0_bg_color)
        private val key_char_level_1_color = Key.Color.create(R.attr.key_char_level_1_fg_color, R.attr.key_char_level_1_bg_color)
        private val key_char_level_2_color = Key.Color.create(R.attr.key_char_level_2_fg_color, R.attr.key_char_level_2_bg_color)
        private val key_char_level_3_color = Key.Color.create(R.attr.key_char_level_3_fg_color, R.attr.key_char_level_3_bg_color)
        private val key_char_level_4_color = Key.Color.create(R.attr.key_char_level_4_fg_color, R.attr.key_char_level_4_bg_color)
        private val key_char_level_5_color = Key.Color.create(R.attr.key_char_level_5_fg_color, R.attr.key_char_level_5_bg_color)
        /** OK 按键的样式 */
        private val key_ctrl_ok_style = Key.Style.withIcon(
            R.drawable.ic_right_hand_ok,
            R.drawable.ic_left_hand_ok,
            R.attr.key_bg_color
        )
        /** 文本类控制按键的样式 */
        private val key_ctrl_label_style = Key.Style.withColor(R.attr.key_ctrl_label_fg_color, R.attr.key_bg_color)
        private val key_ctrl_noop_style = Key.Style.withColor(R.attr.key_ctrl_noop_fg_color, R.attr.key_bg_color)

        /** [InputWordKey] 按键的配色 */
        @JvmField
        val key_input_word_level_colors: Array<Key.Color> = arrayOf(
            key_char_level_0_color,
            key_char_level_1_color,
            key_char_level_2_color,
            key_char_level_3_color,
            key_char_level_4_color,
        )

        /** 字母按键调色板 */
        private val char_key_color_palette = HashMap<List<String>, Key.Color>()
        /** 控制按键样式：图标+背景色 */
        private val ctrl_key_styles = HashMap<CtrlKey.Type, Key.Style>()

        init {
            char_key_color_palette[listOf("i", "a", "e", "o", "u", "ü", "v")] = key_char_special_color
            char_key_color_palette[listOf("ch", "sh", "zh")] = key_char_special_color
            char_key_color_palette[listOf("w", "z", "x", "y")] = key_char_color
            char_key_color_palette[listOf("f", "g", "d", "b", "c")] = key_char_color
            char_key_color_palette[listOf("p", "q", "n", "s", "t", "r")] = key_char_color
            char_key_color_palette[listOf("h", "k", "j", "m", "l")] = key_char_color
            char_key_color_palette[listOf("0", "1", "2", "3", "4", "5", "6", "7", "8", "9")] = key_char_special_color

            ctrl_key_styles[CtrlKey.Type.Backspace] = Key.Style.withIcon(R.drawable.ic_backspace, R.attr.key_bg_color)
            ctrl_key_styles[CtrlKey.Type.Space] = Key.Style.withIcon(R.drawable.ic_space, R.attr.key_bg_color)
            ctrl_key_styles[CtrlKey.Type.Enter] = Key.Style.withIcon(R.drawable.ic_new_line, R.attr.key_bg_color)

            ctrl_key_styles[CtrlKey.Type.Commit_InputList] =
                Key.Style.withIcon(R.drawable.ic_commit, R.attr.key_bg_color)
            ctrl_key_styles[CtrlKey.Type.Commit_InputList_Option] = key_ctrl_label_style

            ctrl_key_styles[CtrlKey.Type.Switch_HandMode] = Key.Style.withIcon(
                R.drawable.ic_switch_to_left_hand,
                R.drawable.ic_switch_to_right_hand,
                R.attr.key_bg_color
            )

            ctrl_key_styles[CtrlKey.Type.Toggle_Symbol_Group] = key_ctrl_label_style
            ctrl_key_styles[CtrlKey.Type.Toggle_Emoji_Group] = key_ctrl_label_style

            ctrl_key_styles[CtrlKey.Type.Editor_Cursor_Locator] =
                Key.Style.withIcon(R.drawable.ic_input_cursor, R.attr.key_ctrl_cursor_bg_color)
            ctrl_key_styles[CtrlKey.Type.Editor_Range_Selector] = Key.Style.withIcon(
                R.drawable.ic_right_hand_selection,
                R.drawable.ic_left_hand_selection,
                R.attr.key_ctrl_cursor_bg_color
            )
            ctrl_key_styles[CtrlKey.Type.Exit] = Key.Style.withIcon(
                R.drawable.ic_right_hand_exit,
                R.drawable.ic_left_hand_exit,
                R.attr.key_bg_color
            )

            ctrl_key_styles[CtrlKey.Type.DropInput] = Key.Style.withIcon(R.drawable.ic_trash_can, R.attr.key_bg_color)
            ctrl_key_styles[CtrlKey.Type.ConfirmInput] = Key.Style.withIcon(
                R.drawable.ic_right_hand_ok,
                R.drawable.ic_left_hand_ok,
                R.attr.key_bg_color
            )
            ctrl_key_styles[CtrlKey.Type.RevokeInput] = Key.Style.withIcon(R.drawable.ic_revoke_input, R.attr.key_bg_color)

            ctrl_key_styles[CtrlKey.Type.Toggle_Pinyin_Spell] = key_ctrl_label_style
            ctrl_key_styles[CtrlKey.Type.Filter_PinyinCandidate_by_Spell] = key_ctrl_label_style
            ctrl_key_styles[CtrlKey.Type.Filter_PinyinCandidate_advance] =
                Key.Style.withIcon(R.drawable.ic_filter_empty, R.attr.key_bg_color)
            ctrl_key_styles[CtrlKey.Type.Confirm_PinyinCandidate_Filter] = Key.Style.withIcon(
                R.drawable.ic_right_hand_ok,
                R.drawable.ic_left_hand_ok,
                R.attr.key_bg_color
            )

            ctrl_key_styles[CtrlKey.Type.NoOp] = key_ctrl_noop_style
            ctrl_key_styles[CtrlKey.Type.Edit_Editor] = key_ctrl_label_style
        }
    }
}