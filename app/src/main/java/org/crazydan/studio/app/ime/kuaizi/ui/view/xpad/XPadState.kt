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

package org.crazydan.studio.app.ime.kuaizi.ui.view.xpad

import org.crazydan.studio.app.ime.kuaizi.core.Key

class XPadState(
    @JvmField val type: Type,
    @JvmField val data: Data?,
) {
    constructor(type: Type) : this(type, null)

    enum class Type {
        Init,

        InputChars_Input_Waiting,
        InputChars_Input_Doing,

        Editor_Edit_Doing,
    }

    interface Data

    class KeyData(@JvmField val key: Key) : Data

    class BlockData(private val totalBlocks: Int) : Data {
        private var startBlock: Int = -1
        private var currentBlock: Int = -1
        private var blockDiff: Int = 0

        fun reset() {
            this.startBlock = -1
            this.currentBlock = -1
            this.blockDiff = 0
        }

        fun getBlockDiff(): Int {
            return this.blockDiff
        }

        fun getStartBlock(): Int {
            return this.startBlock
        }

        fun updateCurrentBlock(block: Int) {
            if (this.currentBlock >= 0) {
                var diff = block - this.currentBlock
                // Note：跨起止序号时，差值需取反，且绝对值为 1
                if (Math.abs(diff) == this.totalBlocks - 1) {
                    diff = if (diff > 0) -1 else 1
                }

                this.blockDiff += diff
            } else {
                this.startBlock = block
                this.blockDiff = 0
            }

            // Note：若已环绕一圈，则重置差值
            if (Math.abs(this.blockDiff) == this.totalBlocks + 1) {
                this.blockDiff = if (this.blockDiff > 0) 1 else -1
            }
            this.currentBlock = block
        }
    }
}
