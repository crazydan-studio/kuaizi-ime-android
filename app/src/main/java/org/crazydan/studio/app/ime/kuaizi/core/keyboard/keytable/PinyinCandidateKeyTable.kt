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

import org.crazydan.studio.app.ime.kuaizi.R
import org.crazydan.studio.app.ime.kuaizi.core.Key
import org.crazydan.studio.app.ime.kuaizi.core.input.CharInput
import org.crazydan.studio.app.ime.kuaizi.core.input.InputWord
import org.crazydan.studio.app.ime.kuaizi.core.input.word.PinyinWord
import org.crazydan.studio.app.ime.kuaizi.core.key.CtrlKey
import org.crazydan.studio.app.ime.kuaizi.core.keyboard.KeyTable
import org.crazydan.studio.app.ime.kuaizi.core.keyboard.KeyTableConfig
import org.crazydan.studio.app.ime.kuaizi.dict.PinyinCharsTree
import java.util.function.Consumer

/**
 * [Keyboard.Type.Pinyin_Candidate] 的按键布局
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-08-31
 */
class PinyinCandidateKeyTable protected constructor(config: KeyTableConfig) : KeyTable(config) {

    override fun initGrid(): Array<Array<Key?>> {
        return arrayOfNulls<Array<Key?>>(6).map { arrayOfNulls<Key>(8) }.toTypedArray()
    }

    /** 候选字按键的分页大小 */
    fun getKeysPageSize(): Int {
        return countGridSize(getLevelKeyCoords())
    }

    /** 在键盘上可显示的最佳候选字的数量 */
    fun getBestCandidatesCount(): Int {
        return 17
    }

    /** 创建输入候选字按键 */
    fun createGrid(
        charsTree: PinyinCharsTree, input: CharInput,
        spells: List<PinyinWord.Spell>, words: List<InputWord>,
        startIndex: Int, wordFilter: PinyinWord.Filter,
    ): Array<Array<Key?>> {
        val gridKeys = createEmptyGrid()

        val dataSize = words.size
        val pageSize = getKeysPageSize()
        val currentPage = if (dataSize == 0) 0 else startIndex / pageSize + 1
        val totalPage = Math.ceil(dataSize / (pageSize * 1.0)).toInt()

        val index_end = getGridLastColumnIndex()
        val index_mid = getGridMiddleColumnIndex()

        gridKeys[0][0] = noopCtrlKey(currentPage.toString() + "/" + totalPage)

        val isAdvanceFilter = !wordFilter.isEmpty(true)
        if (totalPage > 2 || isAdvanceFilter) {
            val key = ctrlKey(CtrlKey.Type.Filter_PinyinCandidate_advance) { b ->
                if (isAdvanceFilter) {
                    b.icon(R.drawable.ic_filter_filled)
                }
            }

            gridKeys[2][0] = key
        }

        gridKeys[2][index_end] = ctrlKey(CtrlKey.Type.DropInput)
        gridKeys[3][index_mid] = ctrlKey(CtrlKey.Type.ConfirmInput)
        gridKeys[3][index_end] = ctrlKey(CtrlKey.Type.Commit_InputList)
        gridKeys[5][index_end] = ctrlKey(CtrlKey.Type.Exit)

        // 声调过滤按键
        val spellKeyCorrds = getStrokeFilterKeyCoords()
        var j = 0
        for (i in spellKeyCorrds.indices) {
            if (j >= spells.size) {
                break
            }
            val keyCoord = spellKeyCorrds[i]
            val spell = spells[j]

            val disabled = wordFilter.spells.contains(spell)
            val type = CtrlKey.Type.Filter_PinyinCandidate_by_Spell

            val key = advanceFilterKey(type, spell.value!!, spell) { b -> b.disabled(disabled) }
            fillGridKeyByCoord(gridKeys, keyCoord, key)
            j++
        }

        // 拼音变换按键
        val startingToggle = input.copy() as CharInput
        if (input.is_Pinyin_SCZ_Starting()) {
            val s = input.getKeyChars()[0].substring(0, 1)

            val label = s + "," + s + "h"
            val type = CtrlKey.Type.Toggle_Pinyin_Spell
            val option = CtrlKey.Option(CtrlKey.PinyinToggleMode.zcs_start)

            val key = ctrlKey(type) { b -> b.option(option).label(label) }
            gridKeys[0][index_end] = key

            startingToggle.toggle_Pinyin_SCZ_Starting()
        } else if (input.is_Pinyin_NL_Starting()) {
            // Note: 第二个右侧添加占位空格，以让字母能够对齐切换箭头
            val label = "n,l  "
            val type = CtrlKey.Type.Toggle_Pinyin_Spell
            val option = CtrlKey.Option(CtrlKey.PinyinToggleMode.nl_start)

            val key = ctrlKey(type) { b -> b.option(option).label(label) }
            gridKeys[0][index_end] = key

            startingToggle.toggle_Pinyin_NL_Starting()
        }
        // 若拼音变换无效，则不提供切换按钮
        if (startingToggle.getKeyChars() != input.getKeyChars()
            && !charsTree.isPinyinCharsInput(startingToggle)
        ) {
            gridKeys[0][index_end] = noopCtrlKey()
        }

        val endingToggle = input.copy() as CharInput
        if (input.is_Pinyin_NG_Ending()) {
            val s = input.getKeyChars()[input.getKeyChars().size - 1]
            val tail = if (s.endsWith("g")) s.substring(s.length - 3, s.length - 1) else s.substring(s.length - 2)

            val label = tail + "," + tail + "g"
            val type = CtrlKey.Type.Toggle_Pinyin_Spell
            val option = CtrlKey.Option(CtrlKey.PinyinToggleMode.ng_end)

            val key = ctrlKey(type) { b -> b.option(option).label(label) }
            gridKeys[1][index_end] = key

            endingToggle.toggle_Pinyin_NG_Ending()
        }
        // 若拼音变换无效，则不提供切换按钮
        if (endingToggle.getKeyChars() != input.getKeyChars()
            && !charsTree.isPinyinCharsInput(endingToggle)
        ) {
            gridKeys[1][index_end] = noopCtrlKey()
        }

        // 候选字按键
        val levelKeyCoords = getLevelKeyCoords()
        fillGridLevelKeysByCoord(gridKeys, levelKeyCoords, words, startIndex) { word, level ->
            inputWordKey(word, level) { b ->
                // 禁用已被选中的候选字按键
                b.disabled(word == input.getWord())
            }
        }

        return gridKeys
    }

