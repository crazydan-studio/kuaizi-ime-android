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
import org.crazydan.studio.app.ime.kuaizi.core.key.CharKey
import org.crazydan.studio.app.ime.kuaizi.core.key.CtrlKey
import org.crazydan.studio.app.ime.kuaizi.core.key.XPadKey
import org.crazydan.studio.app.ime.kuaizi.core.keyboard.KeyTable
import org.crazydan.studio.app.ime.kuaizi.core.keyboard.KeyTableConfig
import org.crazydan.studio.app.ime.kuaizi.core.keyboard.PinyinKeyboard
import org.crazydan.studio.app.ime.kuaizi.dict.PinyinCharsTree
import java.util.ArrayList
import java.util.Arrays
import java.util.Comparator
import java.util.Objects
import java.util.function.Consumer

/**
 * [Keyboard.Type.Pinyin] 的按键布局
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-08-30
 */
open class PinyinKeyTable protected constructor(config: KeyTableConfig) : KeyTable(config) {

    override fun initGrid(): Array<Array<Key?>> {
        return arrayOfNulls<Array<Key?>>(6).map { arrayOfNulls<Key>(8) }.toTypedArray()
    }

    /** 创建 [PinyinKeyboard] 按键 */
    fun createGrid(): Array<Array<Key?>> {
        if (this.config.xInputPadEnabled) {
            return createXPadGrid()
        }

        return createFullKeyGrid()
    }

    override fun createXPadKey(): XPadKey? {
        val zone_2_keys = createXPadZone2Keys()
        return xPadKey(Keyboard.Type.Pinyin, zone_2_keys)
    }

    /** 创建全按键布局 */
    open fun createFullKeyGrid(): Array<Array<Key?>> {
        return arrayOf(
            arrayOf(
                ctrlKey(CtrlKey.Type.Switch_HandMode),
                // 😂
                emojiKey("\uD83D\uDE02"),
                symbolKey("！", "!"),
                level0CharKey("ü", "v", "V"),
                level0CharKey("i", "I"),
                level0CharKey("u", "U"),
                level0CharKey("o", "O"),
                level0CharKey("j", "J"),
            ),
            arrayOf(
                switcherCtrlKey(Keyboard.Type.Math),
                symbolKey("？", "?"),
                level0CharKey("d", "D"),
                level0CharKey("m", "M"),
                level0CharKey("x", "X"),
                level0CharKey("q", "Q"),
                level0CharKey("a", "A"),
                ctrlKey(CtrlKey.Type.Backspace),
            ),
            arrayOf(
                switcherCtrlKey(Keyboard.Type.Latin),
                // 😄
                emojiKey("\uD83D\uDE04"),
                symbolKey("；", ";"),
                level0CharKey("b", "B"),
                level0CharKey("l", "L"),
                level0CharKey("y", "Y"),
                level0CharKey("p", "P"),
                level0CharKey("e", "E"),
            ),
            arrayOf(
                switcherCtrlKey(Keyboard.Type.Emoji),
                symbolKey("：", ":"),
                level0CharKey("s", "S"),
                level0CharKey("t", "T"),
                ctrlKey(CtrlKey.Type.Editor_Cursor_Locator),
                level0CharKey("r", "R"),
                level0CharKey("h", "H"),
                if (this.config.hasInputs) ctrlKey(CtrlKey.Type.Commit_InputList) else enterCtrlKey(),
            ),
            arrayOf(
                switcherCtrlKey(Keyboard.Type.Symbol),
                // 😉
                emojiKey("\uD83D\uDE09"),
                symbolKey("。", "."),
                level0CharKey("c", "C"),
                level0CharKey("z", "Z"),
                level0CharKey("f", "F"),
                level0CharKey("n", "N"),
                level0CharKey("k", "K"),
            ),
            arrayOf(
                ctrlKey(CtrlKey.Type.RevokeInput) { b -> b.disabled(!this.config.hasRevokableInputsCommit) },
                symbolKey("，", ","),
                level0CharKey("sh", "Sh", "SH"),
                level0CharKey("ch", "Ch", "CH"),
                level0CharKey("zh", "Zh", "ZH"),
                level0CharKey("g", "G"),
                level0CharKey("w", "W"),
                ctrlKey(CtrlKey.Type.Space),
            ),
        )
    }

