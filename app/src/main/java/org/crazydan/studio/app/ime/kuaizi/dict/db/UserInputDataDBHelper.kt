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
import org.crazydan.studio.app.ime.kuaizi.common.utils.CharUtils
import org.crazydan.studio.app.ime.kuaizi.common.utils.CollectionUtils
import org.crazydan.studio.app.ime.kuaizi.common.utils.DBUtils
import org.crazydan.studio.app.ime.kuaizi.common.utils.DBUtils.SQLiteQueryParams
import org.crazydan.studio.app.ime.kuaizi.common.utils.DBUtils.SQLiteRawQueryParams
import org.crazydan.studio.app.ime.kuaizi.common.utils.DBUtils.SQLiteRawUpsertParams
import org.crazydan.studio.app.ime.kuaizi.common.utils.DBUtils.execSQLite
import org.crazydan.studio.app.ime.kuaizi.common.utils.DBUtils.querySQLite
import org.crazydan.studio.app.ime.kuaizi.common.utils.DBUtils.rawQuerySQLite
import org.crazydan.studio.app.ime.kuaizi.common.utils.DBUtils.upsertSQLite
import org.crazydan.studio.app.ime.kuaizi.core.input.InputWord
import org.crazydan.studio.app.ime.kuaizi.core.input.word.EmojiWord
import org.crazydan.studio.app.ime.kuaizi.dict.Emojis
import java.util.function.Consumer
import java.util.function.Function

/**
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2025-03-27
 */
object UserInputDataDBHelper {

    /** 根据表情符号获取其 [表情对象][EmojiWord] */
    @JvmStatic
    fun getEmoji(db: SQLiteDatabase, emoji: String): EmojiWord? {
        val params = object : SQLiteQueryParams<EmojiWord>() {
            init {
                this.table = "meta_emoji"
                this.columns = arrayOf("id_", "value_", "weight_user_ as weight_")
                this.where = "value_ = ?"
                this.params = arrayOf(emoji)

                this.reader = Function { row -> createEmojiWord(row) }
            }
        }
        val emojiList = querySQLite(db, params)

        return CollectionUtils.first(emojiList)
    }

    /**
     * 获取各分组下的所有表情
     *
     * @param groupGeneralCount
     *         [Emojis.GROUP_GENERAL] 分组中的表情数量
     */
    @JvmStatic
    fun getAllGroupedEmojis(db: SQLiteDatabase, groupGeneralCount: Int): Emojis {
        val listCapacity = 500
        val groups = LinkedHashMap<String, MutableList<InputWord>>()
        // Note: 确保常用始终在第一的位置
        val general = ArrayList<InputWord>(listCapacity)
        groups[Emojis.GROUP_GENERAL] = general

        val params = object : SQLiteRawQueryParams<Void>() {
            init {
                // 非常用分组的表情保持其位置不变，以便于快速翻阅
                this.clause = "select id_, value_, weight_, group_ " +
                    " from emoji " +
                    " where enabled_ = 1 " +
                    " order by group_ asc, id_ asc"

                this.voidReader = Consumer { row ->
                    val group = row.getString("group_")
                    val emoji = createEmojiWord(row)

                    if (emoji.weight > 0) {
                        general.add(emoji)
                    }
                    groups.computeIfAbsent(group!!) { ArrayList(listCapacity) }.add(emoji)
                }
            }
        }
        rawQuerySQLite(db, params)

        // 按使用权重收集常用表情
        general.sortWith(Comparator { a, b -> b.weight - a.weight })
        groups[Emojis.GROUP_GENERAL] = ArrayList(CollectionUtils.subList(general, 0, groupGeneralCount))

        return Emojis(groups)
    }

    /**
     * 根据关键字的字 id 获取表情
     *
     * @param keywordIdsList
     *         关键字的[字形][PinyinWord.glyphId] id 列表
     */
    @JvmStatic
    fun getEmojisByKeyword(db: SQLiteDatabase, keywordIdsList: List<Array<Int?>>, top: Int): List<EmojiWord> {
        // 直接查出全部表情，再对其做关键字过滤，以避免模糊查询存在性能问题
        val params = object : SQLiteQueryParams<KeywordEmoji>() {
            init {
                this.table = "meta_emoji"
                this.columns = arrayOf(
                    "id_", "value_", "weight_user_ as weight_", "keyword_ids_list_"
                )
                this.where = "enabled_ = 1"
                this.orderBy = "weight_ desc, id_ asc"

                this.reader = Function { row ->
                    val keywords = row.getString("keyword_ids_list_")
                    val emoji = createEmojiWord(row)

                    if (!CharUtils.isBlank(keywords)) KeywordEmoji(emoji, keywords!!) else null
                }
            }
        }
        val emojiWordList = querySQLite(db, params)

        val keywordList = keywordIdsList.map { ids -> CharUtils.join(",", ids.toList()) }
        return emojiWordList
            .filter { emoji ->
                keywordList.any { keyword -> emoji.matched(keyword) }
            }
            .take(top)
            .map { it.emoji }
    }

