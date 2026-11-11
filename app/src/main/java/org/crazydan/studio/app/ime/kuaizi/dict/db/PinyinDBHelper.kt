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
import org.crazydan.studio.app.ime.kuaizi.common.utils.CollectionUtils
import org.crazydan.studio.app.ime.kuaizi.common.utils.DBUtils.SQLiteQueryParams
import org.crazydan.studio.app.ime.kuaizi.common.utils.DBUtils.SQLiteRawQueryParams
import org.crazydan.studio.app.ime.kuaizi.common.utils.DBUtils.SQLiteRow
import org.crazydan.studio.app.ime.kuaizi.common.utils.DBUtils.createSQLiteArgHolders
import org.crazydan.studio.app.ime.kuaizi.common.utils.DBUtils.querySQLite
import org.crazydan.studio.app.ime.kuaizi.common.utils.DBUtils.rawQuerySQLite
import org.crazydan.studio.app.ime.kuaizi.core.input.word.PinyinWord
import java.util.function.Function

/**
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2024-10-29
 */
object PinyinDBHelper {

    /** 根据字及其拼音获取其[拼音字对象][PinyinWord] */
    @JvmStatic
    fun getPinyinWord(db: SQLiteDatabase, word: String, pinyin: String): PinyinWord? {
        val wordList = queryPinyinWords(
            db,
            "py_.word_ = ? and py_.spell_ = ?",
            arrayOf(word, pinyin),
            null
        )
        return CollectionUtils.first(wordList)
    }

    /** 根据拼音字 id 获取其 [PinyinWord] 对象 */
    @JvmStatic
    fun getPinyinWordsByWordId(db: SQLiteDatabase, pinyinWordIds: Set<Int>): Map<Int, PinyinWord> {
        val argHolders = createSQLiteArgHolders(pinyinWordIds)

        val wordList = queryPinyinWords(
            db,
            "py_.id_ in ($argHolders)",
            pinyinWordIds.map { id -> id.toString() }.toTypedArray(),
            null
        )

        return wordList.associateBy { word -> word.id!! }
    }

    /**
     * 根据拼音字母组合 id 获取其对应的全部[拼音字对象][PinyinWord]
     * <p/>
     * 返回结果已按拼音声调、字形权重排序
     */
    @JvmStatic
    fun getAllPinyinWordsByCharsId(db: SQLiteDatabase, pinyinCharsId: Int?): List<PinyinWord> {
        return queryPinyinWords(db, "py_.spell_chars_id_ = ?", arrayOf("$pinyinCharsId"), null)
    }

    /**
     * 根据拼音字母组合 id 获取其对应的前 <code>top</code> 个拼音字 id
     *
     * @return 结果拼音字的权重均大于 0
     */
    @JvmStatic
    fun getTopBestPinyinWordIds(
        db: SQLiteDatabase, pinyinCharsId: Int?, userPhraseBaseWeight: Int, top: Int
    ): List<Int> {
        val params = object : SQLiteRawQueryParams<Int>() {
            init {
                this.clause = "select distinct" +
                    "   word_id_," +
                    "   ( ifnull(weight_app_, 0) +" +
                    "     ifnull(weight_user_, 0) +"
                    // 补充用户输入的基础权重
                    // Note: SQLite 3.32.0 版本才支持 iif
                    // https://sqlite.org/forum/info/97a66708939d518e
                    "     (case when ifnull(weight_user_, 0) > 0 then ? else 0 end)"
                    // + "     iif(ifnull(weight_user_, 0) > 0, ?, 0)" +
                    "   ) used_weight_" +
                    " from phrase_word" +
                    " where used_weight_ > 0 and spell_chars_id_ = ?" +
                    " order by used_weight_ desc" +
                    " limit ?"

                this.params = arrayOf("$userPhraseBaseWeight", "$pinyinCharsId", "$top")

                this.reader = Function { row -> row.getInt("word_id_") }
            }
        }
        return rawQuerySQLite(db, params)
    }