    /** 创建拼音后继字母第 1/2 级按键 */
    open fun createNextCharKeys(
        charsTree: PinyinCharsTree,
        level0Char: String, level1Char: String?, level2Char: String?,
        level2NextChars: Map<Int, List<String>>,
    ): Array<Array<Key?>> {
        val level0CharsTree = charsTree.getChild(level0Char)
        if (level0CharsTree == null) {
            return createEmptyGrid()
        }

        // 在初始键盘上显隐按键
        val gridKeys = createGrid()

        fillLevel1NextCharKeys(gridKeys, level0CharsTree, level0Char, level1Char)
        fillLevel2NextCharKeys(gridKeys, level0Char, level1Char, level2Char, level2NextChars)

        return gridKeys
    }

    /** 向 <code>gridKeys</code> 填充拼音[第一级][CharKey.Level.level_1]后继按键 */
    protected fun fillLevel1NextCharKeys(
        gridKeys: Array<Array<Key?>>, level0CharsTree: PinyinCharsTree,
        level0Char: String, level1Char: String?,
    ) {
        // Note: 第 1 级后继按键与键盘初始按键位置保持一致
        for (i in gridKeys.indices) {
            for (j in gridKeys[i].indices) {
                val key = gridKeys[i][j]

                gridKeys[i][j] = noopCtrlKey()
                if (key !is CharKey) {
                    continue
                }

                var nextChar = key.value!!
                val child = level0CharsTree.getChild(nextChar)
                if (child == null) {
                    continue
                }

                if (!child.isPinyin() && child.countChild() == 1) {
                    nextChar = child.getNextChars()[0]
                }

                val disabled = Objects.equals(level1Char, nextChar)
                val nextCharKey = level1CharKey(nextChar) { b -> b.disabled(disabled) }

                if (level0Char == "h" && nextChar == "m") {
                    gridKeys[0][7] = nextCharKey
                } else if (level0Char == "h" && nextChar == "ng") {
                    gridKeys[1][7] = nextCharKey
                } else if (level0Char == "e" && nextChar == "r") {
                    gridKeys[2][5] = nextCharKey
                } else if (level0Char == "e" && nextChar == "i") {
                    gridKeys[1][5] = nextCharKey
                } else {
                    gridKeys[i][j] = nextCharKey
                }
            }
        }
    }

    /** 向 <code>gridKeys</code> 填充拼音[第二级][CharKey.Level.level_2]后继按键 */
    protected fun fillLevel2NextCharKeys(
        gridKeys: Array<Array<Key?>>,
        level0Char: String, level1Char: String?, level2Char: String?,
        level2NextChars: Map<Int, List<String>>,
    ) {
        // 统计按键总数，小于一定数量的，单独布局
        if (level2NextChars.size <= 2) {
            val keys = ArrayList<String>()
            level2NextChars.keys
                .sorted()
                .forEach { keyLength -> keys.addAll(level2NextChars[keyLength]!!) }

            val keyAmountCoords = getLevel2KeyCoordsByKeyAmount(keys.size)

            if (keyAmountCoords != null) {
                fillNextCharGridKeys(gridKeys, keyAmountCoords, keys, level0Char, level2Char)
                return
            }
        }

        // 在指定可用位置创建第 2 级字母按键
        level2NextChars.forEach { keyLength, keys ->
            val keyCoords = getLevel2KeyCoords(keyLength)
            fillNextCharGridKeys(gridKeys, keyCoords, keys, level0Char, level2Char)
        }
    }

    /** 按指定坐标 <code>keyCoords</code> 向 <code>gridKeys</code> 填充按键 <code>keys</code> */
    protected fun fillNextCharGridKeys(
        gridKeys: Array<Array<Key?>>, keyCoords: Array<GridCoord>, keys: List<String>, level0Char: String, level2Char: String?
    ) {
        val diff = keyCoords.size - keys.size

        for (i in keys.indices) {
            val text = keys[i]
            // 确保按键靠底部进行放置
            val keyCoord = keyCoords[i + diff]

            val disabled = Objects.equals(level2Char, text)
            val key = level2CharKey(level0Char, text) { b -> b.disabled(disabled) }

            fillGridKeyByCoord(gridKeys, keyCoord, key)
        }
    }

