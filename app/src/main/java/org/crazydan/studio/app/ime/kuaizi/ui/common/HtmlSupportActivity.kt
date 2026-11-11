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

package org.crazydan.studio.app.ime.kuaizi.ui.common

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.FileProvider
import org.crazydan.studio.app.ime.kuaizi.common.utils.ResourceUtils
import org.crazydan.studio.app.ime.kuaizi.common.utils.ViewUtils
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/** 支持 HTML 内容的 Activity 基础类 */
abstract class HtmlSupportActivity : FollowSystemThemeActivity() {

    protected fun setText(viewResId: Int, textResId: Int, vararg args: Any?) {
        val viewText = resources.getString(textResId, *args)

        val view = findViewById<TextView>(viewResId)
        view.text = viewText
    }

    protected fun setHtmlText(viewResId: Int, htmlRawResId: Int, vararg args: Any?): TextView {
        val text = ResourceUtils.readString(applicationContext, htmlRawResId, *args)
        val view = findViewById<TextView>(viewResId)

        ViewUtils.setHtmlText(view, text)

        return view
    }

    protected fun setIcon(viewResId: Int, iconResId: Int) {
        val view = findViewById<ImageView>(viewResId)
        view.setImageResource(iconResId)
    }

    protected fun setRawImage(viewResId: Int, rawResId: Int): ImageView? {
        try {
            resources.openRawResource(rawResId).use { input ->
                val bitmap = BitmapFactory.decodeStream(input)

                val view = findViewById<ImageView>(viewResId)
                view.setImageBitmap(bitmap)

                return view
            }
        } catch (_: IOException) {
        }
        return null
    }

    protected fun shareRawImage(rawResId: Int, filename: String, titleResId: Int) {
        val file = File(cacheDir, filename)
        file.parentFile!!.mkdirs()

        try {
            FileOutputStream(file).use { fos ->
                ResourceUtils.copy(applicationContext, rawResId, fos)
            }
        } catch (_: IOException) {
        }

        val uri = FileProvider.getUriForFile(applicationContext, packageName + ".provider", file)

        var intent = Intent()
        intent.type = "image/*"
        intent.action = Intent.ACTION_SEND
        intent.putExtra(Intent.EXTRA_STREAM, uri)
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)

        val title = resources.getString(titleResId)
        intent = Intent.createChooser(intent, title)
        startActivity(intent)
    }
}
