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
import org.crazydan.studio.app.ime.kuaizi.core.input.CharInput
import org.crazydan.studio.app.ime.kuaizi.core.input.InputWord
import org.crazydan.studio.app.ime.kuaizi.core.input.word.PinyinWord
import org.crazydan.studio.app.ime.kuaizi.core.key.CharKey
import org.crazydan.studio.app.ime.kuaizi.dict.db.HmmDBHelper.saveUsedPinyinPhrase
import org.crazydan.studio.app.ime.kuaizi.dict.db.PinyinDBHelper.getPinyinWord
import org.junit.Assert
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PinyinDictTest : IMEditorDictBaseTest() {

    @Test
    fun test_findTopBestMatchedPhrase() {
        val dict = IMEditorDict.instance().usePinyinDict()
        val db = IMEditorDict.instance().getDB()!!

        // 预备词库
        val usedPhrase = "这:zhè,是:shì,输:shū,入:rù,法:fǎ"
        val phraseWordList = usedPhrase.split(",").map { word ->
            val splits = word.split(":")
            getPinyinWord(db, splits[0], splits[1])!!
        }
        saveUsedPinyinPhrase(db, phraseWordList, false)

        // 中英文混合的词组预测：英文被忽略掉
        val inputCharsArray = arrayOf("zhe", "shi", "Android", "shu", "ru", "fa")
        val inputs = parseCharInputs(dict, inputCharsArray)

        val phrases = dict.findTopBestMatchedPhrase(inputs, null, 1)
        Assert.assertEquals(1, phrases.size)

        val phrase = phrases[0]
        Assert.assertEquals(inputs.size, phrase.size)

        for (i in inputs.indices) {
            val input = inputs[i]
            val word = phrase[i]
            input.setWord(word)
        }

        val phraseText = inputs.joinToString(" ") { input ->
            if (input.hasWord()) input.getWord().toString() else input.getJoinedKeyChars()
        }
        Log.i(LOG_TAG, inputCharsArray.joinToString(",") + ": " + phraseText)
        Assert.assertEquals("这(zhè) 是(shì) Android 输(shū) 入(rù) 法(fǎ)", phraseText)
    }

    private fun parseCharInputs(dict: PinyinDict, texts: Array<String>): List<CharInput> {
        return texts.map { text ->
            val input = CharInput.from(CharKey.from(text))

            if (dict.getPinyinCharsTree().isPinyinCharsInput(input)) {
                // Note: 这里仅用于标记输入为拼音输入
                input.setWord(PinyinWord.build(PinyinWord.Builder.noop))
            }

            input
        }
    }

    companion object {
        private const val LOG_TAG = "PinyinDictTest"
    }
}
