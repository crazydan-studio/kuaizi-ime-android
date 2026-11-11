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
import org.crazydan.studio.app.ime.kuaizi.common.utils.DBUtils.SQLiteQueryParams
import org.crazydan.studio.app.ime.kuaizi.common.utils.DBUtils.createSQLiteArgHolders
import org.crazydan.studio.app.ime.kuaizi.common.utils.DBUtils.execSQLite
import org.crazydan.studio.app.ime.kuaizi.common.utils.DBUtils.querySQLite
import org.crazydan.studio.app.ime.kuaizi.core.input.InputFavorite
import org.crazydan.studio.app.ime.kuaizi.core.input.InputTextType
import java.util.Date
import java.util.function.Function

/**
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2025-03-26
 */
object UserInputFavoriteDBHelper {

    /** 新增 [InputFavorite] */
    @JvmStatic
    fun saveInputFavorite(db: SQLiteDatabase, favorite: InputFavorite): InputFavorite {
        val clause = "insert into meta_favorite (" +
            "   type_, text_, html_, shortcut_, created_at_," +
            "   used_count_, used_at_" +
            " ) values (?, ?, ?, ?, ?, 0, 0)"

        execSQLite(
            db, clause, arrayOf<Any?>(
                favorite.type, favorite.text, favorite.html, favorite.shortcut, favorite.createdAt!!.time
            )
        )

        val result = queryInputFavorites(db, favorite.text)
        return result[0]
    }

    /** 更新 [InputFavorite] 的使用情况 */
    @JvmStatic
    fun updateInputFavoriteUsage(db: SQLiteDatabase, favorite: InputFavorite): InputFavorite {
        val clause = "update meta_favorite set used_count_ = ?, used_at_ = ? where id_ = ?"

        val newFavorite = favorite.copy { b ->
            b.usedCount(favorite.usedCount + 1).usedAt(Date())
        }

        execSQLite(
            db, clause, arrayOf<Any?>(
                newFavorite.usedCount, newFavorite.usedAt!!.time, newFavorite.id
            )
        )

        return newFavorite
    }

    /** 获取全部的 [InputFavorite]，并按创建时间、最近使用、使用次数降序排序 */
    @JvmStatic
    fun getAllInputFavorites(db: SQLiteDatabase): List<InputFavorite> {
        return queryInputFavorites(db, null)
    }

    /** 删除指定的 [InputFavorite] */
    @JvmStatic
    fun removeInputFavorites(db: SQLiteDatabase, ids: List<Int>) {
        val argHolders = createSQLiteArgHolders(ids)
        val clause = "delete from meta_favorite where id_ in ($argHolders)"

        execSQLite(db, clause, ids.map { it as Any? }.toTypedArray())
    }

    /** 清空 [InputFavorite] 数据 */
    @JvmStatic
    fun clearAllInputFavorites(db: SQLiteDatabase) {
        execSQLite(db, "delete from meta_favorite")
    }

    /** 是否存在相同文本的 [InputFavorite] */
    @JvmStatic
    fun existSameTextInputFavorite(db: SQLiteDatabase, text: String): Boolean {
        val result = queryInputFavorites(db, text)

        return result.isNotEmpty()
    }

    private fun queryInputFavorites(db: SQLiteDatabase, text: String?): List<InputFavorite> {
        val params = object : SQLiteQueryParams<InputFavorite>() {
            init {
                this.table = "meta_favorite"
                this.columns = arrayOf("id_", "type_", "text_", "used_count_", "created_at_", "used_at_")

                this.where = if (text != null) "text_ = ?" else null
                this.params = if (text != null) arrayOf(text) else null
                this.orderBy = if (text != null) {
                    null
                } else {
                    "created_at_ desc, used_at_ desc, used_count_ desc"
                }

                this.reader = Function { row -> createInputFavorite(row) }
            }
        }
        return querySQLite(db, params)
    }

    private fun createInputFavorite(row: DBUtils.SQLiteRow): InputFavorite? {
        val id = row.getInt("id_")
        val type = InputTextType.valueByName(row.getString("type_"))
        val text = row.getString("text_")
        val usedCount = row.getInt("used_count_")
        val createdAt = row.getLong("created_at_")
        val usedAt = row.getLong("used_at_")

        return if (type == null) {
            null
        } else {
            InputFavorite.build { b ->
                b.id(id)
                    .type(type)
                    .text(text)
                    .createdAt(Date(createdAt))
                    .usedCount(usedCount.toLong())
                    .usedAt(if (usedAt > 0) Date(usedAt) else null)
            }
        }
    }
}