    /** 以韵母作为起始字母，按行创建指定声母（<code>level0Char</code>）的全部拼音组合按键 */
    fun createFullCharKeys(charsTree: PinyinCharsTree, level0Char: String): Array<Array<Key?>> {
        val gridKeys = createEmptyGrid()

        val charOrders = arrayOf("m", "n", "g", "a", "o", "e", "i", "u", "ü")

        val level0CharsTree = charsTree.getChild(level0Char)
        if (level0CharsTree == null) {
            return createGrid()
        }

        val restCharList = ArrayList<String>()
        if (level0CharsTree.isPinyin()) {
            // 单音节拼音的后继始终为空字符
            restCharList.add("")
        }

        for (order in charOrders) {
            val child = level0CharsTree.getChild(order)
            if (child == null) {
                continue
            }

            restCharList.addAll(child.getAllPinyinChars())
        }
        // 再按字符长度升序排列
        restCharList.sortWith(Comparator { a, b -> a.length - b.length })

        val gridCoords = getFullCharKeyCoords()
        for (i in restCharList.indices) {
            val restChar = restCharList[i]
            val keyCoord = gridCoords[i]

            val key = level2CharKey(level0Char, restChar)
            fillGridKeyByCoord(gridKeys, keyCoord, key)
        }

        return gridKeys
    }

    /** 创建 X 型输入的拼音后继字母第 1/2 级按键 */
    fun createXPadNextCharKeys(
        charsTree: PinyinCharsTree,
        level0Char: String, level1Char: String?,
        level2NextChars: Map<Int, List<String>>,
    ): Array<Array<Key?>> {
        // Note: 不能够先构建初始 XPadKey，再在其上直接修改分区按键，
        // 这会导致只读的 XPadKey 的 hash 值与构建时的不一致
        val zone_2_keys = createXPadZone2Keys()

        when (level0Char) {
            // Note: a e o 的后继仅需占用不会被作为拼音起始字母的按键位置，
            // 其余按键均保持不变，以支持连续输入下一个拼音
            "a" -> {
                // a ai an ao ang
                zone_2_keys[4][1][0] = levelFinalCharKey("ai")
                zone_2_keys[4][1][1] = levelFinalCharKey("ao")
                zone_2_keys[4][1][2] = levelFinalCharKey("an")
                zone_2_keys[5][0][2] = levelFinalCharKey("ang")

                return createXPadGrid(zone_2_keys)
            }
            "e" -> {
                // e ei en er eng
                zone_2_keys[4][1][0] = levelFinalCharKey("ei")
                zone_2_keys[4][1][1] = levelFinalCharKey("er")
                zone_2_keys[4][1][2] = levelFinalCharKey("en")
                zone_2_keys[5][0][2] = levelFinalCharKey("eng")

                return createXPadGrid(zone_2_keys)
            }
            "o" -> {
                // o ou
                zone_2_keys[4][1][0] = levelFinalCharKey("ou")
                zone_2_keys[4][1][1] = null
                zone_2_keys[4][1][2] = null

                return createXPadGrid(zone_2_keys)
            }
            // Note：对 m 的单音节拼音提供连续输入支持
            "m" -> {
                // m ma me mi mo mu
                zone_2_keys[5][0][2] = levelFinalCharKey("m")
            }
            "h" -> {
                // hm hng ha he hu
                zone_2_keys[3][1][2] = levelFinalCharKey("hm")
                zone_2_keys[5][0][2] = levelFinalCharKey("hng")
            }
            // Note：因为可用按键位不足，故而 n 的单音节拼音只能通过释放手指输入，
            // 无法连续输入，或者以 ng 替代，因为二者的候选字是一样的
            "n" -> {
                // n ng na ne ni nu nü
                zone_2_keys[3][1][2] = levelFinalCharKey("ng")
            }
        }

        if (level1Char == null) {
            val level0CharsTree = charsTree.getChild(level0Char)
            if (level0CharsTree == null) {
                return createXPadGrid(zone_2_keys)
            }

            for (i in zone_2_keys.indices) {
                val zone_2_key = zone_2_keys[i]

                for (j in zone_2_key.indices) {
                    val keys = zone_2_key[j]
                    // Note: 第 1 级后继按键与键盘初始按键位置保持一致
                    for (k in keys.indices) {
                        val key = keys[k]!!

                        // 右下角的功能和符号按键保持不动
                        if (i + j == 1) {
                            continue
                        } else if ((key as CharKey).level != CharKey.Level.level_final) {
                            keys[k] = null
                        }

                        val nextChar = key.value!!
                        val child = level0CharsTree.getChild(nextChar)
                        if (child == null) {
                            continue
                        }

                        // 忽略已单独布局的后继字母按键
                        if ((level0Char == "h"
                                && (nextChar == "m" || nextChar == "n"))
                            || (level0Char == "n" && nextChar == "g")
                        ) {
                            continue
                        }

                        // 双音节拼音放置在第 4 分区的左右两边的轴线外侧
                        if (child.isPinyin()) {
                            val layer = if (j == 0) i - 1 else i + 1
                            val row = if (j == 0) j + 1 else j - 1

                            val finalChar = level0CharsTree.value + child.value
                            zone_2_keys[layer][row][k] = levelFinalCharKey(finalChar)
                        }

                        // 若第 2 级后继只有一个拼音，则直接放置
                        if (child.countChild() == 1) {
                            val next = child.getNextChars()[0]
                            keys[k] = level2CharKey("", next)
                        } else if (child.countChild() > 1) {
                            keys[k] = level1CharKey(nextChar)
                        }
                    }
                }
            }
        } else {
            for (i in zone_2_keys.indices) {
                val zone_2_key = zone_2_keys[i]
                for (j in zone_2_key.indices) {
                    // 右下角的功能和符号按键保持不动
                    if (i + j == 1) {
                        continue
                    }

                    val keys = zone_2_key[j]
                    Arrays.fill(keys, null)
                }
            }

            // 在指定可用位置创建第 2 级字母按键
            level2NextChars.forEach { keyLength, keys ->
                val keyCoords = getXPadLevel2KeyCoords(keyLength)
                for (i in keys.indices) {
                    val text = keys[i]
                    val keyCoord = keyCoords[i]
                    val layer = keyCoord.layer

                    val key = level2CharKey("", text)
                    fillGridKeyByCoord(zone_2_keys[layer], keyCoord, key)
                }
            }
        }

        return createXPadGrid(zone_2_keys)
    }

