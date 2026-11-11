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

package org.crazydan.studio.app.ime.kuaizi.dict.hmm

import java.util.HashMap
import java.util.function.BiFunction

/**
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2024-10-31
 */
object Viterbi {

    open class Options {
        /** 代表 [Hmm.TOTAL] 的字标识 */
        @JvmField
        var wordTotal: Int? = null

        /** 代表 [Hmm.EOS] 的字标识 */
        @JvmField
        var wordEos: Int? = null

        /** 代表 [Hmm.BOS] 的字标识 */
        @JvmField
        var wordBos: Int? = null

        /** 根据读音及其所在位置获取可选字列表的函数 */
        @JvmField
        var wordsGetter: BiFunction<Int, Int, Set<Int>>? = null
    }

    /**
     * 从 Viterbi 矩阵中获取前 <code>top</code> 个最佳短语
     *
     * @param top
     *         最佳匹配结果数
     * @return 列表元素为 短语的拼音字 id 数组，且列表中最靠前的为匹配权重最高的短语
     */
    @JvmStatic
    fun getBestPhraseFromViterbi(
        viterbi: Array<Map<Int, Array<Any?>>>, phraseSize: Int, top: Int
    ): List<Array<Int>> {
        // <<<<<<<<<<<<< 对串进行回溯即可得对应拼音的汉字
        val lastIndex = phraseSize - 1

        // 结构: viterbiWords[n] = [[probability, s], ...]，其每一纵列是一个短语的字数组
        val viterbiWords = arrayOfNulls<Array<Array<Any?>>>(lastIndex + 1)

        // Note：取概率最大的前 top 个末尾汉字
        viterbiWords[lastIndex] = viterbi[lastIndex].entries
            .map { entry ->
                val pair = entry.value
                val prob = pair[0] as Double
                arrayOf<Any?>(prob, entry.key)
            }
            .sortedWith(Comparator { a, b ->
                java.lang.Double.compare(b[0] as Double, a[0] as Double)
            })
            .take(top)
            .toTypedArray()

        for (currIndex in lastIndex - 1 downTo 0) {
            val nextIndex = currIndex + 1

            viterbiWords[currIndex] = viterbiWords[nextIndex]!!.map { pair ->
                val wordId = pair[1] as Int
                val newPair = viterbi[nextIndex][wordId]!!
                newPair
            }.toTypedArray()
        }

        // <<<<<<<<<<<< 获取最佳预测的短语列表
        val phrases = ArrayList<Array<Int>>(top)
        // Note: 需做二维数组的行列翻转才能得到短语的字数组
        for (i in viterbiWords.indices) {
            val viterbiWord = viterbiWords[i]!!

            for (j in viterbiWord.indices) {
                var phraseWord: Array<Int>
                if (i == 0) {
                    phraseWord = Array(viterbiWords.size) { 0 }
                    phrases.add(phraseWord)
                } else {
                    phraseWord = phrases[j]
                }

                val wordId = viterbiWord[j][1] as Int
                phraseWord[i] = wordId
            }
        }

        return phrases
    }

    /**
     * 计算 Viterbi 矩阵
     * <p/>
     * https://zh.wikipedia.org/wiki/%E7%BB%B4%E7%89%B9%E6%AF%94%E7%AE%97%E6%B3%95#.E4.BE.8B.E5.AD.90
     *
     * @param spellList
     *         读音列表
     * @param transProb
     *         汉字（状态）间转移概率
     */
    @JvmStatic
    fun calcViterbi(
        spellList: List<Int>, transProb: Map<Int, Map<Int, Int>>, options: Options
    ): Array<Map<Int, Array<Any?>>> {
        // https://github.com/wmhst7/THU_AI_Course_Pinyin
        val total = spellList.size
        // 用于 log 平滑时所取的最小值，用于代替 0
        val minProb = -50.0
        // pos 是目前节点的位置，word 为当前汉字即当前状态，
        // probability 为从 pre_word 上一汉字即上一状态转移到目前状态的概率
        // viterbi[pos][word] = (probability, pre_word)
        val viterbi: Array<Map<Int, Array<Any?>>> = Array(total) { HashMap<Int, Array<Any?>>() }

        // 句子总数: word_id_ == -1 且 prev_word_id_ == -2
        val phraseTotal = getTransProbValue(transProb, options.wordEos, options.wordTotal)

        val lastIndex = total - 1
        for (i in -1 until lastIndex) {
            val prevIndex = i
            val currentIndex = prevIndex + 1

            val currentSpell = spellList[currentIndex]
            val currentWords = options.wordsGetter!!.apply(currentSpell, currentIndex)
            assert(currentWords != null)

            // Note：句首字的前序字设为 -1
            val prevSpell = if (prevIndex < 0) null else spellList[prevIndex]
            val prevWords = if (prevSpell == null) {
                setOf(options.wordBos!!)
            } else {
                options.wordsGetter!!.apply(prevSpell, prevIndex)
            }
            assert(prevWords != null)

            val currentWordViterbi = viterbi[currentIndex] as MutableMap<Int, Array<Any?>>

            // 遍历 current_words 和 prev_words，找出所有可能与当前拼音相符的汉字 curr_word，
            // 利用动态规划算法从前往后，推出每个拼音汉字状态的概率
            // viterbi[curr_index][curr_word] = {prob, prev}
            currentWords.forEach { currentWord ->
                var result: Array<Any?>? = null
                for (prevWord in prevWords) {
                    var prob = 0.0

                    // 句首字的初始概率 = math.log(句首字出现次数 / 句子总数)
                    if (currentIndex == 0) {
                        prob += calcViterbiProb(
                            // 句首字的出现次数
                            getTransProbValue(transProb, currentWord, options.wordBos),
                            phraseTotal, minProb
                        )
                    } else {
                        val pair = viterbi[prevIndex][prevWord]!!
                        prob += pair[0] as Double
                    }

                    prob += calcViterbiProb(
                        // 前序拼音字的出现次数
                        getTransProbValue(transProb, currentWord, prevWord),
                        // 当前拼音字的转移总数
                        getTransProbValue(transProb, currentWord, options.wordTotal),
                        minProb
                    )

                    // 加上末尾字的转移概率
                    if (currentIndex == lastIndex) {
                        prob += calcViterbiProb(
                            getTransProbValue(transProb, options.wordEos, currentWord),
                            phraseTotal, minProb
                        )
                    }

                    val pair = arrayOf<Any?>(prob, prevWord)
                    if (result == null || java.lang.Double.compare(result[0] as Double, pair[0] as Double) < 0) {
                        result = pair
                    }
                }

                currentWordViterbi[currentWord] = result!!
            }
        }

        return viterbi
    }

    @JvmStatic
    fun getTransProbValue(
        transProb: Map<Int, Map<Int, Int>>, currWord: Int?, prevWord: Int?
    ): Int {
        val prob = transProb[currWord] ?: return 0

        val value = prob[prevWord] ?: return 0
        return value
    }

    @JvmStatic
    fun calcViterbiProb(count: Int, total: Int, min: Double): Double {
        return if (count == 0 || total == 0) min else Math.log(count * 1.0 / total)
    }
}