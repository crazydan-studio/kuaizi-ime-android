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
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.crazydan.studio.app.ime.kuaizi.IMEditorDict
import org.crazydan.studio.app.ime.kuaizi.IMEditorDictBaseTest
import org.crazydan.studio.app.ime.kuaizi.common.utils.CollectionUtils
import org.crazydan.studio.app.ime.kuaizi.core.input.word.PinyinWord
import org.crazydan.studio.app.ime.kuaizi.dict.db.HmmDBHelper.predictPinyinPhrase
import org.crazydan.studio.app.ime.kuaizi.dict.db.HmmDBHelper.saveUsedPinyinPhrase
import org.crazydan.studio.app.ime.kuaizi.dict.db.PinyinDBHelper.getAllPinyinWordsByCharsId
import org.crazydan.studio.app.ime.kuaizi.dict.db.PinyinDBHelper.getFirstBestPinyinWord
import org.crazydan.studio.app.ime.kuaizi.dict.db.PinyinDBHelper.getPinyinWord
import org.crazydan.studio.app.ime.kuaizi.dict.db.PinyinDBHelper.getPinyinWordsByWordId
import org.crazydan.studio.app.ime.kuaizi.dict.db.PinyinDBHelper.getTopBestPinyinWordIds
import org.junit.Assert
import org.junit.Test
import org.junit.runner.RunWith
import java.util.HashMap
import java.util.function.Function

@RunWith(AndroidJUnit4::class)
class PinyinDBHelperTest : IMEditorDictBaseTest() {

    @Test
    fun test_hmm_predict_phrase() {
        val dict = IMEditorDict.instance().usePinyinDict()
        val db = IMEditorDict.instance().getDB()!!

        val sampleMap = HashMap<String, String>()
        sampleMap.put("zhong,hua,ren,min,gong,he,guo,wan,sui",
                      "中:zhōng,华:huá,人:rén,民:mín,共:gòng,和:hé,国:guó,万:wàn,岁:suì")
        sampleMap.put("shi,jie,ren,min,da,tuan,jie,wan,sui",
                      "世:shì,界:jiè,人:rén,民:mín,大:dà,团:tuán,结:jié,万:wàn,岁:suì")

        sampleMap.forEach { (pinyinCharsStr, expectWordStr) ->
            val pinyinCharsIdList = getPinyinCharsIdList(dict, *pinyinCharsStr.split(",").toTypedArray())

            var phraseList = getTop5Phrases(db, pinyinCharsStr, pinyinCharsIdList)

            var bestPhrase = CollectionUtils.first(phraseList)
            Assert.assertNotNull(bestPhrase)

            if (bestPhrase != expectWordStr) {
                // 预测得到的短语与预期的不符
                Log.i(LOG_TAG, pinyinCharsStr + " hasn't expected phrase, try again")
            }

            val phraseWordList = expectWordStr.split(",").map { word ->
                val splits = word.split(":")
                getPinyinWord(db, splits[0], splits[1])!!
            }

            saveUsedPinyinPhrase(db, phraseWordList, false)

            phraseList = getTop5Phrases(db, pinyinCharsStr, pinyinCharsIdList)
            bestPhrase = CollectionUtils.first(phraseList)

            Assert.assertEquals(expectWordStr, bestPhrase)
        }
    }

    @Test
    fun test_predict_new_phrase_after_used() {
        val dict = IMEditorDict.instance().usePinyinDict()
        val db = IMEditorDict.instance().getDB()!!

        val pinyinCharsStr = "wo,ai,kuai,zi,shu,ru,fa"
        val usedPhrase = "筷:kuài,字:zì,输:shū,入:rù,法:fǎ"
        val expectedPhrase = "我:wǒ,爱:ài," + usedPhrase
        val pinyinCharsIdList = getPinyinCharsIdList(dict, *pinyinCharsStr.split(",").toTypedArray())

        var phraseList = getTopPhrases(db, pinyinCharsStr, pinyinCharsIdList, 1)
        var bestPhrase = CollectionUtils.first(phraseList)
        Assert.assertNotEquals(expectedPhrase, bestPhrase)

        val phraseWordList = usedPhrase.split(",").map { word ->
            val splits = word.split(":")
            getPinyinWord(db, splits[0], splits[1])!!
        }
        saveUsedPinyinPhrase(db, phraseWordList, false)

        phraseList = getTopPhrases(db, pinyinCharsStr, pinyinCharsIdList, 1)
        bestPhrase = CollectionUtils.first(phraseList)
        Assert.assertEquals(expectedPhrase, bestPhrase)
    }

    @Test
    fun test_predict_phrase_with_confirmed_word() {
        val dict = IMEditorDict.instance().usePinyinDict()
        val db = IMEditorDict.instance().getDB()!!

        val pinyinCharsStr = "shi,jie,da,yu,zhou"
        val expectedPhrase = "世:shì,界:jiè,大:dà,宇:yǔ,宙:zhòu"
        val pinyinCharsIdList = getPinyinCharsIdList(dict, *pinyinCharsStr.split(",").toTypedArray())

        var phraseList = getTopPhrases(db, pinyinCharsStr, pinyinCharsIdList, 1)
        var bestPhrase = CollectionUtils.first(phraseList)
        Assert.assertNotEquals(expectedPhrase, bestPhrase)

        val shi = getPinyinWord(db, "世", "shì")!!
        val da = getPinyinWord(db, "大", "dà")!!
        val yu = getPinyinWord(db, "宇", "yǔ")!!
        val confirmedPhraseWords = HashMap<Int, Int>()
        confirmedPhraseWords.put(0, shi.id!!)
        confirmedPhraseWords.put(2, da.id!!)
        confirmedPhraseWords.put(3, yu.id!!)

        phraseList = getTopPhrases(db, pinyinCharsStr, pinyinCharsIdList, 1, confirmedPhraseWords)
        bestPhrase = CollectionUtils.first(phraseList)
        Assert.assertEquals(expectedPhrase, bestPhrase)
    }

