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
import org.crazydan.studio.app.ime.kuaizi.core.keyboard.LatinKeyboard
import java.util.function.Consumer

/**
 * [Keyboard.Type.Latin] 的按键布局
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-08-30
 */
class LatinKeyTable protected constructor(config: KeyTableConfig) : KeyTable(config) {

    override fun initGrid(): Array<Array<Key?>> {
        return arrayOfNulls<Array<Key?>>(6).map { arrayOfNulls<Key>(8) }.toTypedArray()
    }

    /** 创建 [LatinKeyboard] 按键 */
    fun createGrid(): Array<Array<Key?>> {
        if (this.config.xInputPadEnabled) {
            return createXPadGrid()
        }

        return arrayOf(
            arrayOf(
                ctrlKey(CtrlKey.Type.Switch_HandMode),
                numberKey("5"),
                numberKey("0"),
                alphabetKey("q", "Q"),
                alphabetKey("d", "D"),
                alphabetKey("e", "E"),
                alphabetKey("b", "B"),
                alphabetKey("a", "A"),
            ),
            arrayOf(
                numberKey("6"),
                numberKey("1"),
                alphabetKey("j", "J"),
                alphabetKey("m", "M"),
                alphabetKey("u", "U"),
                alphabetKey("g", "G"),
                alphabetKey("f", "F"),
                ctrlKey(CtrlKey.Type.Backspace),
            ),
            arrayOf(
                switcherCtrlKey(Keyboard.Type.Pinyin),
                numberKey("7"),
                numberKey("2"),
                alphabetKey("o", "O"),
                alphabetKey("n", "N"),
                alphabetKey("h", "H"),
                alphabetKey("l", "L"),
                alphabetKey("i", "I"),
            ),
            arrayOf(
                switcherCtrlKey(Keyboard.Type.Emoji),
                numberKey("8"),
                numberKey("3"),
                alphabetKey("c", "C"),
                ctrlKey(CtrlKey.Type.Editor_Cursor_Locator),
                alphabetKey("w", "W"),
                alphabetKey("p", "P"),
                if (this.config.hasInputs) ctrlKey(CtrlKey.Type.Commit_InputList) else enterCtrlKey(),
            ),
            arrayOf(
                switcherCtrlKey(Keyboard.Type.Symbol),
                numberKey("9"),
                numberKey("4"),
                alphabetKey("v", "V"),
                alphabetKey("r", "R"),
                alphabetKey("x", "X"),
                alphabetKey("t", "T"),
                alphabetKey("s", "S"),
            ),
            arrayOf(
                symbolKey("#"),
                symbolKey("@"),
                symbolKey(","),
                symbolKey("."),
                alphabetKey("z", "Z"),
                alphabetKey("k", "K"),
                alphabetKey("y", "Y"),
                ctrlKey(CtrlKey.Type.Space),
            ),
        )
    }

    override fun createXPadKey(): XPadKey? {
        if (this.config.latinUsePinyinKeysInXInputPadEnabled) {
            return createPinyinLatinXPadKey()
        }

        return xPadKey(
            Keyboard.Type.Latin, arrayOf(
                arrayOf(
                    arrayOf(symbolKey("@", "&"), symbolKey("-", "_"), symbolKey("#", "+")),
                    arrayOf(symbolKey("."), ctrlKey(CtrlKey.Type.Space), ctrlKey(CtrlKey.Type.Backspace)),
                ),
                arrayOf(
                    arrayOf(symbolKey(",", ";"), symbolKey("?", ":"), symbolKey("!", "*")),
                    arrayOf(alphabetKey("t", "T"), alphabetKey("f", "F"), alphabetKey("y", "Y")),
                ),
                arrayOf(
                    arrayOf(alphabetKey("m", "M"), alphabetKey("r", "R"), alphabetKey("z", "Z")),
                    arrayOf(alphabetKey("a", "A"), alphabetKey("c", "C"), alphabetKey("u", "U")),
                ),
                arrayOf(
                    arrayOf(alphabetKey("b", "B"), alphabetKey("g", "G"), alphabetKey("x", "X")),
                    arrayOf(alphabetKey("s", "S"), alphabetKey("l", "L"), alphabetKey("v", "V")),
                ),
                arrayOf(
                    arrayOf(alphabetKey("o", "O"), alphabetKey("e", "E"), alphabetKey("q", "Q")),
                    arrayOf(alphabetKey("h", "H"), alphabetKey("d", "D"), alphabetKey("j", "J")),
                ),
                arrayOf(
                    arrayOf(alphabetKey("i", "I"), alphabetKey("n", "N"), alphabetKey("k", "K")),
                    arrayOf(alphabetKey("w", "W"), alphabetKey("p", "P"), symbolKey("/", "\\")),
                ),
            )
        )
    }

    override fun alphabetKey(value: String, c: Consumer<CharKey.Builder>): CharKey {
        return super.alphabetKey(value) { b ->
            b.color(KeyTable.key_char_color)
            c.accept(b)
        }
    }

    private fun createPinyinLatinXPadKey(): XPadKey {
        return xPadKey(
            Keyboard.Type.Latin, arrayOf(
                arrayOf(
                    arrayOf(alphabetKey("g", "G"), alphabetKey("f", "F"), alphabetKey("p", "P")),
                    arrayOf(symbolKey("."), ctrlKey(CtrlKey.Type.Space), ctrlKey(CtrlKey.Type.Backspace)),
                ),
                arrayOf(
                    arrayOf(symbolKey(",", ";"), symbolKey("?", ":"), symbolKey("!", "*")),
                    arrayOf(alphabetKey("d", "D"), alphabetKey("b", "B"), alphabetKey("t", "T")),
                ),
                arrayOf(
                    arrayOf(alphabetKey("y", "Y"), alphabetKey("h", "H"), alphabetKey("r", "R")),
                    arrayOf(alphabetKey("l", "L"), alphabetKey("m", "M"), alphabetKey("n", "N")),
                ),
                arrayOf(
                    arrayOf(alphabetKey("z", "Z"), alphabetKey("s", "S"), alphabetKey("c", "C")),
                    arrayOf(symbolKey("@", "&"), symbolKey("-", "_"), symbolKey("/", "\\")),
                ),
                arrayOf(
                    arrayOf(alphabetKey("e", "E"), alphabetKey("a", "A"), alphabetKey("o", "O")),
                    arrayOf(alphabetKey("i", "I"), alphabetKey("u", "U"), alphabetKey("v", "V")),
                ),
                arrayOf(
                    arrayOf(alphabetKey("j", "J"), alphabetKey("w", "W"), symbolKey("#", "+")),
                    arrayOf(alphabetKey("x", "X"), alphabetKey("q", "Q"), alphabetKey("k", "K")),
                ),
            )
        )
    }

    companion object {
        @JvmStatic
        fun create(config: KeyTableConfig): LatinKeyTable {
            return LatinKeyTable(config)
        }
    }
}