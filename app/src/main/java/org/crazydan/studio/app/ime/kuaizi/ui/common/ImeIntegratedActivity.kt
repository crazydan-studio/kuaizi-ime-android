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

import android.os.Bundle
import org.crazydan.studio.app.ime.kuaizi.IMEConfig
import org.crazydan.studio.app.ime.kuaizi.IMEditor
import org.crazydan.studio.app.ime.kuaizi.IMEditorView
import org.crazydan.studio.app.ime.kuaizi.R
import org.crazydan.studio.app.ime.kuaizi.common.log.Logger
import org.crazydan.studio.app.ime.kuaizi.conf.ConfigChangeListener
import org.crazydan.studio.app.ime.kuaizi.conf.ConfigKey
import org.crazydan.studio.app.ime.kuaizi.core.Keyboard
import org.crazydan.studio.app.ime.kuaizi.core.keyboard.KeyTableConfig
import org.crazydan.studio.app.ime.kuaizi.core.keyboard.keytable.PinyinKeyTable
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsg
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgListener
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgType
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserInputMsg
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserKeyMsg
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserMsgListener
import org.crazydan.studio.app.ime.kuaizi.core.msg.input.KeyboardSwitchMsgData
import java.util.function.Function

/** 集成 筷字输入法 的窗口 */
abstract class ImeIntegratedActivity(private val layoutResId: Int) :
    FollowSystemThemeActivity(), UserMsgListener, InputMsgListener, ConfigChangeListener {

    @JvmField protected val log: Logger = Logger.getLogger(javaClass)

    @JvmField protected var imeConfig: IMEConfig? = null
    @JvmField protected var ime: IMEditor? = null
    @JvmField protected var imeView: IMEditorView? = null

    // ===================== Start: 生命周期 ==================

    override fun onCreate(savedInstanceState: Bundle?) {
        val context = applicationContext
        this.imeConfig = IMEConfig.create(context)

        super.onCreate(savedInstanceState)
        setContentView(this.layoutResId)

        this.imeConfig!!.setListener(this)

        this.imeConfig!!.set(ConfigKey.disable_settings_btn, true)
        this.imeConfig!!.set(ConfigKey.disable_switch_ime_btn, true)
        this.imeConfig!!.set(ConfigKey.disable_close_keyboard_btn, true)

        val runtimeConfig = this.imeConfig!!.mutable()

        this.ime = IMEditor.create(runtimeConfig)
        this.imeView = findViewById(R.id.ime_main)

        this.ime!!.setListener(this)
        this.imeView!!.setListener(this)
        this.imeView!!.setConfig(runtimeConfig.immutable())
    }

    override fun onDestroy() {
        this.imeView!!.close()

        this.ime!!.destroy()
        this.imeConfig!!.destroy()

        super.onDestroy()
    }

    // ===================== End: 生命周期 ==================

    // =============================== Start: 消息处理 ===================================

    override fun onChanged(key: ConfigKey, oldValue: Any?, newValue: Any?) {
        this.ime!!.onChanged(key, oldValue, newValue)
    }

    override fun onMsg(msg: UserInputMsg) {
        this.log.beginTreeLog("Dispatch %s to %s") {
            arrayOf<Any?>(msg.javaClass, this.ime!!.javaClass)
        }

        this.ime!!.onMsg(msg)

        this.log.endTreeLog()
    }

    override fun onMsg(msg: UserKeyMsg) {
        this.log.beginTreeLog("Dispatch %s to %s") {
            arrayOf<Any?>(msg.javaClass, this.ime!!.javaClass)
        }

        this.ime!!.onMsg(msg)

        this.log.endTreeLog()
    }

    override fun onMsg(msg: InputMsg) {
        this.log.beginTreeLog("Dispatch %s to %s") {
            arrayOf<Any?>(msg.javaClass, this.imeView!!.javaClass)
        }

        this.imeView!!.onMsg(msg)

        this.log.endTreeLog()
    }

    // =============================== End: 消息处理 ===================================

    protected fun prepareInputs(vararg inputs: Array<String>) {
        this.ime!!.prepareInputs(inputs.toList())
    }

    protected fun getKeyboardType(): Keyboard.Type? {
        return this.ime!!.getKeyboardType()
    }

    protected fun startKeyboard(type: Keyboard.Type) {
        startKeyboard(type, false)
    }

    protected fun startKeyboard(type: Keyboard.Type, resetInputting: Boolean) {
        val context = applicationContext
        this.ime!!.start(context, type, resetInputting)
    }

    /** 通过构造 [Keyboard_Switch_Done][InputMsgType.Keyboard_Switch_Done] 消息以手动切换键盘类型 */
    protected fun switchKeyboard(type: Keyboard.Type) {
        val data = KeyboardSwitchMsgData(null, type)
        this.ime!!.onMsg(InputMsg.build { b -> b.type(InputMsgType.Keyboard_Switch_Doing).data(data) })
    }

    protected fun createKeyTableConfig(): KeyTableConfig {
        return this.ime!!.withKeyboardContext(Function { ctx -> KeyTableConfig(ctx) })
    }

    protected fun createPinyinKeyTable(): PinyinKeyTable {
        return PinyinKeyTable.create(createKeyTableConfig())
    }

    protected fun getKeyboardHandMode(): Keyboard.HandMode? {
        // Note: 左右手模式以 IMEditor 中的设置优先
        if (this.ime != null) {
            return this.ime!!.getConfig().get<Keyboard.HandMode>(ConfigKey.hand_mode)
        }
        return this.imeConfig!!.get<Keyboard.HandMode>(ConfigKey.hand_mode)
    }

    protected fun getKeyboardTheme(): Keyboard.Theme? {
        return this.imeConfig!!.get<Keyboard.Theme>(ConfigKey.theme)
    }
}