    /**
     * 更新表情的使用信息
     *
     * @param reverse
     *         是否反向更新，即，减掉对表情的使用权重
     */
    @JvmStatic
    fun saveUsedEmojis(db: SQLiteDatabase, emojiIds: Collection<Int?>, reverse: Boolean) {
        val argsList = statsWeightArgsList(emojiIds)

        if (!reverse) {
            execSQLite(
                db, "update meta_emoji " +
                    " set weight_user_ = weight_user_ + ? " +
                    " where id_ = ?", argsList
            )
        } else {
            execSQLite(
                db, "update meta_emoji " +
                    " set weight_user_ = max(weight_user_ - ?, 0) " +
                    " where id_ = ?", argsList
            )
        }
    }

    /** 启用所有系统支持的可显示的表情 */
    @JvmStatic
    fun enableAllPrintableEmojis(db: SQLiteDatabase) {
        val enabledIds = ArrayList<String>()
        val disabledIds = ArrayList<String>()

        val params = object : SQLiteQueryParams<Void>() {
            init {
                this.table = "meta_emoji"
                this.columns = arrayOf("id_", "value_", "enabled_")

                this.voidReader = Consumer { row ->
                    val id = row.getString("id_")
                    val value = row.getString("value_")
                    val enabled = row.getInt("enabled_") > 0

                    if (CharUtils.isPrintable(value!!)) {
                        if (!enabled) {
                            enabledIds.add(id!!)
                        }
                    } else if (enabled) {
                        disabledIds.add(id!!)
                    }
                }
            }
        }
        querySQLite(db, params)

        val idsArray = arrayOf(disabledIds, enabledIds)
        for (i in idsArray.indices) {
            val ids = idsArray[i]
            if (ids.isEmpty()) {
                continue
            }

            execSQLite(db, "update meta_emoji set enabled_ = $i " +
                " where id_ in (" + ids.joinToString(", ") + ")")
        }
    }

    /** 获取以指定字符开头的拉丁文，并按使用权重降序排序返回 */
    @JvmStatic
    fun getLatinsByStarts(db: SQLiteDatabase, text: String, top: Int): List<String> {
        val params = object : SQLiteQueryParams<String>() {
            init {
                this.table = "meta_latin"
                this.columns = arrayOf("value_")
                // like 为大小写不敏感的匹配，glob 为大小写敏感匹配
                // https://www.sqlitetutorial.net/sqlite-glob/
                this.where = "weight_user_ > 0 and value_ glob ?"
                this.params = arrayOf(text + "*")
                this.orderBy = "weight_user_ desc, id_ asc"
                this.limit = "$top"

                this.reader = Function { row -> row.getString("value_") }
            }
        }
        return querySQLite(db, params).filterNotNull()
    }

    /**
     * 更新拉丁文的使用信息
     *
     * @param reverse
     *         是否反向更新，即，减掉对拉丁文的使用权重
     */
    @JvmStatic
    fun saveUsedLatins(db: SQLiteDatabase, latins: Collection<String>, reverse: Boolean) {
        val argsList = statsWeightArgsList(latins)

        if (!reverse) {
            val params = object : SQLiteRawUpsertParams() {
                init {
                    // Note: 确保更新和新增的参数位置相同
                    this.updateClause = "update meta_latin set weight_user_ = weight_user_ + ? where value_ = ?"
                    this.insertClause = "insert into meta_latin(weight_user_, value_) values(?, ?)"

                    this.updateParamsList = argsList
                    this.insertParamsList = argsList
                }
            }
            upsertSQLite(db, params)
        } else {
            execSQLite(
                db, "update meta_latin " +
                    " set weight_user_ = max(weight_user_ - ?, 0) " +
                    " where value_ = ?", argsList
            )
        }

        if (reverse) {
            // 清理无用数据
            execSQLite(db, "delete from meta_latin where weight_user_ = 0")
        }
    }

    private fun createEmojiWord(row: DBUtils.SQLiteRow): EmojiWord {
        val id = row.getInt("id_")
        val value = row.getString("value_")
        val weight = row.getInt("weight_")

        return EmojiWord.build { b -> b.id(id).value(value).weight(weight) }
    }

    /** 统计字符串列表中的字符串权重，并返回 SQLite 参数列表：<code>[[weight, source], [...], ...]</code> */
    private fun statsWeightArgsList(list: Collection<*>): List<Array<Any?>> {
        val argsMap = HashMap<Any?, Int>(list.size)
        list.forEach { source ->
            argsMap.compute(source) { _, v -> (v ?: 0) + 1 }
        }

        val argsList = ArrayList<Array<Any?>>(argsMap.size)
        argsMap.forEach { source, weight ->
            argsList.add(arrayOf<Any?>(weight, source))
        }

        return argsList
    }

    class KeywordEmoji(val emoji: EmojiWord, private val keywords: String) {

        fun matched(keyword: String): Boolean {
            return this.keywords.contains("[$keyword]")
                || this.keywords.contains(",$keyword]")
                || this.keywords.contains("[$keyword,")
                || this.keywords.contains(",$keyword,")
        }
    }
}