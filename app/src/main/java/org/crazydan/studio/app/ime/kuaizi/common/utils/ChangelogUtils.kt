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
import android.text.Html
import android.text.Spanned
import org.crazydan.studio.app.ime.kuaizi.R
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/**
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2025-03-08
 */
object ChangelogUtils {

    @JvmStatic
    fun forHtml(context: Context): Spanned {
        val appVersion = cleanVersion(SystemUtils.getAppVersion(context))

        return doParseHtml(context) { changelogs -> toHtml(changelogs, appVersion).toString() }
    }

    @JvmStatic
    fun forHtml(context: Context, version: String): Spanned {
        val cleanedVersion = cleanVersion(version)

        return doParseHtml(context) { changelogs ->
            val changelog = changelogs.getJSONObject(cleanedVersion)

            val sb = StringBuilder()
            toHtml(sb, version, changelog, false)

            sb.toString()
        }
    }

    private fun cleanVersion(version: String): String {
        return version.replace("-.*$".toRegex(), "")
    }

    private fun doParseHtml(context: Context, parser: HtmlParser): Spanned {
        val appChangelog = ResourceUtils.readString(context, R.raw.text_about_changelog)

        try {
            val changelogs = JSONObject(appChangelog)
            val html = parser.parse(changelogs)

            return Html.fromHtml(html, Html.FROM_HTML_MODE_COMPACT)
        } catch (e: Exception) {
            throw IllegalStateException(e)
        }
    }

    @Throws(JSONException::class)
    private fun toHtml(changelogs: JSONObject, latestVersion: String): StringBuilder {
        val sb = StringBuilder()

        val it = changelogs.keys()
        while (it.hasNext()) {
            val version = it.next()
            val latest = version == latestVersion
            val changelog = changelogs.getJSONObject(version)

            if (sb.isNotEmpty()) {
                sb.append("<br/>")
            }
            toHtml(sb, version, changelog, latest)
        }

        return sb
    }

    @Throws(JSONException::class)
    private fun toHtml(sb: StringBuilder, version: String, changelog: JSONObject, latest: Boolean) {
        val date = changelog.getString("date")
        sb.append("<p><b><big>v")
            .append(version)
            .append(" (")
            .append(date)
            .append(")")
            .append(if (latest) " &lt;- 当前版本" else "")
            .append("</big></b></p><br /><ul>")

        val logs: JSONArray = changelog.getJSONArray("logs")
        for (i in 0 until logs.length()) {
            val log = logs.getJSONObject(i)

            val text = log.getString("t")
            val details = log.optJSONArray("d")

            sb.append(if (i > 0) "<br/>" else "").append("<li>&nbsp;").append(text)

            if (details == null || details.length() == 0) {
                sb.append("；")
            } else {
                sb.append("：<ul>")

                for (j in 0 until details.length()) {
                    val detail = details.getString(j)
                    sb.append("<li>&nbsp;&nbsp;&nbsp;&nbsp;").append(detail).append("；</li>")
                }

                sb.append("</ul>")
            }

            sb.append("</li>")
        }

        sb.append("</ul>")
    }

    private fun interface HtmlParser {
        @Throws(JSONException::class)
        fun parse(changelogs: JSONObject): String
    }
}