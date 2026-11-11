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

package org.crazydan.studio.app.ime.kuaizi.dict.db

import android.database.sqlite.SQLiteDatabase
import org.crazydan.studio.app.ime.kuaizi.common.utils.DBUtils
import org.crazydan.studio.app.ime.kuaizi.common.utils.DBUtils.SQLiteRawQueryParams
import org.crazydan.studio.app.ime.kuaizi.common.utils.DBUtils.SQLiteRawUpsertParams
import org.crazydan.studio.app.ime.kuaizi.common.utils.DBUtils.execSQLite
import org.crazydan.studio.app.ime.kuaizi.common.utils.DBUtils.rawQuerySQLite
import org.crazydan.studio.app.ime.kuaizi.common.utils.DBUtils.upsertSQLite
import org.crazydan.studio.app.ime.kuaizi.core.input.word.PinyinWord
import org.crazydan.studio.app.ime.kuaizi.dict.hmm.Hmm
import org.crazydan.studio.app.ime.kuaizi.dict.hmm.Viterbi
import java.util.HashMap
import java.util.HashSet
import java.util.function.BiFunction
import java.util.function.Consumer
import java.util.function.Function

/**
 * [Hmm] 数据库，提供对 HMM 数据的持久化处理接口
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2024-10-27
 */
object HmmDBHelper {
    /** 代表 [Hmm.TOTAL] 的字 */
    private const val WORD_TOTAL = -2
    /** 代表 [Hmm.EOS] 和 [Hmm.BOS] 的字 */
    private const val WORD_EOS_BOS = -1
    /** 代表 未收录 的字，其没有对应的拼音字 */
    private const val WORD_IGNORED = -10

    /** @see #predictPinyinPhrase(SQLiteDatabase, List, Map, int, int) */
    @JvmStatic
    fun predictPinyinPhrase(
        db: SQLiteDatabase, pinyinCharsIdList: List<Int>, userPhraseBaseWeight: Int, top: Int
    ): List<Array<Int>> {
        return predictPinyinPhrase(db, pinyinCharsIdList, null, userPhraseBaseWeight, top)
    }

    /**
     * 根据拼音的字母组合得到前 N 个最佳预测结果
     *
     * @param pinyinCharsIdList
     *         拼音的字母组合 id 列表
     * @param confirmedPhraseWords
     *         已经确认位置的拼音字 id，已确认的字将会影响其前后相邻字的预测结果。
     *         为 null 或空时，表示无已确认的拼音字
     * @param userPhraseBaseWeight
     *         用户词组数据的基础权重，以确保用户输入权重大于应用词组数据
     * @param top
     *         最佳预测结果数
     * @return 列表元素为 短语的拼音字 id 数组，且列表中最靠前的为预测结果权重最高的短语
     */
    @JvmStatic
    fun predictPinyinPhrase(
        db: SQLiteDatabase,
        pinyinCharsIdList: List<Int>,
        confirmedPhraseWords: Map<Int, Int>?,
        userPhraseBaseWeight: Int,
        top: Int,
    ): List<Array<Int>> {
        if (pinyinCharsIdList.isEmpty() || top < 1) {
            return emptyList()
        }

        // 取出 HMM 字间转移概率
        val transProb = HashMap<Int, MutableMap<Int, Int>>()
        val pinyinCharsIdAndWordIdsMap = HashMap<Int, MutableSet<Int>>(pinyinCharsIdList.size)

        queryTransProb(db, pinyinCharsIdList) { row ->
            val wordId = row.getInt("word_id_")
            val preWordId = row.getInt("prev_word_id_")
            val pinyinCharsId = row.getInt("word_spell_chars_id_")
            val appValue = row.getInt("value_app_")
            val userValue = row.getInt("value_user_")

            val prob = transProb.computeIfAbsent(wordId) { HashMap() }
            prob.compute(preWordId) { _, v ->
                (v ?: 0) + appValue + userValue
                // 用户数据需加上基础权重
                (if (userValue > 0) userPhraseBaseWeight else 0)
            }

            if (pinyinCharsId >= 0) {
                pinyinCharsIdAndWordIdsMap.computeIfAbsent(pinyinCharsId) { HashSet() }.add(wordId)
            }
        }

        // 计算 viterbi 矩阵
        val options = object : Viterbi.Options() {
            init {
                this.wordTotal = WORD_TOTAL
                this.wordBos = WORD_EOS_BOS
                this.wordEos = WORD_EOS_BOS

                this.wordsGetter = BiFunction { spell, index ->
                    val confirmed = confirmedPhraseWords?.get(index)
                    if (confirmed != null) {
                        setOf(confirmed)
                    } else {
                        // Note: 在词典表中未收录的拼音，直接返回 WORD_IGNORED，以表示待忽略字
                        pinyinCharsIdAndWordIdsMap.getOrDefault(spell, setOf(WORD_IGNORED))
                    }
                }
            }
        }
        val viterbi = Viterbi.calcViterbi(pinyinCharsIdList, transProb, options)

        // 取出最佳短语
        return Viterbi.getBestPhraseFromViterbi(viterbi, pinyinCharsIdList.size, top)
    }

