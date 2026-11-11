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

package org.crazydan.studio.app.ime.kuaizi

import android.content.Context
import android.content.SharedPreferences
import android.view.ViewConfiguration
import androidx.preference.PreferenceManager
import org.crazydan.studio.app.ime.kuaizi.conf.Config
import org.crazydan.studio.app.ime.kuaizi.conf.ConfigChangeListener
import org.crazydan.studio.app.ime.kuaizi.conf.ConfigKey

/**
 * IME [配置][Config]
 * <p/>
 * 通过 [set] 直接更新的是运行时配置，其不会覆写系统配置，
 * 但在获取配置项的值时，以运行时的配置结果优先
 * <p/>
 * 若系统配置未被运行时配置覆盖，则可直接获取已更新的系统配置
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2024-12-16
 */
class IMEConfig internal constructor() : Config.Mutable(Config.Mutable()) {
    private var listener: ConfigChangeListener? = null

    private var cleaner: Runnable? = null

    private val prefChangeListener = object : SharedPreferences.OnSharedPreferenceChangeListener {
        /** 同步对系统配置的更新 */
        override fun onSharedPreferenceChanged(preferences: SharedPreferences, keyName: String?) {
            for (key in ConfigKey.entries) {
                if (key.name != keyName) {
                    continue
                }

                // Note：暂时不对赋值为 null 或移除配置项的情况做处理
                val oldValue = this@IMEConfig.source?.get<Any?>(key)
                var newValue = preferences.all[keyName]
                newValue = key.parse<Any?>(newValue)

                if ((this@IMEConfig.source as Config.Mutable).set(key, newValue)) {
                    this@IMEConfig.listener!!.onChanged(key, oldValue, newValue)
                }
                break
            }
        }
    }

    fun destroy() {
        this.cleaner!!.run()

        this.listener = null
        this.cleaner = null
    }

    // ======================= Start: 消息处理 ======================

    fun setListener(listener: ConfigChangeListener?) {
        this.listener = listener
    }

    /** 与 [SharedPreferences] 同步数据，并监听其变更 */
    private fun syncWith(preferences: SharedPreferences) {
        val all = preferences.all

        // 遍历所有枚举项以便于为各项赋默认值
        for (key in ConfigKey.entries) {
            var value = all[key.name]
            value = key.parse<Any?>(value)

            (this.source as Config.Mutable).set(key, value)
        }

        // Note: 监听器不能为 lambda 函数，否则，会造成监听仅对第一次变更有效
        preferences.registerOnSharedPreferenceChangeListener(this.prefChangeListener)
        this.cleaner = Runnable {
            preferences.unregisterOnSharedPreferenceChangeListener(this.prefChangeListener)
        }
    }

    // ======================= End: 消息处理 ======================

    companion object {
        @JvmStatic
        fun create(context: Context): IMEConfig {
            val config = IMEConfig()

            val preferences = PreferenceManager.getDefaultSharedPreferences(context)
            config.syncWith(preferences)

            val viewConfig = ViewConfiguration.get(context)
            config.set(ConfigKey.scaled_touch_slop, viewConfig.scaledTouchSlop)

            return config
        }
    }
}