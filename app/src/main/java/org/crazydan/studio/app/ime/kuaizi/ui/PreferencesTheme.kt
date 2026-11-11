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

import android.os.Bundle
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.SwitchPreferenceCompat
import org.crazydan.studio.app.ime.kuaizi.R
import org.crazydan.studio.app.ime.kuaizi.conf.ConfigKey
import org.crazydan.studio.app.ime.kuaizi.core.Keyboard
import org.crazydan.studio.app.ime.kuaizi.ui.common.ImeIntegratedActivity
import java.util.function.Consumer

class PreferencesTheme : ImeIntegratedActivity(R.layout.app_preferences_theme_activity) {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (savedInstanceState == null) {
            val settings = SettingsFragment { startKeyboard(it) }
            supportFragmentManager.beginTransaction().replace(R.id.btn_open_settings, settings).commit()
        }

        // Note: 在 SettingsFragment 中将自动触发键盘类型切换，故而，无需提前切换键盘
        prepareInputs(
            arrayOf("kuai", "筷", "kuài"),
            arrayOf("zi", "字", "zì"),
            arrayOf("shu", "输", "shū"),
            arrayOf("ru", "入", "rù"),
            arrayOf("fa", "法", "fǎ"),
        )
    }

    /** Note: Fragment 必须为 public 的静态类 */
    class SettingsFragment(
        private val keyboard: Consumer<Keyboard.Type>,
    ) : PreferenceFragmentCompat() {

        override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
            setPreferencesFromResource(R.xml.app_preferences_theme, rootKey)

            val xPad = findPreference<SwitchPreferenceCompat>(ConfigKey.enable_x_input_pad.name)
            val adaptGesture = findPreference<SwitchPreferenceCompat>(ConfigKey.adapt_desktop_swipe_up_gesture.name)

            val latinUsePinyinKeys =
                findPreference<SwitchPreferenceCompat>(ConfigKey.enable_latin_use_pinyin_keys_in_x_input_pad.name)

            assert(xPad != null)
            assert(adaptGesture != null)
            assert(latinUsePinyinKeys != null)

            // 触发第一次视图更新
            updateKeyboardAndState(xPad!!, adaptGesture!!, latinUsePinyinKeys!!)

            xPad!!.setOnPreferenceClickListener {
                updateKeyboardAndState(xPad!!, adaptGesture!!, latinUsePinyinKeys!!)
                true
            }
            // 点击后，显示应用配置后的拉丁文键盘布局
            latinUsePinyinKeys!!.setOnPreferenceClickListener {
                this.keyboard.accept(Keyboard.Type.Latin)
                true
            }
        }

        private fun updateKeyboardAndState(
            xPad: SwitchPreferenceCompat,
            adaptGesture: SwitchPreferenceCompat,
            latinUsePinyinKeys: SwitchPreferenceCompat,
        ) {
            adaptGesture.isEnabled = !xPad.isChecked
            latinUsePinyinKeys.isEnabled = xPad.isChecked

            if (latinUsePinyinKeys.isEnabled && latinUsePinyinKeys.isChecked) {
                this.keyboard.accept(Keyboard.Type.Latin)
            } else {
                this.keyboard.accept(Keyboard.Type.Pinyin)
            }
        }
    }
}
