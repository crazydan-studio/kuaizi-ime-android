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

import org.crazydan.studio.app.ime.kuaizi.common.utils.CollectionUtils
import org.crazydan.studio.app.ime.kuaizi.core.Key
import org.crazydan.studio.app.ime.kuaizi.core.Keyboard
import org.crazydan.studio.app.ime.kuaizi.core.key.CtrlKey
import org.crazydan.studio.app.ime.kuaizi.core.keyboard.KeyTableConfig
import org.crazydan.studio.app.ime.kuaizi.dict.PinyinCharsTree
import java.util.ArrayList
import java.util.HashMap
import java.util.Objects

/**
 * [Keyboard.Type.Pinyin] 的按键布局 v2 版
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2025-03-30
 */
class PinyinKeyTableV2 protected constructor(config: KeyTableConfig) : PinyinKeyTable(config) {

    override fun createFullKeyGrid(): Array<Array<Key?>> {
        return arrayOf(
            arrayOf(
                ctrlKey(CtrlKey.Type.Switch_HandMode),
                // 😂
                emojiKey("\uD83D\uDE02"),
                symbolKey("！", "!"),
                level0CharKey("ü", "v", "V"),
                level0CharKey("i", "I"),
                level0CharKey("s", "S"),
                level0CharKey("c", "C"),
                level0CharKey("r", "R"),
            ),
            arrayOf(
                switcherCtrlKey(Keyboard.Type.Math),
                symbolKey("？", "?"),
                level0CharKey("u", "U"),
                level0CharKey("a", "A"),
                level0CharKey("k", "K"),
                level0CharKey("ch", "Ch", "CH"),
                level0CharKey("z", "Z"),
                ctrlKey(CtrlKey.Type.Backspace),
            ),
            arrayOf(
                switcherCtrlKey(Keyboard.Type.Latin),
                // 😄
                emojiKey("\uD83D\uDE04"),
                symbolKey("；", ";"),
                level0CharKey("o", "O"),
                level0CharKey("e", "E"),
                level0CharKey("g", "G"),
                level0CharKey("zh", "Zh", "ZH"),
                level0CharKey("sh", "Sh", "SH"),
            ),
            arrayOf(
                switcherCtrlKey(Keyboard.Type.Emoji),
                symbolKey("：", ":"),
                level0CharKey("f", "F"),
                level0CharKey("m", "M"),
                ctrlKey(CtrlKey.Type.Editor_Cursor_Locator),
                level0CharKey("h", "H"),
                level0CharKey("t", "T"),
                if (this.config.hasInputs) ctrlKey(CtrlKey.Type.Commit_InputList) else enterCtrlKey(),
            ),
            arrayOf(
                switcherCtrlKey(Keyboard.Type.Symbol),
                // 😉
                emojiKey("\uD83D\uDE09"),
                symbolKey("。", "."),
                level0CharKey("w", "W"),
                level0CharKey("b", "B"),
                level0CharKey("j", "J"),
                level0CharKey("l", "L"),
                level0CharKey("d", "D"),
            ),
            arrayOf(
                ctrlKey(CtrlKey.Type.RevokeInput) { b -> b.disabled(!this.config.hasRevokableInputsCommit) },
                symbolKey("，", ","),
                level0CharKey("p", "P"),
                level0CharKey("q", "Q"),
                level0CharKey("x", "X"),
                level0CharKey("n", "N"),
                level0CharKey("y", "Y"),
                ctrlKey(CtrlKey.Type.Space),
            ),
        )
    }

