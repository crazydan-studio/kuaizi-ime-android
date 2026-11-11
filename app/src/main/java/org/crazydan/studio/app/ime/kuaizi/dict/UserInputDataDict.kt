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
import org.crazydan.studio.app.ime.kuaizi.common.Async
import org.crazydan.studio.app.ime.kuaizi.core.input.InputWord
import org.crazydan.studio.app.ime.kuaizi.core.input.word.PinyinWord
import org.crazydan.studio.app.ime.kuaizi.dict.db.HmmDBHelper.saveUsedPinyinPhrase
import org.crazydan.studio.app.ime.kuaizi.dict.db.UserInputDataDBHelper.getAllGroupedEmojis
import org.crazydan.studio.app.ime.kuaizi.dict.db.UserInputDataDBHelper.getLatinsByStarts
import org.crazydan.studio.app.ime.kuaizi.dict.db.UserInputDataDBHelper.saveUsedEmojis
import org.crazydan.studio.app.ime.kuaizi.dict.db.UserInputDataDBHelper.saveUsedLatins
import java.util.concurrent.CompletableFuture

/**
 * [用户输入数据][UserInputData]字典
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2025-03-27
 */
class UserInputDataDict(db: SQLiteDatabase, async: Async) : BaseDBDict(db, async) {

    /** 保存使用数据信息，含短语、单字、表情符号等：异步处理 */
    fun save(data: UserInputData): CompletableFuture<Void> {
        return doSaveUserInputData(data, false)
    }

    /** 对 [save] 的撤销处理（异步） */
    fun revokeSave(data: UserInputData): CompletableFuture<Void> {
        return doSaveUserInputData(data, true)
    }

    /**
     * 获取各分组中的所有表情
     *
     * @param groupGeneralCount
     *         [Emojis.GROUP_GENERAL] 分组中的表情数量
     */
    fun getAllEmojis(groupGeneralCount: Int): Emojis {
        return getAllGroupedEmojis(this.db, groupGeneralCount)
    }

    /** 查找以指定参数开头的最靠前的 <code>top</code> 个拉丁文 */
    fun findTopBestMatchedLatins(text: String?, top: Int): List<String> {
        if (text == null || text.length < 2) {
            return emptyList()
        }

        return getLatinsByStarts(this.db, text, top)
    }

    /** 保存使用数据信息，含短语、单字、表情符号等：异步处理 */
    private fun doSaveUserInputData(data: UserInputData, reverse: Boolean): CompletableFuture<Void> {
        if (data.isEmpty()) {
            return CompletableFuture.completedFuture(null)
        }

        return this.async.future {
            data.phrases.forEach { phrase -> doSaveUsedPhrase(phrase, reverse) }

            doSaveUsedEmojis(data.emojis, reverse)
            doSaveUsedLatins(data.latins, reverse)
        }
    }

    private fun doSaveUsedPhrase(phrase: List<PinyinWord>, reverse: Boolean) {
        saveUsedPinyinPhrase(this.db, phrase, reverse)
    }

    /** 保存表情的使用频率等信息 */
    private fun doSaveUsedEmojis(emojis: List<InputWord>, reverse: Boolean) {
        saveUsedEmojis(this.db, emojis.map { w -> w.id }, reverse)
    }

    /** 保存拉丁文的使用频率等信息 */
    private fun doSaveUsedLatins(latins: List<String>, reverse: Boolean) {
        // 仅针对长单词
        saveUsedLatins(this.db, latins.filter { latin -> latin.length > 3 }, reverse)
    }
}