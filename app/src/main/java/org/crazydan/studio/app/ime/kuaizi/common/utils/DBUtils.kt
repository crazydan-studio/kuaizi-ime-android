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

package org.crazydan.studio.app.ime.kuaizi.common.utils

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteStatement
import org.crazydan.studio.app.ime.kuaizi.common.log.Logger
import java.io.File
import java.io.IOException
import java.util.Objects
import java.util.function.Consumer
import java.util.function.Function

/**
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2024-10-20
 */
object DBUtils {
    private val log = Logger.getLogger(DBUtils::class.java)

    @JvmStatic
    fun openSQLite(file: File, readonly: Boolean): SQLiteDatabase {
        if (!file.exists() && !readonly) {
            return SQLiteDatabase.openOrCreateDatabase(file, null)
        }

        return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O_MR1) {
            val builder = SQLiteDatabase.OpenParams.Builder()

            if (!readonly) {
                builder.setOpenFlags(SQLiteDatabase.OPEN_READWRITE)
            } else {
                builder.setOpenFlags(SQLiteDatabase.OPEN_READONLY)
            }

            SQLiteDatabase.openDatabase(file, builder.build())
        } else {
            SQLiteDatabase.openDatabase(
                file.path,
                null,
                if (readonly) SQLiteDatabase.OPEN_READONLY else SQLiteDatabase.OPEN_READWRITE
            )
        }
    }

    @JvmStatic
    fun closeSQLite(db: SQLiteDatabase?) {
        db?.close()
    }

    @JvmStatic
    fun copySQLite(context: Context, targetDBFile: File, dbRawResId: Int) {
        try {
            FileUtils.copy(context, dbRawResId, targetDBFile)
        } catch (e: IOException) {
            log.error("Error while calling #copySQLite", e)

            throw RuntimeException(e)
        }
    }

    @JvmStatic
    fun copySQLite(context: Context, targetDBFile: File, dbRawResId: Int, dbHashRawResId: Int) {
        val dbHash = FileUtils.read(context, dbHashRawResId, true)

        val targetDBHashFile = File(targetDBFile.path + ".hash")
        val targetHash = FileUtils.read(targetDBHashFile, true)

        if (dbHash != null && Objects.equals(dbHash, targetHash)) {
            return
        }

        copySQLite(context, targetDBFile, dbRawResId)

        if (dbHash != null) {
            try {
                FileUtils.write(targetDBHashFile, dbHash)
            } catch (_: IOException) {
            }
        }
    }

    /** 回收无用空间 */
    @JvmStatic
    fun vacuumSQLite(db: SQLiteDatabase) {
        execSQLite(db, "vacuum;")
    }

    /** 根据参数创建参数占位符 */
    @JvmStatic
    fun createSQLiteArgHolders(args: Collection<*>): String {
        return args.joinToString(", ") { "?" }
    }

    /** 执行多条无参 SQL */
    @JvmStatic
    fun execSQLite(db: SQLiteDatabase, vararg clauses: String) {
        try {
            for (clause in clauses) {
                db.execSQL(clause)
            }
        } catch (e: RuntimeException) {
            log.error("Error while calling #execSQLite", e)
            throw e
        }
    }

    /**
     * 按参数列表 <code>argsList</code> ，重复执行 <code>clause</code>
     * <p/>
     * 在 <code>clause</code> 中的占位符数量需与列表中的参数数组长度相同
     *
     * @param argsList
     *         参数列表为空时，不执行 <code>clause</code>
     */
    @JvmStatic
    fun execSQLite(db: SQLiteDatabase, clause: String, argsList: Collection<Array<Any?>>) {
        if (CollectionUtils.isEmpty(argsList)) {
            return
        }

        withTransaction(db) {
            try {
                db.compileStatement(clause).use { sm ->
                    for (args in argsList) {
                        bindArgs(sm, args)
                        sm.execute()
                    }
                }
            } catch (e: RuntimeException) {
                log.error("Error while calling #execSQLite", e)
                throw e
            }
        }
    }

    /**
     * 执行 <code>clause</code>
     * <p/>
     * 在 <code>clause</code> 中的占位符数量需与参数 <code>args</code> 的数组长度相同
     *
     * @param args
     *         参数为空时，不执行 <code>clause</code>。可包含 <code>null</code>
     */
    @JvmStatic
    fun execSQLite(db: SQLiteDatabase, clause: String, args: Array<Any?>) {
        if (CollectionUtils.isEmpty(args)) {
            return
        }

        try {
            db.compileStatement(clause).use { sm ->
                bindArgs(sm, args)
                sm.execute()
            }
        } catch (e: RuntimeException) {
            log.error("Error while calling #execSQLite", e)
            throw e
        }
    }

    /**
     * 模拟 [upsert](https://www.sqlite.org/lang_upsert.html) 功能，
     * 即，先尝试执行 update 语句，若无数据更新，则视为新增，改为执行 insert 语句
     */
    @JvmStatic
    fun upsertSQLite(db: SQLiteDatabase, params: SQLiteRawUpsertParams) {
        // Note: SQLite 3.24.0 版本才支持 upsert
        // https://www.sqlite.org/lang_upsert.html#history
        withTransaction(db) {
            try {
                db.compileStatement(params.updateClause).use { update ->
                    db.compileStatement(params.insertClause).use { insert ->
                        // insert 参数与 update 参数的数量需相同
                        for (i in params.insertParamsList.indices) {
                            val updateParams = if (params.updateParamsGetter != null) {
                                params.updateParamsGetter!!.apply(i)
                            } else {
                                params.updateParamsList[i]
                            }

                            bindArgs(update, updateParams)
                            if (update.executeUpdateDelete() > 0) {
                                continue
                            }

                            bindArgs(insert, params.insertParamsList[i])
                            insert.executeInsert()
                        }
                    }
                }
            } catch (e: RuntimeException) {
                log.error("Error while calling #upsertSQLite", e)
                throw e
            }
        }
    }

    @JvmStatic
    fun <T> querySQLite(db: SQLiteDatabase, params: SQLiteQueryParams<T>): List<T> {
        try {
            db.query(
                params.table!!,
                params.columns,
                params.where,
                params.params,
                params.groupBy,
                params.having,
                params.orderBy,
                params.limit
            ).use { cursor ->
                return doQuerySQLite(cursor, params.reader, params.voidReader)
            }
        } catch (e: RuntimeException) {
            log.error("Error while calling #querySQLite", e)
            throw e
        }
    }

    @JvmStatic
    fun <T> rawQuerySQLite(db: SQLiteDatabase, params: SQLiteRawQueryParams<T>): List<T> {
        try {
            db.rawQuery(params.clause!!, params.params).use { cursor ->
                return doQuerySQLite(cursor, params.reader, params.voidReader)
            }
        } catch (e: RuntimeException) {
            log.error("Error while calling #rawQuerySQLite", e)
            throw e
        }
    }

    private fun <T> doQuerySQLite(
        cursor: Cursor, reader: Function<SQLiteRow, T>?, voidReader: Consumer<SQLiteRow>?
    ): List<T> {
        // 通过 voidReader 避免无用的列表空间预设
        val list: MutableList<T>? = if (voidReader != null) null else ArrayList(cursor.count)

        while (cursor.moveToNext()) {
            val row = SQLiteRow(cursor)

            if (voidReader != null) {
                voidReader.accept(row)
            } else {
                val data = reader!!.apply(row)
                if (data != null) {
                    list!!.add(data)
                }
            }
        }
        return list ?: ArrayList()
    }

    private fun withTransaction(db: SQLiteDatabase, call: Runnable) {
        db.beginTransaction()
        try {
            call.run()

            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private fun bindArgs(statement: SQLiteStatement, args: Array<Any?>) {
        for (i in args.indices) {
            val arg = args[i]
            val index = i + 1

            if (arg == null) {
                statement.bindNull(index)
            } else if (arg is ByteArray) {
                statement.bindBlob(index, arg)
            } else {
                statement.bindString(index, arg.toString())
            }
        }
    }

    open class BaseSQLiteQueryParams<T> {
        @JvmField
        var params: Array<String>? = null

        /** 行读取函数：有返回值，且为 null 的值将被忽略 */
        @JvmField
        var reader: Function<SQLiteRow, T>? = null

        /** 行读取函数：无返回值，优先于 [reader] */
        @JvmField
        var voidReader: Consumer<SQLiteRow>? = null
    }

    open class SQLiteQueryParams<T> : BaseSQLiteQueryParams<T>() {
        @JvmField
        var table: String? = null

        @JvmField
        var columns: Array<String>? = null

        /** Note：在有 group by 时，只能通过 having 过滤结果，而不能使用 where */
        @JvmField
        var where: String? = null

        @JvmField
        var groupBy: String? = null

        @JvmField
        var having: String? = null

        @JvmField
        var orderBy: String? = null

        @JvmField
        var limit: String? = null
    }

    open class SQLiteRawQueryParams<T> : BaseSQLiteQueryParams<T>() {
        @JvmField
        var clause: String? = null
    }

    open class SQLiteRawUpsertParams {
        @JvmField
        var updateClause: String? = null

        @JvmField
        var insertClause: String? = null

        @JvmField
        var updateParamsList: List<Array<Any?>> = ArrayList()

        @JvmField
        var insertParamsList: List<Array<Any?>> = ArrayList()

        /** 获取指定序号的更新参数 */
        @JvmField
        var updateParamsGetter: Function<Int, Array<Any?>>? = null
    }

    class SQLiteRow(private val cursor: Cursor) {

        fun getString(columnName: String): String? {
            return get(columnName) { this.cursor.getString(it) }
        }

        fun getInt(columnName: String): Int {
            return get(columnName) { this.cursor.getInt(it) }!!
        }

        fun getLong(columnName: String): Long {
            return get(columnName) { this.cursor.getLong(it) }!!
        }

        private fun <T> get(columnName: String, getter: Function<Int, T>): T {
            val columnIndex = this.cursor.getColumnIndexOrThrow(columnName)

            return getter.apply(columnIndex)
        }
    }
}