    fun level0CharKey(ch: String, vararg replacements: String): CharKey {
        return alphabetKey(ch, *replacements)
    }

    fun level1CharKey(ch: String): CharKey {
        return level1CharKey(ch, CharKey.Builder.noop)
    }

    fun level1CharKey(ch: String, c: Consumer<CharKey.Builder>): CharKey {
        return alphabetKey(ch) { b ->
            b.level(CharKey.Level.level_1).color(KeyTable.key_char_special_color)
            c.accept(b)
        }
    }

    fun levelFinalCharKey(ch: String): CharKey {
        return alphabetKey(ch) { b -> b.level(CharKey.Level.level_final).color(KeyTable.key_char_special_color) }
    }

    fun level2CharKey(level0Char: String, level2Char: String): CharKey {
        return level2CharKey(level0Char, level2Char, CharKey.Builder.noop)
    }

    fun level2CharKey(level0Char: String, level2Char: String, c: Consumer<CharKey.Builder>): CharKey {
        val label = level0Char + level2Char

        return alphabetKey(level2Char) { b ->
            b.level(CharKey.Level.level_2).label(label).color(KeyTable.key_char_color)
            c.accept(b)
        }
    }

    /** 获取拼音[第二级][CharKey.Level.level_2]按键坐标 */
    private fun getLevel2KeyCoords(keyLength: Int): Array<GridCoord> {
        return if (keyLength <= 2) {
            // Note：特定韵母组成的 2 个字母的音节数不会超过 4 个
            arrayOf(
                coord(2, 2), coord(3, 2),
                //
                coord(4, 3), coord(5, 3),
            )
        } else if (keyLength == 3) {
            // Note：特定韵母组成的 3 个字母的音节数不会超过 3 个
            arrayOf(
                coord(3, 1), coord(4, 2),
                //
                coord(5, 2),
            )
        } else {
            arrayOf(
                coord(3, 3), coord(4, 4),
            )
        }
    }

    /** 获取拼音[第二级][CharKey.Level.level_2]按键坐标 */
    private fun getLevel2KeyCoordsByKeyAmount(keyAmount: Int): Array<GridCoord>? {
        if (keyAmount <= 2) {
            return arrayOf(
                coord(3, 3), coord(4, 4),
            )
        } else {
            return when (keyAmount) {
                3 -> arrayOf(
                    coord(3, 3), coord(4, 4),
                    //
                    coord(4, 3),
                )
                4 -> arrayOf(
                    //
                    coord(3, 3), coord(4, 4),
                    //
                    coord(4, 3), coord(5, 3),
                )
                5 -> arrayOf(
                    //
                    coord(3, 3), coord(4, 4),
                    //
                    coord(4, 3), coord(5, 3),
                    //
                    coord(3, 2),
                )
                else -> null
            }
        }
    }