    override fun createNextCharKeys(
        charsTree: PinyinCharsTree,
        level0Char: String, level1Char: String?, level2Char: String?,
        level2NextChars: Map<Int, List<String>>,
    ): Array<Array<Key?>> {
        val level0CharsTree = charsTree.getChild(level0Char)
        if (level0CharsTree == null) {
            return createEmptyGrid()
        }

        val gridKeys = createEmptyGrid()

        var finalLevel1Char = level1Char
        if (finalLevel1Char == null) {
            finalLevel1Char = ""
        }

        val level1KeyCoords = HashMap<String, GridCoord>()
        val level2KeyCoords = HashMap<String, GridCoord>()
        if (CollectionUtils.contains(arrayOf("sh", "zh", "ch", "z", "r", "c", "s"), level0Char)) {

            level1KeyCoords["i"] = coord(4, 5)
            level1KeyCoords["a"] = coord(4, 4)
            level1KeyCoords["e"] = coord(3, 4)
            level1KeyCoords["u"] = coord(2, 4)
            level1KeyCoords["o"] = coord(5, 4)

            when (finalLevel1Char) {
                "a" -> {
                    level2KeyCoords["ai"] = coord(3, 3)
                    level2KeyCoords["ao"] = coord(4, 3)
                    level2KeyCoords["an"] = coord(3, 2)
                    level2KeyCoords["ang"] = coord(5, 2)
                }
                "e" -> {
                    level2KeyCoords["ei"] = coord(1, 4)
                    level2KeyCoords["en"] = coord(2, 5)
                    level2KeyCoords["eng"] = coord(1, 5)
                }
                "u" -> {
                    level2KeyCoords["ui"] = coord(1, 2)
                    level2KeyCoords["uo"] = coord(2, 3)
                    level2KeyCoords["un"] = coord(1, 3)
                    level2KeyCoords["ua"] = coord(0, 3)
                    level2KeyCoords["uai"] = coord(0, 4)
                    level2KeyCoords["uan"] = coord(1, 4)
                    level2KeyCoords["uang"] = coord(0, 5)
                }
                "o" -> {
                    level2KeyCoords["ou"] = coord(5, 3)
                    level2KeyCoords["ong"] = coord(5, 2)
                }
            }
        } else if (CollectionUtils.contains(arrayOf("t", "l", "n", "d", "y"), level0Char)) {

            level1KeyCoords["e"] = coord(2, 6)
            level1KeyCoords["a"] = coord(3, 4)
            level1KeyCoords["i"] = coord(2, 5)
            level1KeyCoords["o"] = coord(2, 7)
            level1KeyCoords["u"] = coord(4, 4)

            if (CollectionUtils.contains(arrayOf<Any?>("n", "l"), level0Char)) {
                level1KeyCoords["ü"] = coord(5, 4)
            }
            if ("n" == level0Char) {
                level1KeyCoords["g"] = coord(3, 6)
            }

            when (finalLevel1Char) {
                "e" -> {
                    level2KeyCoords["ei"] = coord(1, 5)
                    level2KeyCoords["en"] = coord(0, 6)
                    level2KeyCoords["eng"] = coord(1, 6)
                }
                "a" -> {
                    level2KeyCoords["ai"] = coord(2, 3)
                    level2KeyCoords["ao"] = coord(2, 4)
                    level2KeyCoords["an"] = coord(3, 3)
                    level2KeyCoords["ang"] = coord(3, 2)
                }
                "i" -> {
                    level2KeyCoords["ie"] = coord(1, 4)
                    level2KeyCoords["iu"] = coord(1, 2)
                    level2KeyCoords["in"] = coord(0, 5)
                    level2KeyCoords["ing"] = coord(1, 5)
                    level2KeyCoords["ia"] = coord(2, 3)
                    level2KeyCoords["iao"] = coord(2, 4)
                    level2KeyCoords["ian"] = coord(0, 4)
                    level2KeyCoords["iang"] = coord(1, 3)
                }
                "o" -> {
                    level2KeyCoords["ou"] = coord(1, 7)
                    level2KeyCoords["ong"] = coord(1, 6)
                }
                "u" -> {
                    level2KeyCoords["uo"] = coord(2, 3)
                    level2KeyCoords["ue"] = coord(4, 3)
                    level2KeyCoords["ui"] = coord(4, 3)
                    level2KeyCoords["un"] = coord(3, 3)
                    level2KeyCoords["uan"] = coord(3, 2)
                }
                "ü" -> {
                    level2KeyCoords["üe"] = coord(5, 3)
                }
            }
        } else if (CollectionUtils.contains(arrayOf("k", "g", "h"), level0Char)) {

            level1KeyCoords["a"] = coord(2, 4)
            level1KeyCoords["o"] = coord(3, 3)
            level1KeyCoords["u"] = coord(3, 4)
            level1KeyCoords["e"] = coord(4, 5)
            level1KeyCoords["ng"] = coord(4, 6)
            level1KeyCoords["m"] = coord(3, 7)

            when (finalLevel1Char) {
                "a" -> {
                    level2KeyCoords["ai"] = coord(1, 3)
                    level2KeyCoords["ao"] = coord(1, 4)
                    level2KeyCoords["an"] = coord(2, 5)
                    level2KeyCoords["ang"] = coord(1, 5)
                }
                "o" -> {
                    level2KeyCoords["ou"] = coord(4, 4)
                    level2KeyCoords["ong"] = coord(4, 3)
                }
                "u" -> {
                    level2KeyCoords["un"] = coord(1, 4)
                    level2KeyCoords["ui"] = coord(2, 5)
                    level2KeyCoords["uo"] = coord(1, 5)
                    level2KeyCoords["ua"] = coord(3, 5)
                    level2KeyCoords["uai"] = coord(2, 6)
                    level2KeyCoords["uan"] = coord(3, 6)
                    level2KeyCoords["uang"] = coord(2, 7)
                }
                "e" -> {
                    level2KeyCoords["en"] = coord(5, 5)
                    level2KeyCoords["eng"] = coord(5, 4)
                }
            }
        } else if (CollectionUtils.contains(arrayOf("f", "m", "w", "b", "p"), level0Char)) {

            level1KeyCoords["i"] = coord(2, 4)
            level1KeyCoords["e"] = coord(3, 4)
            level1KeyCoords["a"] = coord(3, 5)
            level1KeyCoords["u"] = coord(4, 5)
            level1KeyCoords["o"] = coord(4, 6)

            when (finalLevel1Char) {
                "i" -> {
                    level2KeyCoords["iu"] = coord(2, 3)
                    level2KeyCoords["ie"] = coord(1, 3)
                    level2KeyCoords["ian"] = coord(1, 4)
                    level2KeyCoords["iao"] = coord(1, 5)
                    level2KeyCoords["in"] = coord(2, 5)
                    level2KeyCoords["ing"] = coord(2, 6)
                }
                "e" -> {
                    level2KeyCoords["ei"] = coord(3, 3)
                    level2KeyCoords["en"] = coord(4, 4)
                    level2KeyCoords["eng"] = coord(5, 3)
                }
                "a" -> {
                    level2KeyCoords["ai"] = coord(2, 5)
                    level2KeyCoords["ao"] = coord(2, 6)
                    level2KeyCoords["an"] = coord(3, 6)
                    level2KeyCoords["ang"] = coord(2, 7)
                }
                "o" -> {
                    level2KeyCoords["ou"] = coord(5, 5)
                }
            }
        } else if (CollectionUtils.contains(arrayOf("j", "x", "q"), level0Char)) {

            level1KeyCoords["i"] = coord(3, 4)
            level1KeyCoords["u"] = coord(4, 6)

            when (finalLevel1Char) {
                "i" -> {
                    level2KeyCoords["iu"] = coord(3, 3)
                    level2KeyCoords["ie"] = coord(2, 4)
                    level2KeyCoords["iong"] = coord(1, 4)
                    level2KeyCoords["in"] = coord(2, 5)
                    level2KeyCoords["ing"] = coord(1, 5)
                    level2KeyCoords["ia"] = coord(3, 5)
                    level2KeyCoords["iao"] = coord(2, 6)
                    level2KeyCoords["ian"] = coord(3, 6)
                    level2KeyCoords["iang"] = coord(2, 7)
                }
                "u" -> {
                    level2KeyCoords["ue"] = coord(3, 5)
                    level2KeyCoords["un"] = coord(4, 5)
                    level2KeyCoords["uan"] = coord(5, 5)
                }
            }
        } else if (CollectionUtils.contains(arrayOf("a", "o", "e"), level0Char)) {

            when (level0Char) {
                "e" -> {
                    level1KeyCoords["i"] = coord(0, 4)
                    level1KeyCoords["r"] = coord(1, 4)
                    level1KeyCoords["n"] = coord(3, 3)
                    level1KeyCoords["ng"] = coord(4, 3)
                }
                "a" -> {
                    level1KeyCoords["i"] = coord(0, 4)
                    level1KeyCoords["o"] = coord(2, 3)
                    level1KeyCoords["n"] = coord(3, 3)
                    level1KeyCoords["ng"] = coord(4, 3)
                }
                "o" -> {
                    level1KeyCoords["u"] = coord(1, 2)
                }
            }
        }

        val disabledLevel1Char = finalLevel1Char
        level1KeyCoords.forEach { ch, c ->
            val disabled = Objects.equals(disabledLevel1Char, ch)
            val key = level1CharKey(ch) { b -> b.disabled(disabled) }

            fillGridKeyByCoord(gridKeys, c, key)
        }

        val level2KeyChars = ArrayList<String>()
        level2NextChars.forEach { _, chars ->
            level2KeyChars.addAll(chars)
        }
        level2KeyCoords.forEach { ch, c ->
            if (!level2KeyChars.contains(ch)) {
                return@forEach
            }

            val disabled = Objects.equals(level2Char, ch)
            val key = level2CharKey("", ch) { b -> b.disabled(disabled) }

            fillGridKeyByCoord(gridKeys, c, key)
        }

        return gridKeys
    }

    companion object {
        @JvmStatic
        fun create(config: KeyTableConfig): PinyinKeyTableV2 {
            return PinyinKeyTableV2(config)
        }
    }
}