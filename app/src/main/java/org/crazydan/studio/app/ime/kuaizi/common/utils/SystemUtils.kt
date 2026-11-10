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

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.view.inputmethod.InputMethodInfo
import android.view.inputmethod.InputMethodManager
import android.view.inputmethod.InputMethodSubtype
import org.crazydan.studio.app.ime.kuaizi.BuildConfig
import org.crazydan.studio.app.ime.kuaizi.IMESubtype
import org.crazydan.studio.app.ime.kuaizi.ui.Preferences

/**
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-08-25
 */
object SystemUtils {

    /** 获取设备支持的 Unicode 版本 */
    @JvmStatic
    fun supportedUnicodeVersion(): String {
        var version = "6.0"

        val sdk = android.os.Build.VERSION.SDK_INT
        // https://developer.android.com/guide/topics/resources/internationalization
        when (sdk) {
            18, 19, 20 -> version = "6.2"
            21, 22 -> version = "6.3"
            23 -> version = "7.0"
            24, 25 -> version = "8.0"
            26, 27 -> version = "9.0"
            28 -> version = "10.0"
            29 -> version = "11.0"
            30, 31 -> version = "13.0"
            else -> {
                if (sdk > 31) {
                    version = "14.0"
                }
            }
        }

        return version
    }

    /** 当前应用是否为 alpha 版本 */
    @JvmStatic
    fun isAlphaVersion(): Boolean {
        return "alpha" == BuildConfig.BUILD_TYPE
    }

    /** 检查输入法是否为系统默认输入法 */
    @JvmStatic
    fun isDefaultIme(context: Context, imeServiceCls: Class<*>): Boolean {
        // Note：当应用的 id 与服务的包名相同时，输入法的 id 将采用简称模式，否则，为全路径模式
        val imeId = String.format("%s/.%s", context.packageName, imeServiceCls.simpleName)
        val imeIdFull = String.format("%s/%s", context.packageName, imeServiceCls.name)

        // https://stackoverflow.com/questions/2744729/how-to-determine-the-current-ime-in-android#answer-4256571
        val defaultImeId = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.DEFAULT_INPUT_METHOD
        )

        return defaultImeId!!.equals(imeId) || defaultImeId.equals(imeIdFull)
    }

    /** 检查输入法是否已启用 */
    @JvmStatic
    fun isEnabledIme(context: Context, imeServiceCls: Class<*>): Boolean {
        val pkgName = context.packageName
        val manager = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager

        for (info: InputMethodInfo in manager.enabledInputMethodList) {
            val serviceName = info.serviceName
            if (info.packageName == pkgName
                && (serviceName == imeServiceCls.simpleName
                    || serviceName == imeServiceCls.name)
            ) {
                return true
            }
        }
        return false
    }

    @JvmStatic
    fun getImeSubtype(context: Context): IMESubtype {
        val manager = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager

        val subtype = manager.currentInputMethodSubtype
        return parseImeSubtype(subtype)
    }

    @JvmStatic
    fun parseImeSubtype(subtype: InputMethodSubtype?): IMESubtype {
        return if (subtype != null
            && ("en_US" == subtype.locale
                || "en_US" == subtype.languageTag)
        ) {
            IMESubtype.latin
        } else {
            IMESubtype.hans
        }
    }

    /** 切换输入法 */
    @JvmStatic
    fun switchIme(context: Context) {
        // https://stackoverflow.com/questions/16684482/android-switch-to-a-different-ime-programmatically#answer-16684491
        val manager = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager?
        manager?.showInputMethodPicker()
    }

    /** 显示输入法的系统配置页面 */
    @JvmStatic
    fun showImeSettings(context: Context) {
        val intent = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK

        context.startActivity(intent)
    }

    /** 显示应用的配置页面 */
    @JvmStatic
    fun showAppPreferences(context: Context) {
        showActivity(context, Preferences::class.java)
    }

    /** 显示指定的 activity */
    @JvmStatic
    fun showActivity(context: Context, activityCls: Class<*>) {
        val intent = Intent(context, activityCls)

        // If set then opens Settings Screen(Activity) as new activity.
        // Otherwise, it will be opened in currently running activity.
        intent.flags = (Intent.FLAG_ACTIVITY_NEW_TASK
            or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
            or Intent.FLAG_ACTIVITY_CLEAR_TOP)

        context.startActivity(intent)
    }

    /** 使用默认浏览器打开指定链接地址 */
    @JvmStatic
    fun openLink(context: Context, url: String) {
        // https://stackoverflow.com/questions/5026349/how-to-open-a-website-when-a-button-is-clicked-in-android-application#answer-16566120
        val intent = Intent()
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
        intent.action = Intent.ACTION_VIEW

        // Note：在有多个浏览器时，该设置会要求选择某个浏览器，而不会使用默认浏览器
        //intent.addCategory(Intent.CATEGORY_BROWSABLE);

        intent.data = Uri.parse(url)

        context.startActivity(intent)
    }

    @JvmStatic
    fun getPackageInfo(context: Context): PackageInfo {
        try {
            return context.packageManager.getPackageInfo(context.packageName, 0)
        } catch (e: PackageManager.NameNotFoundException) {
            throw IllegalStateException(e)
        }
    }

    @JvmStatic
    fun getAppVersion(context: Context): String {
        // https://developer.android.com/studio/publish/versioning
        // https://stackoverflow.com/questions/4616095/how-can-you-get-the-build-version-number-of-your-android-application#answer-6593822
        return getPackageInfo(context).versionName!!
    }

    @JvmStatic
    fun getClipboard(context: Context): ClipboardManager? {
        return context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    }

    @JvmStatic
    fun pasteToClipboard(context: Context, text: String) {
        val clipboard = getClipboard(context)

        val clip = ClipData.newPlainText("", text)
        clipboard!!.setPrimaryClip(clip)
    }
}