    /**
     * 保存用户输入的拼音短语
     *
     * @param reverse
     *         是否反向操作，即，撤销对输入短语的保存
     */
    @JvmStatic
    fun saveUsedPinyinPhrase(db: SQLiteDatabase, phrase: List<PinyinWord>, reverse: Boolean) {
        if (phrase.isEmpty()) {
            return
        }

        val hmm = calcTransProb(phrase)
        saveHmm(db, hmm, reverse)
    }

    /**
     * 更新 [Hmm] 数据
     * <p/>
     * 注意，[Hmm] 中的字数据应该为<code>'拼音字 id' + ':' + '拼音字母组合 id'</code>
     *
     * @param reverse
     *         是否反向更新，即，减掉 HMM 数据
     */
    @JvmStatic
    fun saveHmm(db: SQLiteDatabase, hmm: Hmm, reverse: Boolean) {
        // =============================================================================
        // @return ['word_id_', 'spell_chars_id_']
        val extractWordIds = Function<String, Array<String>> { s -> s.split(":").toTypedArray() }

        val phraseWordDataGetter = Function<Boolean, List<Array<Any?>>> { updated ->
            hmm.wordWeight.keys.map { key ->
                val wordIds = extractWordIds.apply(key)
                val value = hmm.wordWeight[key]

                if (updated) {
                    arrayOf<Any?>(value, wordIds[0])
                } else {
                    arrayOf<Any?>(value, wordIds[0], wordIds[1])
                }
            }
        }

        if (!reverse) {
            val params = object : SQLiteRawUpsertParams() {
                init {
                    // Note: 确保更新和新增的参数位置相同
                    this.updateClause = "update phrase_word " +
                        " set weight_user_ = weight_user_ + ? " +
                        " where word_id_ = ?"
                    this.insertClause = "insert into phrase_word (" +
                        "   weight_app_, weight_user_," +
                        "   word_id_, spell_chars_id_" +
                        " ) values (0, ?, ?, ?)"

                    this.insertParamsList = phraseWordDataGetter.apply(false)
                    this.updateParamsGetter = Function { i -> this.insertParamsList[i].copyOf(2) }
                }
            }
            upsertSQLite(db, params)
        } else {
            execSQLite(
                db, "update phrase_word " +
                    " set weight_user_ = max(weight_user_ - ?, 0) " +
                    " where word_id_ = ?", phraseWordDataGetter.apply(true)
            )
        }

        // ==============================================================================
        val getWordId = Function<String, Array<String>> { s ->
            // EOS 用 -1 代替（句尾字）
            // BOS 用 -1 代替（句首字）
            // TOTAL 用 -2 代替（句子总数）
            if (Hmm.EOS == s || Hmm.BOS == s) {
                arrayOf("$WORD_EOS_BOS", "$WORD_EOS_BOS")
            } else if (Hmm.TOTAL == s) {
                arrayOf("$WORD_TOTAL", "$WORD_TOTAL")
            } else {
                extractWordIds.apply(s)
            }
        }

        val phraseTransProbDataGetter = Function<Boolean, List<Array<Any?>>> { updated ->
            val phraseTransProbData = ArrayList<Array<Any?>>()

            hmm.transProb.forEach { curr, prob ->
                val currIds = getWordId.apply(curr)

                prob.forEach { prev, value ->
                    val prevIds = getWordId.apply(prev)

                    phraseTransProbData.add(
                        if (updated) {
                            arrayOf<Any?>(value, currIds[0], prevIds[0])
                        } else {
                            arrayOf<Any?>(
                                value, currIds[0], prevIds[0],
                                currIds[1], prevIds[1]
                            )
                        }
                    )
                }
            }
            phraseTransProbData
        }

        if (!reverse) {
            val params = object : SQLiteRawUpsertParams() {
                init {
                    // Note: 确保更新和新增的参数位置相同
                    this.updateClause = "update phrase_trans_prob" +
                        " set value_user_ = value_user_ + ?" +
                        " where word_id_ = ? and prev_word_id_ = ?"
                    this.insertClause = "insert into phrase_trans_prob (" +
                        "   value_app_, value_user_," +
                        "   word_id_, prev_word_id_," +
                        "   word_spell_chars_id_, prev_word_spell_chars_id_" +
                        " ) values (0, ?, ?, ?, ?, ?)"

                    this.insertParamsList = phraseTransProbDataGetter.apply(false)
                    this.updateParamsGetter = Function { i -> this.insertParamsList[i].copyOf(3) }
                }
            }
            upsertSQLite(db, params)
        } else {
            execSQLite(
                db,
                "update phrase_trans_prob" +
                    " set value_user_ = max(value_user_ - ?, 0)" +
                    " where word_id_ = ? and prev_word_id_ = ?",
                phraseTransProbDataGetter.apply(true)
            )
        }

        if (reverse) {
            // 清理无用数据
            execSQLite(
                db,
                "delete from phrase_word where weight_app_ = 0 and weight_user_ = 0",
                "delete from phrase_trans_prob where value_app_ = 0 and value_user_ = 0"
            )
        }
    }

