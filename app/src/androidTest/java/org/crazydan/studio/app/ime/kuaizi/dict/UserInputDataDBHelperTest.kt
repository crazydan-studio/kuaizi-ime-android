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
import org.crazydan.studio.app.ime.kuaizi.common.utils.CharUtils
import org.crazydan.studio.app.ime.kuaizi.common.utils.DBUtils
import org.crazydan.studio.app.ime.kuaizi.dict.db.PinyinDBHelper.getWordId
import org.crazydan.studio.app.ime.kuaizi.dict.db.UserInputDataDBHelper.enableAllPrintableEmojis
import org.crazydan.studio.app.ime.kuaizi.dict.db.UserInputDataDBHelper.getAllGroupedEmojis
import org.crazydan.studio.app.ime.kuaizi.dict.db.UserInputDataDBHelper.getEmoji
import org.crazydan.studio.app.ime.kuaizi.dict.db.UserInputDataDBHelper.getEmojisByKeyword
import org.crazydan.studio.app.ime.kuaizi.dict.db.UserInputDataDBHelper.getLatinsByStarts
import org.crazydan.studio.app.ime.kuaizi.dict.db.UserInputDataDBHelper.saveUsedEmojis
import org.crazydan.studio.app.ime.kuaizi.dict.db.UserInputDataDBHelper.saveUsedLatins
import org.junit.Assert
import org.junit.Test
import org.junit.runner.RunWith
import java.util.LinkedHashSet
import java.util.function.Function

@RunWith(AndroidJUnit4::class)
class UserInputDataDBHelperTest : IMEditorDictBaseTest() {

    @Test
    fun test_query_grouped_emojis() {
        val dict = IMEditorDict.instance()
        val db = dict.getDB()!!

        val top = 10
        var emojis = getAllGroupedEmojis(db, top)
        emojis.groups.forEach { (group, emojiList) ->
            Log.i(LOG_TAG,
                  group + ": " + emojiList.joinToString(", ") { emoji ->
                      emoji.value + ":" + emoji.id
                  })
        }

        // <<<<<<<<<<<<<<<<<<<<< 更新使用权重
        val usedEmojis = arrayOf(
            "\uD83D\uDE00", // 😀
            "\uD83D\uDE00", // 😀
            "\uD83D\uDE00", // 😀
            "\uD83D\uDC4B", // 👋
            "\uD83D\uDC4B", // 👋
            "\uD83D\uDC35", // 🐵
            "\uD83C\uDF83", // 🎃
            "\uD83C\uDF47", // 🍇
        )
        val usedEmojiIdList = usedEmojis.map { emoji -> getEmoji(db, emoji)!!.id!! }
        saveUsedEmojis(db, usedEmojiIdList, false)

        emojis = getAllGroupedEmojis(db, top)
        val generalEmojiList = emojis.groups[Emojis.GROUP_GENERAL]
        Assert.assertNotNull(generalEmojiList)

        // Note: 直接调用 LinkedHashSet#toArray 将报方法不存在
        Assert.assertArrayEquals(LinkedHashSet(usedEmojiIdList).toTypedArray(),
                                 generalEmojiList!!.map { w -> w.id!! }.toTypedArray())
        Log.i(LOG_TAG,
              Emojis.GROUP_GENERAL + ": " + generalEmojiList.joinToString(", ") { w ->
                  w.value + ":" + w.id + ":" + w.weight
              })
        // >>>>>>>>>>>>>>>>>>>>>>>

        // <<<<<<<<<<<<<< 撤销使用
        saveUsedEmojis(db, usedEmojiIdList, true)

        emojis = getAllGroupedEmojis(db, top)
        Assert.assertNotNull(emojis.groups[Emojis.GROUP_GENERAL])
        Assert.assertTrue(emojis.groups[Emojis.GROUP_GENERAL]!!.isEmpty())
        // >>>>>>>>>>>>>>
    }

    @Test
    fun test_query_emojis_by_keyword() {
        val dict = IMEditorDict.instance()
        val db = dict.getDB()!!

        val keywordIdsList = listOf("地球", "笑脸").map { keyword ->
            keyword.map { w -> getWordId(db, w.toString()) }.toTypedArray()
        }
        val emojiList = getEmojisByKeyword(db, keywordIdsList, 10)

        Assert.assertNotEquals(0, emojiList.size)
        Log.i(LOG_TAG, emojiList.joinToString(", ") { w -> w.value ?: "" })
    }

    @Test
    fun test_enable_all_printable_emojis() {
        val dict = IMEditorDict.instance()
        val db = dict.getDB()!!

        val params = DBUtils.SQLiteQueryParams<String?>()
        params.table = "meta_emoji"
        params.columns = arrayOf("value_")

        params.reader = Function<DBUtils.SQLiteRow, String?> { row ->
            val value = row.getString("value_")

            if (!CharUtils.isPrintable(value!!)) {
                value
            } else {
                null
            }
        }
        val notPrintableEmojis = DBUtils.querySQLite(db, params)
        Assert.assertFalse(notPrintableEmojis.isEmpty())
        Log.i(LOG_TAG,
              "Not printable emojis (" + notPrintableEmojis.size + "): " + notPrintableEmojis.joinToString(", "))

        enableAllPrintableEmojis(db)

        val emojis = getAllGroupedEmojis(db, 0)

        emojis.groups.forEach { (group, list) ->
            list.forEach { emoji ->
                Assert.assertTrue(CharUtils.isPrintable(emoji.value!!))
            }
        }
    }

    @Test
    fun test_query_latins() {
        val dict = IMEditorDict.instance()
        val db = dict.getDB()!!

        val samples = listOf("I love China", "I love earth", "I love you")
        for (sample in samples) {
            val latins = sample.split("\\s+".toRegex())

            saveUsedLatins(db, latins, false)
        }

        var latins = getLatinsByStarts(db, "lov", 5)
        Assert.assertEquals(1, latins.size)
        Assert.assertEquals("love", latins[0])

        latins = getLatinsByStarts(db, "Ch", 5)
        Assert.assertEquals(1, latins.size)
        Assert.assertEquals("China", latins[0])
    }

    companion object {
        private const val LOG_TAG = "UserInputDataDBHelperTest"
    }
}
