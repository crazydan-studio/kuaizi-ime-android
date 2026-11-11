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
import org.crazydan.studio.app.ime.kuaizi.core.input.InputWord
import org.crazydan.studio.app.ime.kuaizi.core.input.word.PinyinWord
import org.crazydan.studio.app.ime.kuaizi.core.keyboard.State
import java.util.ArrayList
import java.util.HashMap

/**
 * [State.Type.InputCandidate_Advance_Filter_Doing] 的状态数据
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-11-27
 */
class PinyinCandidateAdvanceFilterStateData(
    input: CharInput,
    candidates: List<InputWord>,
    pageSize: Int,
) : PinyinCandidateFilterStateData<PinyinWord.Radical>(input, pageSize) {
    private val spellAndRadicalsMap: Map<PinyinWord.Spell, List<WordRadical>>

    init {
        this.spellAndRadicalsMap = initSpellAndRadicalsMap(candidates)
    }

    /** 获取可用的过滤部首列表 */
    override fun getPagingData(): List<PinyinWord.Radical> {
        return getRadicals()
    }

    fun getSpells(): List<PinyinWord.Spell> {
        return this.spellAndRadicalsMap.keys.sortedWith(Comparator { a, b -> compareSpell(a, b) })
    }

    fun getRadicals(): List<PinyinWord.Radical> {
        val map = HashMap<PinyinWord.Radical, Int>()

        this.spellAndRadicalsMap.forEach { spell, radicals ->
            if (this.filter.spells.isNotEmpty() && !this.filter.spells.contains(spell)) {
                return@forEach
            }

            radicals.forEach { radical ->
                map.compute(radical.value) { _, v -> (v ?: 0) + radical.weight }
            }
        }

        return map.entries
            .map { entry -> WordRadical(entry.key, entry.value) }
            .sortedWith(Comparator { a, b ->
                var diff = b.weight - a.weight
                if (diff == 0) {
                    diff = a.value!!.strokeCount - b.value!!.strokeCount
                }
                diff
            })
            .map { radical -> radical.value }
    }

    private fun initSpellAndRadicalsMap(candidates: List<InputWord>): Map<PinyinWord.Spell, List<WordRadical>> {
        val map = HashMap<PinyinWord.Spell, MutableMap<PinyinWord.Radical, Int>>()

        candidates
            .filter { w -> w is PinyinWord }
            .map { w -> w as PinyinWord }
            .forEach { w ->
                val spell = w.spell!!
                val radical = w.radical!!

                map.computeIfAbsent(spell) { HashMap() }.compute(radical) { _, v -> (v ?: 0) + 1 }
            }

        val result = HashMap<PinyinWord.Spell, List<WordRadical>>()
        map.forEach { spell, radicalMap ->
            val radicals = ArrayList<WordRadical>()

            radicalMap.forEach { radical, weight ->
                radicals.add(WordRadical(radical, weight))
            }

            result[spell] = radicals
        }

        return result
    }

    private class WordRadical internal constructor(
        val value: PinyinWord.Radical,
        val weight: Int,
    )
}