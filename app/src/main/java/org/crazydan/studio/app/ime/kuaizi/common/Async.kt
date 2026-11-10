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

package org.crazydan.studio.app.ime.kuaizi.common

import java.util.concurrent.CompletableFuture
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.function.Supplier

/**
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-12-09
 */
class Async(corePoolSize: Int, maximumPoolSize: Int) {
    private val executor: ThreadPoolExecutor = ThreadPoolExecutor(
        corePoolSize,
        maximumPoolSize,
        0L,
        TimeUnit.MILLISECONDS,
        LinkedBlockingQueue()
    )

    fun shutdown(ms: Long) {
        try {
            this.executor.awaitTermination(ms, TimeUnit.MILLISECONDS)
        } catch (_: Exception) {
        }

        this.executor.shutdown()
    }

    fun future(runnable: Runnable): CompletableFuture<Void> {
        return CompletableFuture.runAsync(runnable, this.executor)
    }

    fun <T> future(supplier: Supplier<T>): CompletableFuture<T> {
        return CompletableFuture.supplyAsync(supplier, this.executor)
    }
}