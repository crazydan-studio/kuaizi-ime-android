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

package org.crazydan.studio.app.ime.kuaizi.dict

import android.database.sqlite.SQLiteDatabase
import org.crazydan.studio.app.ime.kuaizi.common.Async
import org.crazydan.studio.app.ime.kuaizi.common.utils.DBUtils.querySQLite
import org.crazydan.studio.app.ime.kuaizi.common.utils.DBUtils.SQLiteQueryParams
import org.crazydan.studio.app.ime.kuaizi.core.input.CharInput
import org.crazydan.studio.app.ime.kuaizi.core.input.InputWord
import org.crazydan.studio.app.ime.kuaizi.core.input.word.PinyinWord
import org.crazydan.studio.app.ime.kuaizi.dict.db.HmmDBHelper.predictPinyinPhrase
import org.crazydan.studio.app.ime.kuaizi.dict.db.PinyinDBHelper
import org.crazydan.studio.app.ime.kuaizi.dict.db.PinyinDBHelper.getAllPinyinWordsByCharsId
import org.crazydan.studio.app.ime.kuaizi.dict.db.PinyinDBHelper.getFirstBestPinyinWord
import org.crazydan.studio.app.ime.kuaizi.dict.db.PinyinDBHelper.getPinyinWordsByWordId
import org.crazydan.studio.app.ime.kuaizi.dict.db.PinyinDBHelper.getTopBestPinyinWordIds
import org.crazydan.studio.app.ime.kuaizi.dict.db.UserInputDataDBHelper.getEmojisByKeyword
import java.util.HashMap
import java.util.HashSet
import java.util.LinkedHashMap
import java.util.function.BiFunction
import java.util.function.Consumer

/**
 * 拼音字典
 * <p/>
 * 应用内置的拼音字典数据库的表结构和数据生成见
 * <a href="https://github.com/crazydan-studio/kuaizi-ime/blob/master/tools/pinyin-dict/src/generate/sqlite/ime/index.mjs">kuaizi-ime/tools/pinyin-dict</a>
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2025-03-27
 */
