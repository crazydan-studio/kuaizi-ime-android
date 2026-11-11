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

package org.crazydan.studio.app.ime.kuaizi

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import org.crazydan.studio.app.ime.kuaizi.common.Async
import org.crazydan.studio.app.ime.kuaizi.common.utils.DBUtils.closeSQLite
import org.crazydan.studio.app.ime.kuaizi.common.utils.DBUtils.execSQLite
import org.crazydan.studio.app.ime.kuaizi.common.utils.DBUtils.openSQLite
import org.crazydan.studio.app.ime.kuaizi.common.utils.FileUtils
import org.crazydan.studio.app.ime.kuaizi.common.utils.ResourceUtils
import org.crazydan.studio.app.ime.kuaizi.dict.DictDBType
import org.crazydan.studio.app.ime.kuaizi.dict.PinyinCharsTree
import org.crazydan.studio.app.ime.kuaizi.dict.PinyinDict
import org.crazydan.studio.app.ime.kuaizi.dict.UserInputDataDict
import org.crazydan.studio.app.ime.kuaizi.dict.UserInputFavoriteDict
import org.crazydan.studio.app.ime.kuaizi.dict.db.UserInputDataDBHelper.enableAllPrintableEmojis
import org.crazydan.studio.app.ime.kuaizi.dict.upgrade.From_v0
import org.crazydan.studio.app.ime.kuaizi.dict.upgrade.From_v2_to_v3
import org.crazydan.studio.app.ime.kuaizi.dict.upgrade.From_v3_to_v4
import org.crazydan.studio.app.ime.kuaizi.dict.upgrade.Upgrader
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.HashMap
import java.util.concurrent.CompletableFuture
import java.util.function.Supplier

/**
 * [IMEditor] 的字典
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-07-24
 */
class IMEditorDict private constructor() {
    /** 字典 [open] 的引用计数 */
    private var openedRefs: Int = 0
    private var opened: Boolean = false
    /** 异步 */
    private var async: Async? = null

    private var version: String? = null
    private var db: SQLiteDatabase? = null

    // <<<<<<<<<<<<< 缓存常量数据
    private var pinyinCharsTree: PinyinCharsTree? = null
    private var deriveDicts: MutableMap<Class<*>, Any>? = null
    // >>>>>>>>>>>>>

    fun isOpened(): Boolean {
        return this.opened
    }

    // =================== Start: 生命周期 ==================

    /**
     * 在使用前开启字典：由开启方负责[关闭][close]
     * <p/>
     * 开启为异步操作，需通过 [CompletableFuture.thenRun] 确定真实的开启完毕时机
     */
    @Synchronized
    fun open(context: Context): CompletableFuture<Void> {
        this.openedRefs += 1
        if (isOpened()) {
            return CompletableFuture.completedFuture(null)
        }

        this.async = Async(1, 4)

        return this.async!!.future {
            doUpgrade(context)
            doOpen(context)

            this.opened = true
        }
    }

    /** 在资源回收前关闭字典：由[开启][open]方负责关闭 */
    @Synchronized
    fun close() {
        this.openedRefs -= 1
        if (this.openedRefs > 0) {
            return
        }

        if (isOpened()) {
            doClose()
        }
        this.opened = false
    }

    // =================== End: 生命周期 ==================

    // =================== Start: 派生字典 ==================

    fun usePinyinDict(): PinyinDict {
        return deriveDict(PinyinDict::class.java, Supplier {
            PinyinDict(getDB()!!, this.async!!, this.pinyinCharsTree!!)
        })
    }

    fun useUserInputDataDict(): UserInputDataDict {
        return deriveDict(UserInputDataDict::class.java, Supplier {
            UserInputDataDict(getDB()!!, this.async!!)
        })
    }

