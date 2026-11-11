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

package org.crazydan.studio.app.ime.kuaizi.ui.view.key

import android.view.View
import androidx.annotation.NonNull
import org.crazydan.studio.app.ime.kuaizi.core.key.XPadKey
import org.crazydan.studio.app.ime.kuaizi.ui.view.xpad.XPadView

class XPadKeyViewHolder(@NonNull itemView: View) : KeyViewHolder<XPadView>(itemView) {

    fun bind(key: XPadKey) {
        super.bind(key, null)

        getXPad().updateZoneKeys(key.zone_0_key, key.zone_1_keys, key.zone_2_keys)
    }

    fun getXPad(): XPadView {
        return this.fgView
    }

    override fun disable() {
    }

    override fun enable() {
    }

    override fun touchDown() {
    }

    override fun touchUp() {
    }
}
