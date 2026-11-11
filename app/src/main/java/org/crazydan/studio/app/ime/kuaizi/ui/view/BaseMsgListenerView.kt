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

package org.crazydan.studio.app.ime.kuaizi.ui.view

import android.content.Context
import android.util.AttributeSet
import android.widget.FrameLayout
import androidx.annotation.NonNull
import androidx.annotation.Nullable
import org.crazydan.studio.app.ime.kuaizi.common.log.Logger
import org.crazydan.studio.app.ime.kuaizi.conf.Config
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsg
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgListener
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserInputMsg
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserKeyMsg
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserMsgListener

abstract class BaseMsgListenerView(
    @NonNull context: Context,
    @Nullable attrs: AttributeSet?,
) : FrameLayout(context, attrs), UserMsgListener, InputMsgListener {

    @JvmField
    protected val log: Logger = Logger.getLogger(javaClass)

    @JvmField
    protected var config: Config? = null

    @JvmField
    protected var listener: UserMsgListener? = null

    open fun setConfig(config: Config) {
        this.config = config
    }

    fun setListener(listener: UserMsgListener) {
        this.listener = listener
    }

    override fun onMsg(msg: UserKeyMsg) {
        this.listener!!.onMsg(msg)
    }

    override fun onMsg(msg: UserInputMsg) {
        this.listener!!.onMsg(msg)
    }
}