    /** 计算给定短语的 [Hmm.transProb] 数据 */
    private fun calcTransProb(phrase: List<PinyinWord>): Hmm {
        return Hmm.calcTransProb(
            phrase.map { w ->
                // 以 拼音字 id 与 拼音字母组合 id 代表短语中的字
                "${w.id}:${w.spell!!.charsId}"
            }
        )
    }

    private fun queryTransProb(
        db: SQLiteDatabase, spellCharsIdList: List<Int>, consumer: Consumer<DBUtils.SQLiteRow>
    ) {
        // 短语前后序拼音组合
        val charsIdPairList = ArrayList<Array<Int>>(spellCharsIdList.size + 1)
        for (i in 0..spellCharsIdList.size) {
            val prevCharsId = if (i == 0) WORD_EOS_BOS else spellCharsIdList[i - 1]
            val currCharsId = if (i == spellCharsIdList.size) WORD_EOS_BOS else spellCharsIdList[i]

            charsIdPairList.add(arrayOf(prevCharsId, currCharsId))
            // 当前拼音字都需包含 TOTAL 列，以得到其转移总数
            charsIdPairList.add(arrayOf(WORD_TOTAL, currCharsId))
        }

        val params = object : SQLiteRawQueryParams<Void>() {
            init {
                // Note: 直接拼接参数，以避免参数解析
                this.clause = "select distinct * " +
                    " from phrase_trans_prob " +
                    " where "
                    // Note: 低版本不支持 where (a, b) in ((1, 2), (3, 4), ...) 形式，只能采用 or 实现
                    charsIdPairList
                        .joinToString(" or ") { pair ->
                            "(prev_word_spell_chars_id_, word_spell_chars_id_)" +
                                " = (${pair[0]}, ${pair[1]})"
                        }

                this.voidReader = consumer
            }
        }
        rawQuerySQLite(db, params)
    }
}