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

package org.crazydan.studio.app.ime.kuaizi.core.keyboard.state

import org.crazydan.studio.app.ime.kuaizi.core.input.CharInput
import org.crazydan.studio.app.ime.kuaizi.core.input.word.PinyinWord
import java.util.Objects

/**
 * 支持过滤的拼音候选状态数据
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2024-12-22
 */
abstract class PinyinCandidateFilterStateData<T> protected constructor(
    input: CharInput,
    pageSize: Int,
) : PagingStateData<T>(input, pageSize) {
    @JvmField
    protected var filter: PinyinWord.Filter

    init {
        this.filter = PinyinWord.Filter()
    }

    /** @return 返回过滤器的副本，可被直接修改 */
    fun getFilter(): PinyinWord.Filter {
        return PinyinWord.Filter(this.filter)
    }

    /** @return 若存在变更，则返回 true，否则，返回 false */
    open fun updateFilter(filter: PinyinWord.Filter): Boolean {
        return updateFilter(filter, true)
    }

    /** @return 若存在变更，则返回 true，否则，返回 false */
    fun updateFilter(filter: PinyinWord.Filter, resetPage: Boolean): Boolean {
        val oldFilter = this.filter
        this.filter = PinyinWord.Filter(filter)

        if (!Objects.equals(oldFilter, this.filter)) {
            if (resetPage) {
                resetPageStart()
            }
            return true
        }
        return false
    }

    /** 按声调比较两个拼音 */
    protected fun compareSpell(a: PinyinWord.Spell, b: PinyinWord.Spell): Int {
        return getSpellToneOrder(a) - getSpellToneOrder(b)
    }

    /** 获取拼音的声调排序序号 */
    private fun getSpellToneOrder(spell: PinyinWord.Spell): Int {
        val tonesArray = arrayOf(
            // Note: 按声调升序排列，轻声的忽略
            arrayOf("ā", "á", "ǎ", "à"),
            arrayOf("ō", "ó", "ǒ", "ò"),
            arrayOf("ē", "é", "ě", "è"),
            arrayOf("ê̄", "ế", "ê̌", "ề", "ê"),
            arrayOf("ī", "í", "ǐ", "ì"),
            arrayOf("ū", "ú", "ǔ", "ù"),
            arrayOf("ǖ", "ǘ", "ǚ", "ǜ"),
            arrayOf("ń", "ň", "ǹ"),
            arrayOf("m̄", "ḿ", "m̀")
        )

        for (i in tonesArray.indices) {
            val tones = tonesArray[i]
            for (j in tones.indices) {
                val tone = tones[j]
                // 一个拼音内只存在一个带声调的字符
                if (spell.value!!.contains(tone)) {
                    return i * 10 + j
                }
            }
        }
        // Note: 轻声放最后
        return 1000
    }
}