class PinyinDict(
    db: SQLiteDatabase,
    async: Async,
    private val pinyinCharsTree: PinyinCharsTree,
) : BaseDBDict(db, async) {
    /** 用户词组数据的基础权重，以确保用户输入权重大于应用词组数据 */
    private val userPhraseBaseWeight = 500

    fun getPinyinCharsTree(): PinyinCharsTree {
        return this.pinyinCharsTree
    }

    /** 通过字及其读音获取 [PinyinWord] 对象 */
    fun getWord(word: String, pinyin: String): PinyinWord? {
        return PinyinDBHelper.getPinyinWord(this.db, word, pinyin)
    }

    /** 获取指定拼音的候选拼音字列表：已按权重等排序 */
    fun getCandidates(input: CharInput): Map<Int, InputWord> {
        val pinyinCharsId = getPinyinCharsTree().getCharsId(input)

        val map = LinkedHashMap<Int, InputWord>()
        getAllPinyinWordsByCharsId(this.db, pinyinCharsId).forEach { word ->
            // 保持候选字的顺序不变
            map.putIfAbsent(word.id!!, word)
        }
        return map
    }

    /**
     * 获取指定拼音的第一个最佳候选字
     * <p/>
     * 优先选择使用权重最高的，否则，选择候选字列表中的第一个
     */
    fun getFirstBestCandidate(pinyinCharsId: Int?): PinyinWord? {
        return getFirstBestPinyinWord(this.db, pinyinCharsId, this.userPhraseBaseWeight)
    }

    /** 获取指定拼音的前 <code>top</code> 个高权重的候选拼音字 id */
    fun getTopBestCandidateIds(input: CharInput, top: Int): List<Int> {
        val pinyinCharsId = getPinyinCharsTree().getCharsId(input)

        return getTopBestPinyinWordIds(this.db, pinyinCharsId, this.userPhraseBaseWeight, top)
    }

    /**
     * 根据输入的拼音，查找最靠前的 <code>top</code> 个拼音短语
     *
     * @param currentInput
     *         当前输入。若不为 null，则在该输入之前的输入候选字均视为已确认，
     *         不会被预测结果替换，而在其之后的输入，仅已确认的候选字才不会被替换
     */
    fun findTopBestMatchedPhrase(
        inputs: List<CharInput>, currentInput: CharInput?, top: Int
    ): List<List<InputWord>> {
        val total = inputs.size
        if (total < 2) {
            return emptyList()
        }

        val lastAutoConfirmedUntilIndex = inputs.indexOf(currentInput)
        val pinyinCharsPlaceholderMap = HashMap<Int, Int>(total)

        val pinyinCharsIdList = ArrayList<Int>(total)
        val confirmedPhraseWords = HashMap<Int, Int>(total)
        for (i in 0 until total) {
            val input = inputs[i]
            // Note: 英文字符也可能组成有效拼音，故而，需仅针对拼音键盘的输入
            if (!CharInput.isPinyin(input)) {
                continue
            }

            val chars = input.getJoinedKeyChars()
            val charsId = getPinyinCharsTree().getCharsId(chars)
            if (charsId == null) {
                continue
            }

            val charsIndex = pinyinCharsIdList.size
            if (i < lastAutoConfirmedUntilIndex || input.isWordConfirmed()) {
                confirmedPhraseWords[charsIndex] = input.getWord()!!.id!!
            }

            pinyinCharsPlaceholderMap[i] = charsIndex
            pinyinCharsIdList.add(charsId!!)
        }

        val phraseWordsList = predictPinyinPhrase(
            this.db, pinyinCharsIdList, confirmedPhraseWords, this.userPhraseBaseWeight, top
        )
        if (phraseWordsList.isEmpty()) {
            return emptyList()
        }

        val pinyinWordIds = HashSet<Int>()
        phraseWordsList.forEach { wordIds -> pinyinWordIds.addAll(wordIds.toList()) }

        val pinyinWordMap = getPinyinWordsByWordId(this.db, pinyinWordIds)

        val getWord = BiFunction<Array<Int>, Int, InputWord> { wordIds, inputIndex ->
            val pinyinCharsIndex = pinyinCharsPlaceholderMap[inputIndex] ?: return@BiFunction null

            val wordId = wordIds[pinyinCharsIndex]
            return@BiFunction pinyinWordMap[wordId]
        }

        return phraseWordsList.map { wordIds ->
            val list = ArrayList<InputWord>(inputs.size)

            // 按拼音所在的位置填充拼音字
            for (i in inputs.indices) {
                val word = getWord.apply(wordIds, i)
                list.add(word)
            }
            list
        }
    }

    /** 根据拼音输入短语的后 4 个字作为关键字查询得到最靠前的 <code>top</code> 个表情 */
    fun findTopBestEmojisMatchedPhrase(phraseWords: List<PinyinWord>, top: Int): List<InputWord> {
        if (phraseWords.isEmpty()) {
            return emptyList()
        }

        val wordGlyphIdList = phraseWords.map { w -> w.glyphId }

        val tries = 4
        val total = wordGlyphIdList.size
        val keywordIdsList = ArrayList<Array<Int?>>(tries)
        var i = total - 1
        while (i >= 0 && i >= total - tries) {
            val keywordIds = wordGlyphIdList.subList(i, total).toTypedArray()
            keywordIdsList.add(keywordIds)
            i--
        }

        return getEmojisByKeyword(this.db, keywordIdsList, top).map { word -> word as InputWord }
    }

    companion object {
        @JvmStatic
        fun createPinyinCharsTree(db: SQLiteDatabase): PinyinCharsTree {
            val pinyinCharsAndIdMap = HashMap<String, Int>(600)

            val params = object : SQLiteQueryParams<Void>() {
                init {
                    this.table = "meta_pinyin_chars"
                    this.columns = arrayOf("id_", "value_")

                    this.voidReader = Consumer { row ->
                        pinyinCharsAndIdMap[row.getString("value_")!!] = row.getInt("id_")
                    }
                }
            }
            querySQLite(db, params)

            return PinyinCharsTree.create(pinyinCharsAndIdMap)
        }
    }
}