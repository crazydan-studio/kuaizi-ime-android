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

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.BufferedReader
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.nio.file.Files
import java.util.concurrent.Callable
import java.util.zip.ZipOutputStream

/**
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-08-18
 */
object FileUtils {

    /** 将压缩文件存放到 Download 目录 */
    @JvmStatic
    fun saveZipToDownload(context: Context, filename: String, fileSaver: ZipFileSaver) {
        saveToDownload(context, filename) { output ->
            ZipOutputStream(output).use { zip ->
                fileSaver.saveTo(zip)
            }
        }
    }

    /** 将文件存放到 Download 目录 */
    @JvmStatic
    fun saveToDownload(context: Context, filename: String, fileSaver: FileSaver) {
        // https://stackoverflow.com/questions/59103133/how-to-directly-download-a-file-to-download-directory-on-android-q-android-10#answer-64357198
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val contentValues = ContentValues()
            contentValues.put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
            contentValues.put(MediaStore.MediaColumns.MIME_TYPE, "application/octet-stream")
            contentValues.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)

            val resolver = context.contentResolver
            val uri: Uri? = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)

            try {
                resolver.openOutputStream(uri!!).use { output ->
                    fileSaver.saveTo(output!!)
                }
            } catch (e: Exception) {
                throw IllegalStateException(e)
            }
        } else {
            val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS + "/" + filename)

            try {
                newOutput(dir).use { output ->
                    fileSaver.saveTo(output)
                }
            } catch (e: Exception) {
                throw IllegalStateException(e)
            }
        }
    }

    @JvmStatic
    fun read(file: File, trim: Boolean): String? {
        if (!file.exists()) {
            return null
        }

        return read(Callable { newInput(file) }, trim)
    }

    @JvmStatic
    fun read(context: Context, rawResId: Int, trim: Boolean): String? {
        if (rawResId <= 0) {
            return null
        }

        return read(Callable { context.resources.openRawResource(rawResId) }, trim)
    }

    @JvmStatic
    @Throws(IOException::class)
    fun write(file: File, text: String) {
        newOutput(file).use { output ->
            write(output, text)

            output.flush()
        }
    }

    @JvmStatic
    @Throws(IOException::class)
    fun write(output: OutputStream, text: String) {
        val bytes = text.toByteArray()
        output.write(bytes, 0, bytes.size)
    }

    @JvmStatic
    @Throws(IOException::class)
    fun copy(context: Context, rawResId: Int, target: File) {
        newOutput(target).use { output ->
            ResourceUtils.copy(context, rawResId, output)
        }
    }

    private fun read(inputGetter: Callable<InputStream>, trim: Boolean): String? {
        try {
            inputGetter.call().use { input ->
                val reader = BufferedReader(InputStreamReader(input))

                var line: String?
                val sb = StringBuilder()
                while (reader.readLine().also { line = it } != null) {
                    sb.append(line)
                }

                return if (trim) sb.toString().replace("^\\s+|\\s+$".toRegex(), "") else sb.toString()
            }
        } catch (_: Exception) {
        }
        return null
    }

    @JvmStatic
    @Throws(IOException::class)
    fun newOutput(file: File): OutputStream {
        return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            Files.newOutputStream(file.toPath())
        } else {
            FileOutputStream(file)
        }
    }

    @JvmStatic
    @Throws(IOException::class)
    fun newInput(file: File): InputStream {
        return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            Files.newInputStream(file.toPath())
        } else {
            FileInputStream(file)
        }
    }

    @JvmStatic
    fun deleteFile(file: File) {
        if (file.exists() && file.isFile) {
            file.delete()
        }
    }

    /** 若 <code>source</code> 不存在，则不做任何操作 */
    @JvmStatic
    fun moveFile(source: File, target: File) {
        if (!source.exists()) {
            return
        }

        if (target.exists()) {
            deleteFile(target)
        }
        source.renameTo(target)
    }

    fun interface FileSaver {
        @Throws(Exception::class)
        fun saveTo(output: OutputStream)
    }

    fun interface ZipFileSaver {
        @Throws(Exception::class)
        fun saveTo(output: ZipOutputStream)
    }
}