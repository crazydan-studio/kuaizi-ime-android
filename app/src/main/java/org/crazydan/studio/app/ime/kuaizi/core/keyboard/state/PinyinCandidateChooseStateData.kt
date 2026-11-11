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

import org.crazydan.studio.app.ime.kuaizi.common.utils.CollectionUtils
import org.crazydan.studio.app.ime.kuaizi.core.input.CharInput
import org.crazydan.studio.app.ime.kuaizi.core.input.InputWord
import org.crazydan.studio.app.ime.kuaizi.core.input.word.EmojiWord
import org.crazydan.studio.app.ime.kuaizi.core.input.word.PinyinWord
import org.crazydan.studio.app.ime.kuaizi.core.keyboard.State

/**
 * [State.Type.InputCandidate_Choose_Doing] 的状态数据
 * <p/>
 * 仅针对拼音候选字
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-07-10
 */
class PinyinCandidateChooseStateData(
    input: CharInput,
    private val candidates: List<InputWord>,
    pageSize: Int,
) : PinyinCandidateFilterStateData<InputWord>(input, pageSize) {
    private val spells: List<PinyinWord.Spell>
    private var cachedFilterCandidates: List<InputWord>

    init {
        this.cachedFilterCandidates = candidates

        this.spells = candidates
            .filter { w -> w is PinyinWord }
            .map { w -> (w as PinyinWord).spell!! }
            .filter { spell -> spell.id != null }
            .sortedWith(Comparator { a, b -> compareSpell(a, b) })
            .distinct()
    }

    override fun getPagingData(): List<InputWord> {
        return this.cachedFilterCandidates
    }

    fun getCandidates(): List<InputWord> {
        return this.candidates
    }

    fun getSpells(): List<PinyinWord.Spell> {
        return this.spells
    }

    override fun updateFilter(filter: PinyinWord.Filter): Boolean {
        if (super.updateFilter(filter)) {
            this.cachedFilterCandidates = filterCandidates(this.candidates)
            return true
        }
        return false
    }

    private fun filterCandidates(candidates: List<InputWord>): List<InputWord> {
        if (this.filter.isEmpty()) {
            return candidates
        }

        val pageSize = getPageSize()
        // Note：存在过滤条件时，仅过滤匹配的拼音字（不含表情），
        // 并合并高频字和其他字，高频字不再单独占用首页
        val firstPageData = CollectionUtils.subList(candidates, 0, pageSize)
            .filter { this.matched(it) }
            .filter { it != null }
            .toMutableList()
        val restPageData = CollectionUtils.subList(candidates, pageSize, candidates.size)
            .filter { this.matched(it) }
            .toMutableList()
        restPageData.removeAll(firstPageData)

        val totalPageDataSize = firstPageData.size + restPageData.size
        return when {
            totalPageDataSize == 0 -> ArrayList()
            // 首页为空，则返回剩余数据
            firstPageData.isEmpty() -> restPageData
            // 高频字不单独占用一页
            else -> {
                firstPageData.addAll(restPageData)
                firstPageData
            }
        }
    }

    private fun matched(word: InputWord?): Boolean {
        // 表情符号不做匹配
        if (word is EmojiWord) {
            return false
        }
        // 占位用的，不做过滤
        else if (word == null) {
            return true
        }

        return this.filter.matched(word)
    }
}