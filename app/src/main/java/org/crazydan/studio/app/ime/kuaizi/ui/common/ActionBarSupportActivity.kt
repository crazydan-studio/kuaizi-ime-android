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
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import org.crazydan.studio.app.ime.kuaizi.R
import org.crazydan.studio.app.ime.kuaizi.common.utils.ViewUtils
import org.crazydan.studio.app.ime.kuaizi.common.widget.Toast

/** Activity 基础类，支持顶部操作栏 */
abstract class ActionBarSupportActivity : AppCompatActivity() {
    private var toolbar: Toolbar? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
    }

    override fun setContentView(layoutResID: Int) {
        super.setContentView(layoutResID)

        if (isActionBarEnabled()) {
            prepareActionBar()
        } else if (supportActionBar != null) {
            supportActionBar!!.hide()
        }
    }

    /** 点击顶部的返回按钮的响应动作 */
    override fun onSupportNavigateUp(): Boolean {
        if (isActionBarEnabled()) {
            onBackPressed()
        }
        return true
    }

    protected fun prepareActionBar() {
        this.toolbar = findViewById(R.id.toolbar)
        setSupportActionBar(this.toolbar)

        supportActionBar!!.setDisplayHomeAsUpEnabled(true)

        // 标题居中控制：设置自定义视图的文本内容，并禁用 toolbar 的默认标题
        supportActionBar!!.setDisplayShowTitleEnabled(false)

        val titleView = this.toolbar!!.findViewById<TextView>(R.id.toolbar_title)
        titleView.text = title
    }

    protected fun getToolbar(): Toolbar? {
        return this.toolbar
    }

    protected open fun isActionBarEnabled(): Boolean {
        return true
    }

    /** 采用 SnackBar 显示提示信息 */
    protected fun toast(msg: String, vararg args: Any?) {
        Toast.with(getToolbar()!!).setHtml(msg, *args).setDuration(Toast.LENGTH_LONG).show()
    }

    /** 采用 [android.widget.Toast] 显示提示信息 */
    protected fun alert(msg: String, vararg args: Any?) {
        android.widget.Toast.makeText(
            applicationContext,
            ViewUtils.parseHtml(msg, *args),
            android.widget.Toast.LENGTH_LONG
        ).show()
    }
}
