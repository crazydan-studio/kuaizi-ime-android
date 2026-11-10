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

import android.graphics.Paint
import android.os.Build
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.Objects

/**
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-07-25
 */
object CharUtils {

    @JvmStatic
    fun isBlank(s: String?): Boolean {
        return s == null || s.trim().isEmpty()
    }

    /** 部分中文占用的字节数不同，需要单独处理 */
    @JvmStatic
    fun getChars(s: String): Array<String> {
        val chars = ArrayList<String>()

        // https://stackoverflow.com/questions/26357938/detect-chinese-character-in-java#answer-26358371
        // https://stackoverflow.com/questions/28761385/single-chinese-character-determined-as-length-2-in-java-scala-string#answer-28771484
        var i = 0
        while (i < s.length) {
            val codepoint = s.codePointAt(i)
            val charCount = Character.charCount(codepoint)

            val ch = s.substring(i, i + charCount)
            chars.add(ch)

            i += charCount
        }
        return chars.toTypedArray()
    }

    @JvmStatic
    fun fromUnicode(unicode: String): String {
        val sb = StringBuilder()

        // https://medium.com/swlh/how-to-easily-handle-emoji-unicode-in-java-ff905f264f98
        val codes = unicode.replace("U+", "0x").replace("\\u", "0x").split("\\s+".toRegex())
        for (code in codes) {
            val intCode = Integer.decode(code.trim())
            for (ch in Character.toChars(intCode)) {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    @JvmStatic
    fun isPrintable(s: String): Boolean {
        var hasGlyph = true

        // https://stackoverflow.com/questions/11815458/check-if-custom-font-can-display-character#answer-47711610
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val paint = Paint()
            hasGlyph = paint.hasGlyph(s)
        }
        return hasGlyph
    }

    @JvmStatic
    fun md5(str: String): String {
        // https://mkyong.com/java/java-md5-hashing-example/
        try {
            val md = MessageDigest.getInstance("MD5")
            val bytes = md.digest(str.toByteArray(StandardCharsets.UTF_8))

            val sb = StringBuilder()
            for (b in bytes) {
                sb.append(String.format("%02x", b))
            }
            return sb.toString()
        } catch (e: Exception) {
            throw IllegalStateException(e)
        }
    }

    @JvmStatic
    fun join(separator: String, list: Collection<*>): String {
        return list.joinToString(separator) { Objects.toString(it) }
    }

    @JvmStatic
    fun join(separator: String, vararg array: Any?): String {
        return join(separator, listOf(*array))
    }
}