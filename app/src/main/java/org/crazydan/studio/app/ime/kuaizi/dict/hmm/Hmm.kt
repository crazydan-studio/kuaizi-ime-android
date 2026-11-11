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

/**
 * - 《基于 HMM 的拼音输入法》：https://zhuanlan.zhihu.com/p/508599305<br>
 * - 《自制输入法：拼音输入法与 HMM》: https://elliot00.com/posts/input-method-hmm
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2024-10-20
 */
class Hmm {
    /** 汉字权重，其结构为 <code>{'字': 出现次数, ...}</code> */
    @JvmField
    val wordWeight: MutableMap<String, Int> = HashMap()
    /** 汉字（状态）间转移概率，其结构为 <code>{'当前字': {'前序字': 出现次数}, ...}</code> */
    @JvmField
    val transProb: MutableMap<String, MutableMap<String, Int>> = HashMap()

    companion object {
        /** 短语句尾符号 */
        const val EOS = "EOS"
        /** 短语句首符号 */
        const val BOS = "BOS"
        /** 短语总数 */
        const val TOTAL = "TOTAL"

        /**
         * 计算含出现次数的短语中的汉字（状态）间转移概率
         *
         * @param phraseCountMap
         *         结构为 <code>{'字1,字2,...': 出现次数}</code>
         */
        @JvmStatic
        fun calcTransProb(phraseCountMap: Map<String, Int>): Hmm {
            val hmm = Hmm()

            phraseCountMap.forEach { (phrase, count) ->
                calcTransProb(hmm, phrase.split(","), count)
            }

            return hmm
        }

        /**
         * 计算单个短语中的汉字（状态）间转移概率
         *
         * @param phraseWordList
         *         短语中的字列表
         */
        @JvmStatic
        fun calcTransProb(phraseWordList: List<String>): Hmm {
            return calcTransProb(Hmm(), phraseWordList, 1)
        }

        /**
         * 累积计算指定短语中的汉字（状态）间转移概率
         * <p/>
         * <code>转移概率 = math.log(前序字出现次数 / total)</code>
         * <p/>
         * 当前字为 EOS 且其前序为 BOS 的转移次数即为 训练的句子总数，
         * 而各个包含 BOS 前序的字即为句首字，且其出现次数即为 BOS 的值
         *
         * @param phraseWordList
         *         短语中的字列表
         * @param count
         *         短语出现的次数
         */
        private fun calcTransProb(
            hmm: Hmm, phraseWordList: List<String>, count: Int
        ): Hmm {
            val phraseWordWeight = HashMap<String, Int>()
            val phraseTransProb = HashMap<String, MutableMap<String, Int>>()

            val wordTotal = phraseWordList.size
            for (i in 0..wordTotal) {
                val curr = if (i == wordTotal) EOS else phraseWordList[i]

                // 仅短语内字数大于 1 时，才计算转移概率
                if (wordTotal > 1) {
                    val prev = if (i == 0) BOS else phraseWordList[i - 1]

                    val prob = phraseTransProb.computeIfAbsent(curr) { HashMap() }
                    // 前序字和总量需累加
                    for (key in arrayOf(prev, TOTAL)) {
                        prob.compute(key) { _, v -> (v ?: 0) + 1 }
                    }
                }

                if (i < wordTotal) {
                    phraseWordWeight.compute(curr) { _, v -> (v ?: 0) + 1 }
                }
            }

            // 累积短语出现次数
            phraseTransProb.forEach { curr, prob ->
                val hmmProb = hmm.transProb.computeIfAbsent(curr) { HashMap() }

                prob.forEach { prev, value ->
                    hmmProb.compute(prev) { _, v -> (v ?: 0) + (value * count) }
                }
            }

            phraseWordWeight.forEach { word, value ->
                hmm.wordWeight.compute(word) { _, v -> (v ?: 0) + (value * count) }
            }

            return hmm
        }
    }
}