    /** 候选字高级过滤按键的分页大小 */
    fun getAdvanceFilterKeysPageSize(): Int {
        return countGridSize(getLevelKeyCoords())
    }

    /** 创建输入候选字高级过滤按键 */
    fun createAdvanceFilterGrid(
        spells: List<PinyinWord.Spell>, radicals: List<PinyinWord.Radical>,
        startIndex: Int, wordFilter: PinyinWord.Filter,
    ): Array<Array<Key?>> {
        val gridKeys = createEmptyGrid()

        val dataSize = radicals.size
        val pageSize = getAdvanceFilterKeysPageSize()
        val currentPage = if (dataSize == 0) 0 else startIndex / pageSize + 1
        val totalPage = Math.ceil(dataSize / (pageSize * 1.0)).toInt()

        val index_end = getGridLastColumnIndex()

        gridKeys[0][0] = noopCtrlKey(currentPage.toString() + "/" + totalPage)
        gridKeys[3][index_end] = ctrlKey(CtrlKey.Type.Confirm_PinyinCandidate_Filter)

        // 声调过滤按键
        val spellKeyCorrds = getStrokeFilterKeyCoords()
        var j = 0
        for (i in spellKeyCorrds.indices) {
            if (j >= spells.size) {
                break
            }
            val keyCoord = spellKeyCorrds[i]
            val spell = spells[j]

            val disabled = wordFilter.spells.contains(spell)
            val type = CtrlKey.Type.Filter_PinyinCandidate_by_Spell

            val key = advanceFilterKey(type, spell.value!!, spell) { b -> b.disabled(disabled) }
            fillGridKeyByCoord(gridKeys, keyCoord, key)
            j++
        }

        // 部首过滤按键
        val levelKeyCoords = getLevelKeyCoords(true)
        fillGridLevelKeysByCoord(gridKeys, levelKeyCoords, radicals, startIndex) { radical, level ->
            val color = KeyTable.key_input_word_level_colors[level]
            val type = CtrlKey.Type.Filter_PinyinCandidate_by_Radical

            val disabled = wordFilter.radicals.contains(radical)
            advanceFilterKey(type, radical.value!!, radical) { b -> b.color(color).disabled(disabled) }
        }

        return gridKeys
    }

    fun advanceFilterKey(type: CtrlKey.Type, label: String): CtrlKey {
        return advanceFilterKey(type, label, null, CtrlKey.Builder.noop)
    }

    fun advanceFilterKey(
        type: CtrlKey.Type, label: String, value: Any?, c: Consumer<CtrlKey.Builder>
    ): CtrlKey {
        val option = CtrlKey.Option(value)

        return ctrlKey(type) { b ->
            b.option(option).label(label)
            c.accept(b)
        }
    }

    /** 获取候选字的笔画过滤按键坐标 */
    private fun getStrokeFilterKeyCoords(): Array<GridCoord> {
        return arrayOf(
            coord(0, 6), coord(0, 5),
            //
            coord(0, 4), coord(0, 3),
            //
            coord(0, 2),
        )
    }

    companion object {
        @JvmStatic
        fun create(config: KeyTableConfig): PinyinCandidateKeyTable {
            return PinyinCandidateKeyTable(config)
        }
    }
}