    /**
     * 根据拼音字母组合 id 获取其第一个最佳拼音字 id
     * <p/>
     * 首先从词典库中选择使用权重最高的拼音字，若不存在，则从拼音的候选字列表中选择第一个
     */
    @JvmStatic
    fun getFirstBestPinyinWord(
        db: SQLiteDatabase, pinyinCharsId: Int?, userPhraseBaseWeight: Int
    ): PinyinWord? {
        val wordIds = getTopBestPinyinWordIds(db, pinyinCharsId, userPhraseBaseWeight, 1)
        val wordId = CollectionUtils.first(wordIds)

        val words: Collection<PinyinWord>
        if (wordId != null) {
            words = getPinyinWordsByWordId(db, setOf(wordId!!)).values
        } else {
            words = queryPinyinWords(db, "py_.spell_chars_id_ = ?", arrayOf("$pinyinCharsId"), 1)
        }

        return CollectionUtils.first(words)
    }

    /**
     * 查询拼音字表 pinyin_word 以获得[拼音字对象][PinyinWord]列表
     * <p/>
     * 注：拼音字对象已包含其繁/简体
     */
    private fun queryPinyinWords(
        db: SQLiteDatabase, queryWhere: String, queryParams: Array<String>?, limit: Int?
    ): List<PinyinWord> {
        val params = object : SQLiteRawQueryParams<PinyinWord>() {
            init {
                this.clause = "select distinct" +
                    "   py_.id_, py_.word_, py_.word_id_," +
                    "   py_.spell_, py_.spell_id_, py_.spell_chars_id_," +
                    "   py_.traditional_," +
                    "   py_.radical_, py_.radical_stroke_count_," +
                    "   py_.variant_" +
                    " from pinyin_word py_" +
                    " where $queryWhere" +
                    " order by"
                    // 按拼音字的使用权重（used_weight_）、字形相似性（glyph_weight_）排序
                    "   py_.used_weight_ desc, py_.glyph_weight_ desc" +
                    (if (limit != null) " limit $limit" else "")

                this.params = queryParams

                this.reader = Function { row -> createPinyinWord(row) }
            }
        }
        return rawQuerySQLite(db, params)
    }

    /** 获取指定汉字的字 id */
    @JvmStatic
    fun getWordId(db: SQLiteDatabase, word: String): Int? {
        val params = object : SQLiteQueryParams<Int>() {
            init {
                this.table = "pinyin_word"
                this.columns = arrayOf("word_id_")
                this.where = "word_ = ?"
                this.params = arrayOf(word)

                this.reader = Function { row -> row.getInt("word_id_") }
            }
        }
        val wordIdList = querySQLite(db, params)

        return CollectionUtils.first(wordIdList)
    }

    private fun createPinyinWord(row: SQLiteRow): PinyinWord {
        // 拼音字 id
        val id = row.getInt("id_")
        // 字
        val value = row.getString("word_")
        // 字形 id
        val glyphId = row.getInt("word_id_")

        // 拼音 id
        val spellId = row.getInt("spell_id_")
        // 拼音
        val spellValue = row.getString("spell_")
        // 拼音字母组合 id
        val spellCharsId = row.getInt("spell_chars_id_")
        val spell = PinyinWord.Spell(spellValue, spellId, spellCharsId)

        val traditional = row.getInt("traditional_") > 0
        val variant = row.getString("variant_")

        val radicalValue = row.getString("radical_")
        val radicalStrokeCount = row.getInt("radical_stroke_count_")
        val radical = PinyinWord.Radical(radicalValue, radicalStrokeCount)

        return PinyinWord.build { b ->
            b.id(id)
                .value(value)
                .spell(spell)
                .glyphId(glyphId)
                .radical(radical)
                .traditional(traditional)
                .variant(variant)
        }
    }
}