    private fun getFullCharKeyCoords(): Array<GridCoord> {
        return arrayOf(
            // row 0
            coord(0, 7), coord(0, 6),
            //
            coord(0, 5), coord(0, 4),
            //
            coord(0, 3),
            // row 1
            coord(1, 7), coord(1, 6),
            //
            coord(1, 5), coord(1, 4),
            //
            coord(1, 3),
            // row 2
            coord(2, 7), coord(2, 6),
            //
            coord(2, 5), coord(2, 4),
            //
            coord(2, 3),
            // row 3
            coord(3, 7), coord(3, 6),
            //
            coord(3, 5), coord(3, 4),
            //
            coord(3, 3),
            // row 4
            coord(4, 7), coord(4, 6),
            //
            coord(4, 5), coord(4, 4),
            //
            coord(4, 3),
            // row 5
            coord(5, 7), coord(5, 6),
            //
            coord(5, 5), coord(5, 4),
            //
            coord(5, 3),
        )
    }

    /** 获取 X 型输入的拼音[第二级][CharKey.Level.level_2]按键坐标 */
    private fun getXPadLevel2KeyCoords(keyLength: Int): Array<GridCoord> {
        return if (keyLength <= 2) {
            // Note：特定韵母组成的 2 个字母的音节数不会超过 4 个
            arrayOf(
                coord(0, 0, 4), coord(1, 0, 4),
                coord(0, 1, 4), coord(1, 1, 4),
                coord(0, 2, 4), coord(1, 2, 4),
            )
        } else if (keyLength == 3) {
            // Note：特定韵母组成的 3 个字母的音节数不会超过 3 个
            arrayOf(
                coord(1, 0, 3), coord(1, 1, 3), coord(1, 2, 3),
            )
        } else {
            arrayOf(
                coord(0, 0, 5), coord(0, 1, 5), coord(0, 2, 5),
            )
        }
    }

    private fun createXPadGrid(zone_2_keys: Array<Array<Array<Key?>>>): Array<Array<Key?>> {
        val xPadKey = xPadKey(Keyboard.Type.Pinyin, zone_2_keys)

        return createXPadGrid(xPadKey)
    }

    /** 创建 XPad 第 2 区的按键 */
    private fun createXPadZone2Keys(): Array<Array<Array<Key?>>> {
        // 声母频率: https://www.zhihu.com/question/23111438/answer/559582999
        return arrayOf(
            arrayOf(
                arrayOf(level0CharKey("g"), level0CharKey("f"), level0CharKey("p")),
                arrayOf(
                    symbolKey("。"), ctrlKey(CtrlKey.Type.Space), ctrlKey(CtrlKey.Type.Backspace)
                ),
            ),
            arrayOf(
                arrayOf(
                    symbolKey("，", "；"), symbolKey("？", "："), symbolKey("！", "、")
                ),
                arrayOf(level0CharKey("d"), level0CharKey("b"), level0CharKey("t")),
            ),
            arrayOf(
                arrayOf(level0CharKey("y"), level0CharKey("h"), level0CharKey("r")),
                arrayOf(level0CharKey("l"), level0CharKey("m"), level0CharKey("n")),
            ),
            arrayOf(
                arrayOf(level0CharKey("z"), level0CharKey("s"), level0CharKey("c")),
                arrayOf(level0CharKey("sh"), level0CharKey("zh"), level0CharKey("ch")),
            ),
            arrayOf(
                arrayOf(level0CharKey("e"), level0CharKey("a"), level0CharKey("o")),
                arrayOf(level0CharKey("i"), level0CharKey("u"), level0CharKey("ü")),
            ),
            arrayOf(
                arrayOf(level0CharKey("j"), level0CharKey("w"), symbolKey("～")),
                arrayOf(level0CharKey("x"), level0CharKey("q"), level0CharKey("k")),
            ),
        )
    }

    companion object {
        @JvmStatic
        fun create(config: KeyTableConfig): PinyinKeyTable {
            return PinyinKeyTable(config)
        }
    }
}