    @Test
    fun test_predict_phrase_with_not_record_pinyin() {
        val dict = IMEditorDict.instance().usePinyinDict()
        val db = IMEditorDict.instance().getDB()!!

        // 在词典表中未收录的拼音不影响词组预测，相应位置置空
        val pinyinCharsStr = "zi,m,zhong,guo"
        val expectedPhrase = "子:zǐ,,中:zhōng,国:guó"
        val pinyinCharsIdList = getPinyinCharsIdList(dict, *pinyinCharsStr.split(",").toTypedArray())

        val phraseList = getTopPhrases(db, pinyinCharsStr, pinyinCharsIdList, 1)
        val bestPhrase = CollectionUtils.first(phraseList)
        Assert.assertEquals(expectedPhrase, bestPhrase)
    }

    @Test
    fun test_top_candidate_words() {
        val dict = IMEditorDict.instance().usePinyinDict()
        val db = IMEditorDict.instance().getDB()!!

        val samples = arrayOf("zhong", "guo")
        for (pinyinChars in samples) {
            val pinyinCharsId = dict.getPinyinCharsTree().getCharsId(pinyinChars)
            Assert.assertNotNull(pinyinCharsId)

            val wordMap = getAllPinyinWordsByCharsId(db, pinyinCharsId)
                .associateByTo(HashMap()) { w -> w.id!! }

            val top = 10
            val wordList = getTopBestPinyinWordIds(db, pinyinCharsId, userPhraseBaseWeight, top)
                .map { wordMap[it]!! }
            Assert.assertTrue(wordList.size <= top && !wordList.isEmpty())

            val result = wordList.joinToString(", ") { w -> w.value + ":" + w.spell!!.value }

            Log.i(LOG_TAG, pinyinChars + " => " + result)

            val first = getFirstBestPinyinWord(db, pinyinCharsId, userPhraseBaseWeight)
            Assert.assertNotNull(first)
            Log.i(LOG_TAG, pinyinChars + " 的最佳拼音字：" + first!!.value + ":" + first.spell!!.value)
        }
    }

    @Test
    fun test_word_variant() {
        val dict = IMEditorDict.instance().usePinyinDict()
        val db = IMEditorDict.instance().getDB()!!

        val pinyinChars = "guo"
        val pinyinCharsId = dict.getPinyinCharsTree().getCharsId(pinyinChars)
        var wordList = getAllPinyinWordsByCharsId(db, pinyinCharsId)

        wordList = wordList.filter { w -> w.variant != null }
        Assert.assertNotEquals(0, wordList.size)

        Log.i(LOG_TAG,
              pinyinChars + " => " + wordList.joinToString(", ") { w ->
                  w.value + ":" + w.spell!!.value + ":" + w.variant
              })
    }

    private fun getTop5Phrases(
        db: SQLiteDatabase, pinyinCharsStr: String, pinyinCharsIdList: List<Int>
    ): List<String> {
        return getTopPhrases(db, pinyinCharsStr, pinyinCharsIdList, 5, null)
    }

    private fun getTopPhrases(
        db: SQLiteDatabase, pinyinCharsStr: String, pinyinCharsIdList: List<Int>, top: Int
    ): List<String> {
        return getTopPhrases(db, pinyinCharsStr, pinyinCharsIdList, top, null)
    }

    private fun getTopPhrases(
        db: SQLiteDatabase, pinyinCharsStr: String, pinyinCharsIdList: List<Int>, top: Int,
        confirmedPhraseWords: Map<Int, Int>?
    ): List<String> {
        val phraseList = predictPinyinPhrase( //
            db, pinyinCharsIdList, confirmedPhraseWords, //
            userPhraseBaseWeight, top //
        ).map { phrase ->
            val wordMap = getPinyinWordsByWordId(db, phrase.toHashSet())

            phrase.joinToString(",") { id ->
                wordMap[id]?.let { w -> w.value + ":" + w.spell!!.value } ?: ""
            }
        }

        Assert.assertNotEquals(0, phraseList.size)
        phraseList.forEach { phrase ->
            Log.i(LOG_TAG, pinyinCharsStr + ": " + phrase)
        }

        return phraseList
    }

    companion object {
        private const val LOG_TAG = "PinyinDBHelperTest"

        private const val userPhraseBaseWeight = 500

        /** 获取拼音字母组合的 id 列表 */
        @JvmStatic
        fun getPinyinCharsIdList(dict: PinyinDict, vararg pinyinCharsArray: String): List<Int> {
            return getPinyinCharsIdList(dict, pinyinCharsArray.toList())
        }

        /** 获取拼音字母组合的 id 列表 */
        @JvmStatic
        fun getPinyinCharsIdList(dict: PinyinDict, pinyinCharsList: List<String>): List<Int> {
            return pinyinCharsList.map { chars -> dict.getPinyinCharsTree().getCharsId(chars)!! }
        }
    }
}
