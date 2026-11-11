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
import org.crazydan.studio.app.ime.kuaizi.core.input.InputFavorite
import org.crazydan.studio.app.ime.kuaizi.dict.db.UserInputFavoriteDBHelper.clearAllInputFavorites
import org.crazydan.studio.app.ime.kuaizi.dict.db.UserInputFavoriteDBHelper.existSameTextInputFavorite
import org.crazydan.studio.app.ime.kuaizi.dict.db.UserInputFavoriteDBHelper.getAllInputFavorites
import org.crazydan.studio.app.ime.kuaizi.dict.db.UserInputFavoriteDBHelper.removeInputFavorites
import org.crazydan.studio.app.ime.kuaizi.dict.db.UserInputFavoriteDBHelper.saveInputFavorite
import org.crazydan.studio.app.ime.kuaizi.dict.db.UserInputFavoriteDBHelper.updateInputFavoriteUsage
import java.util.concurrent.CompletableFuture

/**
 * [用户收藏][InputFavorite]字典
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2025-03-26
 */
class UserInputFavoriteDict(db: SQLiteDatabase, async: Async) : BaseDBDict(db, async) {

    /** 新增 [InputFavorite] */
    fun save(favorite: InputFavorite): CompletableFuture<InputFavorite> {
        return this.async.future<InputFavorite> { saveInputFavorite(this.db, favorite) }
    }

    /** 更新 [InputFavorite] 的使用情况 */
    fun updateUsage(favorite: InputFavorite): CompletableFuture<InputFavorite> {
        return this.async.future<InputFavorite> { updateInputFavoriteUsage(this.db, favorite) }
    }

    fun getAll(): CompletableFuture<List<InputFavorite>> {
        return this.async.future<List<InputFavorite>> { getAllInputFavorites(this.db) }
    }

    fun remove(ids: List<Int>): CompletableFuture<Void> {
        return this.async.future { removeInputFavorites(this.db, ids) }
    }

    fun clearAll(): CompletableFuture<Void> {
        return this.async.future { clearAllInputFavorites(this.db) }
    }

    /** 是否存在相同文本的 [InputFavorite] */
    fun exist(text: String): CompletableFuture<Boolean> {
        return this.async.future<Boolean> { existSameTextInputFavorite(this.db, text) }
    }
}