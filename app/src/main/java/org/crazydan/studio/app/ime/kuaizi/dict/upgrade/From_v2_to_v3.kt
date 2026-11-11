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

package org.crazydan.studio.app.ime.kuaizi.dict.upgrade

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import org.crazydan.studio.app.ime.kuaizi.IMEditorDict
import org.crazydan.studio.app.ime.kuaizi.common.utils.DBUtils.SQLiteRawQueryParams
import org.crazydan.studio.app.ime.kuaizi.common.utils.DBUtils.execSQLite
import org.crazydan.studio.app.ime.kuaizi.common.utils.DBUtils.openSQLite
import org.crazydan.studio.app.ime.kuaizi.common.utils.DBUtils.rawQuerySQLite
import org.crazydan.studio.app.ime.kuaizi.common.utils.DBUtils.vacuumSQLite
import org.crazydan.studio.app.ime.kuaizi.common.utils.FileUtils
import org.crazydan.studio.app.ime.kuaizi.dict.hmm.Hmm
import java.util.function.Consumer
import org.crazydan.studio.app.ime.kuaizi.dict.db.HmmDBHelper.saveHmm
import java.io.File
import java.util.HashMap

/**
 * 从 v2 版本升级到 v3 版本
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2024-10-27
 */
class From_v2_to_v3 : Upgrader() {

    override fun upgrade(context: Context, dict: IMEditorDict) {
        Upgrader.doWithTransferDB(context, dict) { dbFiles ->
            openSQLite(dbFiles.dataTransfer!!, false).use { targetDB ->
                // 初始化 v0 版本
                From_v0.doUpgrade(targetDB, dbFiles.appPhrase!!)

                doUpgrade(targetDB, dbFiles.user!!)

                vacuumSQLite(targetDB)

                // 清理无用文件
                for (name in arrayOf("pinyin_app_dict.db", "pinyin_app_dict.db.hash")) {
                    val file = File(dbFiles.user!!.parentFile, name)
                    FileUtils.deleteFile(file)
                }
            }
        }
    }

    companion object {
        /**
         * 将 v2 版本的用户库数据合并到目标库中
         * <p/>
         * 涉及根据 v2 的用户数据生成 HMM 数据等操作
         */
        @JvmStatic
        fun doUpgrade(targetDB: SQLiteDatabase, v2UserDBFile: File) {
            // v2 版本内建表结构
            /*
            CREATE TABLE
                IF NOT EXISTS used_pinyin_word (
                    -- id_, target_chars_id_ 与内置字典中的 pinyin_word 表的 id_ 一致
                    id_ INTEGER NOT NULL PRIMARY KEY,
                    target_chars_id_ INTEGER NOT NUll,
                    weight_ INTEGER DEFAULT 0
                );
            ...
            */

            // <<<<<<<<<<<<<<<<<<< 迁移现有的用户数据
            val v2AppDBFile = File(v2UserDBFile.parentFile, "pinyin_app_dict.db")
            val clauses = arrayOf(
                "attach database '" + v2AppDBFile.absolutePath + "' as v2_app",
                "attach database '" + v2UserDBFile.absolutePath + "' as v2_user",
                // <<<<<<<<<<<<<<< 迁移现有数据
                // Note: SQLite 3.33.0 版本才支持 update-from
                // https://www.sqlite.org/lang_update.html#upfrom
//                "update meta_emoji as emoji_"
//                + "   set weight_user_ = user_.weight_"
//                + " from v2_user.used_emoji user_"
//                + " where user_.id_ = emoji_.id_",
                "update meta_emoji" +
                    " set weight_user_ = ifnull((" +
                    "   select weight_" +
                    "   from v2_user.used_emoji user_" +
                    "   where user_.id_ = meta_emoji.id_" +
                    " ), weight_user_)",
                //
                "insert into meta_latin" +
                    "   (id_, value_, weight_user_)" +
                    " select" +
                    "   user_.id_, user_.value_, user_.weight_" +
                    " from v2_user.used_latin user_",
                // >>>>>>>>>>>>>>>
            )
            execSQLite(targetDB, *clauses)
            // >>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>

            // <<<<<<<<<<<<< 获取用户输入短语出现次数
            // 新旧字典可能存在拼音、拼音字母组合、字的 id 不一致的问题，故而，需以 字+拼音 做关联查询
            // {'<字 id>:<字读音字母组合 id>,...': 10, ...}
            val usedPhraseCountMap = HashMap<String, Int>()
            // Note：视图 used_pinyin_phrase 已默认按 target_index_ 升序排序，
            // 组合后的 target_id_ 与短语字的顺序是一致的
            val params = object : SQLiteRawQueryParams<Void>() {
                init {
                    // Note: SQLite 3.44.0 版本才支持 concat 函数，低版本需采用 || 替代
                    // https://sqlite.org/releaselog/3_44_0.html
                    this.clause = "select distinct" +
                        "   group_concat(" +
                        "     pw_.id_ || ':' || pw_.spell_chars_id_, ','" +
                        "   ) as target_ids_," +
                        "   ph2_.weight_" +
                        " from" +
                        "   v2_user.used_pinyin_phrase as ph2_" +
                        "   inner join v2_app.pinyin_word as pw2_" +
                        "     on pw2_.id_ = ph2_.target_id_" +
                        "   inner join pinyin_word pw_" +
                        "     on pw_.word_ = pw2_.word_ and pw_.spell_ = pw2_.spell_" +
                        " group by ph2_.source_id_" +
                        "   having ph2_.weight_ > 0"

                    this.voidReader = Consumer { row ->
                        val phraseWords = row.getString("target_ids_")
                        val phraseCount = row.getInt("weight_")

                        usedPhraseCountMap[phraseWords!!] = phraseCount
                    }
                }
            }
            rawQuerySQLite(targetDB, params)
            // >>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>

            // <<<<<<<<<<<<<<<<<<<<<<<<< 更新用户输入短语权重
            val hmm = Hmm.calcTransProb(usedPhraseCountMap)
            saveHmm(targetDB, hmm, false)
            // >>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>
        }
    }
}