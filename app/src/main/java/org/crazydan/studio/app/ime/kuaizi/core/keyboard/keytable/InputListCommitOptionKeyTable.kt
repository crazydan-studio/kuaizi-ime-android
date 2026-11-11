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

import org.crazydan.studio.app.ime.kuaizi.core.Input
import org.crazydan.studio.app.ime.kuaizi.core.Key
import org.crazydan.studio.app.ime.kuaizi.core.input.word.PinyinWord
import org.crazydan.studio.app.ime.kuaizi.core.key.CtrlKey
import org.crazydan.studio.app.ime.kuaizi.core.keyboard.KeyTable
import org.crazydan.studio.app.ime.kuaizi.core.keyboard.KeyTableConfig
import java.util.function.Consumer

/**
 * [Keyboard.Type.InputList_Commit_Option] 的按键布局
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-08-31
 */
class InputListCommitOptionKeyTable protected constructor(config: KeyTableConfig) : KeyTable(config) {

    override fun initGrid(): Array<Array<Key?>> {
        return arrayOfNulls<Array<Key?>>(6).map { arrayOfNulls<Key>(8) }.toTypedArray()
    }

    /** 创建定位按键 */
    fun createGrid(currentOption: Input.Option, hasSpell: Boolean, hasVariant: Boolean): Array<Array<Key?>> {
        val gridKeys = createEmptyGrid()

        val isOnlyPinyin = currentOption.wordSpellUsedMode == PinyinWord.SpellUsedMode.replacing
        val isWithPinyin = currentOption.wordSpellUsedMode == PinyinWord.SpellUsedMode.following
        val isVariantUsed = currentOption.wordVariantUsed
        val index_end = getGridLastColumnIndex()

        gridKeys[1][index_end] = wordCommitModeKey(CtrlKey.InputWordCommitMode.only_pinyin) { b ->
            b.disabled(!hasSpell || isOnlyPinyin)
        }

        gridKeys[2][index_end] = wordCommitModeKey(CtrlKey.InputWordCommitMode.with_pinyin) { b ->
            b.disabled(!hasSpell || isWithPinyin)
        }

        gridKeys[4][index_end] = wordCommitModeKey(
            if (isVariantUsed) CtrlKey.InputWordCommitMode.trad_to_simple
            else CtrlKey.InputWordCommitMode.simple_to_trad
        ) { b -> b.disabled(!hasVariant || isOnlyPinyin) }

        gridKeys[3][index_end] = ctrlKey(CtrlKey.Type.Commit_InputList)
        gridKeys[5][index_end] = ctrlKey(CtrlKey.Type.Exit)

        return gridKeys
    }

    fun wordCommitModeKey(mode: CtrlKey.InputWordCommitMode): CtrlKey {
        return wordCommitModeKey(mode, CtrlKey.Builder.noop)
    }

    fun wordCommitModeKey(mode: CtrlKey.InputWordCommitMode, c: Consumer<CtrlKey.Builder>): CtrlKey {
        val label = mode.label
        val option = CtrlKey.Option(mode)

        return ctrlKey(CtrlKey.Type.Commit_InputList_Option) { b ->
            b.option(option).label(label)
            c.accept(b)
        }
    }

    companion object {
        @JvmStatic
        fun create(config: KeyTableConfig): InputListCommitOptionKeyTable {
            return InputListCommitOptionKeyTable(config)
        }
    }
}