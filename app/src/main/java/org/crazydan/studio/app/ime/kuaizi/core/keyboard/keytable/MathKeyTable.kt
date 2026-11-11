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
import org.crazydan.studio.app.ime.kuaizi.core.key.MathOpKey
import org.crazydan.studio.app.ime.kuaizi.core.key.XPadKey
import org.crazydan.studio.app.ime.kuaizi.core.keyboard.KeyTable
import org.crazydan.studio.app.ime.kuaizi.core.keyboard.KeyTableConfig
import org.crazydan.studio.app.ime.kuaizi.core.keyboard.MathKeyboard
import java.util.function.Consumer

/**
 * [Keyboard.Type.Math] 的按键布局
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-08-31
 */
class MathKeyTable protected constructor(config: KeyTableConfig) : KeyTable(config) {

    override fun initGrid(): Array<Array<Key?>> {
        return arrayOfNulls<Array<Key?>>(6).map { arrayOfNulls<Key>(8) }.toTypedArray()
    }

    /** 创建 [MathKeyboard] 按键 */
    fun createGrid(): Array<Array<Key?>> {
        if (this.config.xInputPadEnabled) {
            return createXPadGrid()
        }

        val keys: Array<Key?> = arrayOf(
            numberKey("0"),
            numberKey("1"),
            numberKey("2"),
            numberKey("3"),
            numberKey("4"),
            numberKey("5"),
            numberKey("6"),
            numberKey("7"),
            numberKey("8"),
            numberKey("9"),
            //
            mathOpKey(MathOpKey.Type.Dot),
            mathOpKey(MathOpKey.Type.Equal),
            //
            mathOpKey(MathOpKey.Type.Plus),
            mathOpKey(MathOpKey.Type.Multiply),
            mathOpKey(MathOpKey.Type.Brackets),
            mathOpKey(MathOpKey.Type.Permill),
            //
            mathOpKey(MathOpKey.Type.Minus),
            mathOpKey(MathOpKey.Type.Divide),
            mathOpKey(MathOpKey.Type.Percent),
            mathOpKey(MathOpKey.Type.Permyriad),
        )

        val gridKeys = createEmptyGrid()

        val index_begin = getGridFirstColumnIndex()
        val index_end = getGridLastColumnIndex()

        gridKeys[0][index_begin] = ctrlKey(CtrlKey.Type.Switch_HandMode)
        gridKeys[2][index_end] = ctrlKey(CtrlKey.Type.Backspace)
        gridKeys[5][index_end] = ctrlKey(CtrlKey.Type.Exit)
        gridKeys[3][index_end] = if (this.config.hasInputs) ctrlKey(CtrlKey.Type.Commit_InputList) else enterCtrlKey()
        gridKeys[4][index_end] = ctrlKey(CtrlKey.Type.Space)

        val keyCoords = getKeyCoords()
        fillGridLevelKeysByCoord(gridKeys, keyCoords, keys)

        return gridKeys
    }

    override fun createXPadKey(): XPadKey? {
        return xPadKey(
            Keyboard.Type.Math, arrayOf(
                arrayOf(
                    arrayOf(null, mathOpKey(MathOpKey.Type.Dot), mathOpKey(MathOpKey.Type.Brackets)),
                    arrayOf(null, ctrlKey(CtrlKey.Type.Space), ctrlKey(CtrlKey.Type.Backspace)),
                ),
                arrayOf(
                    arrayOf(null, null, null),
                    arrayOf(null, numberKey("0"), numberKey("9")),
                ),
                arrayOf(
                    arrayOf(null, mathOpKey(MathOpKey.Type.Equal), mathOpKey(MathOpKey.Type.Permyriad)),
                    arrayOf(null, numberKey("1"), numberKey("2")),
                ),
                arrayOf(
                    arrayOf(null, mathOpKey(MathOpKey.Type.Percent), mathOpKey(MathOpKey.Type.Permill)),
                    arrayOf(null, numberKey("3"), numberKey("4")),
                ),
                arrayOf(
                    arrayOf(null, mathOpKey(MathOpKey.Type.Multiply), mathOpKey(MathOpKey.Type.Divide)),
                    arrayOf(null, numberKey("5"), numberKey("6")),
                ),
                arrayOf(
                    arrayOf(null, mathOpKey(MathOpKey.Type.Plus), mathOpKey(MathOpKey.Type.Minus)),
                    arrayOf(null, numberKey("7"), numberKey("8")),
                ),
            )
        )
    }

    private fun getKeyCoords(): Array<Array<GridCoord>> {
        return arrayOf(
            // number
            arrayOf(
                coord(3, 5), coord(2, 6),
                //
                coord(2, 5), coord(2, 4),
                //
                coord(2, 3), coord(4, 6),
                //
                coord(4, 5), coord(4, 4),
                //
                coord(4, 3), coord(3, 3),
            ),
            // expression
            arrayOf(
                coord(3, 4), coord(1, 7),
                //
                coord(1, 5), coord(1, 4),
                //
                coord(1, 3), coord(1, 2),
                //
                coord(0, 6), coord(0, 5),
                //
                coord(0, 4), coord(0, 3),
            ),
        )
    }

    override fun numberKey(value: String): CharKey {
        return numberKey(value) { b -> b.color(KeyTable.key_char_color) }
    }

    fun mathOpKey(type: MathOpKey.Type): MathOpKey {
        return mathOpKey(type, MathOpKey.Builder.noop)
    }

    companion object {
        @JvmStatic
        fun bracketKey(value: String): MathOpKey {
            return mathOpKey(MathOpKey.Type.Brackets) { b -> b.value(value).label(value) }
        }

        @JvmStatic
        fun create(config: KeyTableConfig): MathKeyTable {
            return MathKeyTable(config)
        }

        private fun mathOpKey(type: MathOpKey.Type, c: Consumer<MathOpKey.Builder>): MathOpKey {
            return MathOpKey.build { b ->
                b.type(type).color(KeyTable.key_char_special_color)
                c.accept(b)
            }
        }
    }
}