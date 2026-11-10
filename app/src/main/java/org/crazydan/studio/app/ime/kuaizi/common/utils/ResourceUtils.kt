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
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

/**
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-08-28
 */
object ResourceUtils {

    @JvmStatic
    fun readString(context: Context, rawResId: Int, vararg args: Any?): String {
        try {
            context.resources.openRawResource(rawResId).use { input ->
                ByteArrayOutputStream().use { output ->
                    var length: Int
                    val buffer = ByteArray(1024)
                    while (input.read(buffer).also { length = it } > 0) {
                        output.write(buffer, 0, length)
                    }

                    return String.format(output.toString(), *args)
                }
            }
        } catch (e: IOException) {
            throw IllegalStateException(e)
        }
    }

    @JvmStatic
    @Throws(IOException::class)
    fun copy(context: Context, rawResId: Int, output: OutputStream) {
        context.resources.openRawResource(rawResId).use { input ->
            copy(input, output)
        }
    }

    @JvmStatic
    @Throws(IOException::class)
    fun copy(input: InputStream, output: OutputStream) {
        var length: Int
        val buffer = ByteArray(1024)
        while (input.read(buffer).also { length = it } > 0) {
            output.write(buffer, 0, length)
        }

        output.flush()
    }
}