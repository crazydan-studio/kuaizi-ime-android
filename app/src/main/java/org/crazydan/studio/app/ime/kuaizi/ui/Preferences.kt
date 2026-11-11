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

package org.crazydan.studio.app.ime.kuaizi.ui

import android.app.Activity
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageInfo
import android.content.res.Resources
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.DisplayMetrics
import androidx.preference.Preference
import androidx.preference.PreferenceCategory
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.PreferenceGroup
import androidx.preference.PreferenceManager
import androidx.preference.PreferenceScreen
import org.crazydan.studio.app.ime.kuaizi.BuildConfig
import org.crazydan.studio.app.ime.kuaizi.IMEditorDict
import org.crazydan.studio.app.ime.kuaizi.R
import org.crazydan.studio.app.ime.kuaizi.common.utils.FileUtils
import org.crazydan.studio.app.ime.kuaizi.common.utils.PreferencesUtils
import org.crazydan.studio.app.ime.kuaizi.common.utils.SystemUtils
import org.crazydan.studio.app.ime.kuaizi.common.widget.DialogAlert
import org.crazydan.studio.app.ime.kuaizi.ui.common.FollowSystemThemeActivity
import java.util.Locale

class Preferences : FollowSystemThemeActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.app_preferences_activity)

        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.btn_open_settings, SettingsFragment())
                .commit()
        }
    }

    class SettingsFragment : PreferenceFragmentCompat() {

        override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
            setPreferencesFromResource(R.xml.app_preferences, rootKey)

            val rootPref: PreferenceScreen = getPreferenceManager().preferenceScreen
            updateIntentActionPlaceholderDeeply(rootPref)

            if (!SystemUtils.isAlphaVersion()) {
                // https://stackoverflow.com/questions/2240326/remove-hide-a-preference-from-the-screen#answer-45274037
                val category = findPreference<PreferenceCategory>("preference_about")
                val alpha = findPreference<PreferenceScreen>("about_alpha_user_agreement")

                if (category != null && alpha != null) {
                    category.removePreference(alpha)
                }
            }

            val feedback = findPreference<Preference>("about_user_feedback")
            if (feedback != null) {
                feedback.setOnPreferenceClickListener {
                    openFeedbackUrl(getActivity()!!)
                    true
                }
            }

            val backup = findPreference<Preference>("user_data_backup")
            if (backup != null) {
                backup.setOnPreferenceClickListener {
                    backupUserData(getActivity()!!)
                    true
                }
            }
        }

        /** 更新 Intent action 名字中的占位符 */
        private fun updateIntentActionPlaceholderDeeply(preference: PreferenceGroup) {
            val total = preference.preferenceCount
            for (i in 0 until total) {
                val pref = preference.getPreference(i)
                if (pref !is PreferenceGroup) {
                    continue
                }

                val intent = pref.intent
                if (intent != null && intent.action != null &&
                    intent.action!!.contains("\${applicationId}")
                ) {
                    val action = intent.action!!.replace("\${applicationId}", BuildConfig.APPLICATION_ID)
                    intent.setAction(action)
                }

                updateIntentActionPlaceholderDeeply(pref)
            }
        }
    }

    companion object {

        @JvmStatic
        fun backupUserData(context: Activity) {
            val filename = "Kuaizi_IME_User_Dict.db.bak"

            FileUtils.saveToDownload(context, filename) { output -> IMEditorDict.instance().saveUserDB(context, output) }
        }

        @JvmStatic
        fun openFeedbackUrl(context: Activity) {
            val pref_key = "user_feedback_with_extra_info_enabled"
            val preferences = PreferenceManager.getDefaultSharedPreferences(context)
            PreferencesUtils.update(preferences) { editor -> editor.remove(pref_key) }

            val metrics = Resources.getSystem().displayMetrics
            val pkgInfo = SystemUtils.getPackageInfo(context)
            val clientInfo = String.format(
                Locale.getDefault(),
                "%s %s / Android %s (API %s) / %dx%d (DPI %d)",
                Build.MANUFACTURER,
                Build.MODEL,
                Build.VERSION.RELEASE,
                Build.VERSION.SDK_INT,
                metrics.widthPixels,
                metrics.heightPixels,
                metrics.densityDpi
            )
            val appInfo = pkgInfo.packageName + ":" + pkgInfo.versionName

            DialogAlert.with(context)
                .setView(R.layout.guide_alert_view)
                .setCancelable(true)
                .setTitle(R.string.title_tips)
                .setRawMessage(R.raw.text_about_suggestion, clientInfo, appInfo)
                .setNegativeButton(R.string.btn_feedback_open_link_without_extra_info) { dialog, which ->
                    val feedbackUrl = createFeedbackUrl(null, null)

                    SystemUtils.openLink(context, feedbackUrl)
                }
                .setPositiveButton(R.string.btn_feedback_open_link_with_extra_info) { dialog, which ->
                    val feedbackUrl = createFeedbackUrl(clientInfo, appInfo)

                    SystemUtils.openLink(context, feedbackUrl)
                }
                .show()
        }

        private fun createFeedbackUrl(clientInfo: String?, appInfo: String?): String {
            val title = Uri.encode("[Android] ")
            val body = if (clientInfo != null && appInfo != null)
            //
            Uri.encode(String.format("系统信息：%s\n" + "应用信息：%s\n" + "---\n\n", clientInfo, appInfo))
            else ""

            // Note: 可用的 label 需提前建好
            return "https://github.com/crazydan-studio/kuaizi-ime/issues/new" +
                "?labels=android,feedback&title=" + title + "&body=" + body
        }
    }
}