    fun useUserInputFavoriteDict(): UserInputFavoriteDict {
        return deriveDict(UserInputFavoriteDict::class.java, Supplier {
            UserInputFavoriteDict(getDB()!!, this.async!!)
        })
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T> deriveDict(cls: Class<T>, supplier: Supplier<T>): T {
        return this.deriveDicts!!.computeIfAbsent(cls) { supplier.get() as Any } as T
    }

    // =================== End: 派生字典 ==================

    // =================== Start: 数据库管理 ==================

    fun getDB(): SQLiteDatabase? {
        return if (isOpened()) this.db else null
    }

    private fun doOpen(context: Context) {
        val userDBFile = getUserDBFile(context)

        this.db = openSQLite(userDBFile, false)
        execSQLite(this.db!!, /*"pragma cache_size = 200;",*/ "pragma temp_store = memory;")

        // 启用系统支持的可显示的表情
        enableAllPrintableEmojis(this.db!!)

        this.deriveDicts = HashMap()
        if (this.pinyinCharsTree == null) {
            this.pinyinCharsTree = PinyinDict.createPinyinCharsTree(this.db!!)
        }
    }

    private fun doClose() {
        this.async!!.shutdown(1500)

        closeSQLite(this.db)

        this.db = null
        this.async = null
        this.pinyinCharsTree = null
        this.deriveDicts = null
    }

    fun getUserDBFile(context: Context): File {
        return getDBFile(context, DictDBType.user)
    }

    fun getDBFile(context: Context, dbType: DictDBType): File {
        return getFile(context, dbType.filename)
    }

    @Throws(IOException::class)
    fun saveUserDB(context: Context, output: OutputStream) {
        val userDBFile = getUserDBFile(context)

        FileUtils.newInput(userDBFile).use { input ->
            ResourceUtils.copy(input, output)
        }
    }

    // =================== End: 数据库管理 ==================

    // =================== Start: 数据版本升级 ==================

    /** 升级数据版本：已成功升级的，将不会重复处理 */
    private fun doUpgrade(context: Context) {
        // <<<<<<<<<< 修改文件名 @v4
        // Note: FileUtils#moveFile 在源文件不存在时，将不会做任何操作
        val oldUserDBFile = getFile(context, "pinyin_user_dict.db")
        FileUtils.moveFile(oldUserDBFile, getUserDBFile(context))

        val oldVersionFile = getFile(context, "pinyin_user_dict.version")
        FileUtils.moveFile(oldVersionFile, getVersionFile(context))
        // >>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>

        val currentVersion = getVersion(context)

        // Note: 字典没有 v1 版本
        if (FIRST_INSTALL_VERSION == currentVersion) {
            From_v0().upgrade(context, this)
        } else {
            var fromVersion: String? = null
            val upgraders = getUpgraders()
            // 按照版本号递进升级
            for (targetVersion in CONTINUOUS_VERSIONS) {
                if (targetVersion == currentVersion) {
                    fromVersion = targetVersion
                    continue
                }

                if (fromVersion != null) {
                    val code = fromVersion + "-" + targetVersion
                    val upgrader = upgraders[code]
                    assert(upgrader != null)
                    upgrader!!.upgrade(context, this)

                    fromVersion = targetVersion
                }
            }
        }

        updateVersionToLatest(context)
    }

    private fun getUpgraders(): Map<String, Upgrader> {
        return HashMap<String, Upgrader>().apply {
            put(VERSION_V2 + "-" + VERSION_V3, From_v2_to_v3())
            put(VERSION_V3 + "-" + VERSION_V4, From_v3_to_v4())
        }
    }

    /** 获取应用本地的用户数据的版本 */
    private fun getVersion(context: Context): String {
        if (this.version == null) {
            val userDBFile = getUserDBFile(context)
            val versionFile = getVersionFile(context)

            if (!versionFile.exists()) {
                if (userDBFile.exists()) { // 应用 HMM 算法之前的版本
                    this.version = VERSION_V2
                } else { // 首次安装
                    this.version = FIRST_INSTALL_VERSION
                }
            } else { // 实际记录的版本号
                this.version = FileUtils.read(versionFile, true)
            }
        }

        return this.version!!
    }

    private fun updateVersionToLatest(context: Context) {
        if (LATEST_VERSION == this.version) {
            return
        }

        val file = getVersionFile(context)
        try {
            FileUtils.write(file, LATEST_VERSION)
            this.version = LATEST_VERSION
        } catch (_: IOException) {
        }
    }

    private fun getVersionFile(context: Context): File {
        return getFile(context, version_filename)
    }

    private fun getFile(context: Context, filename: String): File {
        return File(context.filesDir, filename)
    }

    // =================== End: 数据版本升级 ==================

    companion object {
        const val VERSION_V0 = "v0"
        const val VERSION_V2 = "v2"
        const val VERSION_V3 = "v3"
        const val VERSION_V4 = "v4"

        /** 字典首次安装版本号 */
        const val FIRST_INSTALL_VERSION = VERSION_V0
        /** 连续的字典版本号，用于递进升级 */
        val CONTINUOUS_VERSIONS = arrayOf(VERSION_V2, VERSION_V3, VERSION_V4)
        /** 字典最新版本号 */
        val LATEST_VERSION = CONTINUOUS_VERSIONS[CONTINUOUS_VERSIONS.size - 1]

        /** 字典版本文件名 */
        private const val version_filename = "ime_user_dict.version"

        private val instance = IMEditorDict()

        @JvmStatic
        fun instance(): IMEditorDict {
            return instance
        }
    }
}