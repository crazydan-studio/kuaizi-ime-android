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

package org.crazydan.studio.app.ime.kuaizi.core.input.completion

import org.crazydan.studio.app.ime.kuaizi.core.Input
import org.crazydan.studio.app.ime.kuaizi.core.input.CharInput

/**
 * [Input] 的输入补全
 * <p/>
 * 用于自动补全正在输入的英文单词或中文句子等
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2025-01-15
 */
class InputCompletions(
    /** 补全类型 */
    @JvmField val type: Type,
    /**
     * 待应用补全的 [Input] 的范围
     * <p/>
     * 在输入列表中该范围内的输入均会被替换为 [InputCompletion.inputs] 中的输入，
     * 若 [InputCompletion.inputs] 的数量大于该范围内的输入数量，
     * 则多余的按新增挨个插入该范围之后
     * <p/>
     * 应用范围从起点序号开始，到终点序号结束，但不含终点序号
     */
    @JvmField val applyRange: Range,
) {
    /** 可应用的[补全内容][InputCompletion]的列表 */
    @JvmField
    val data: MutableList<InputCompletion> = ArrayList()

    fun add(completion: InputCompletion) {
        this.data.add(completion)
    }

    /** 补全类型 */
    enum class Type {
        /** 拉丁文补全：替换指定范围内拉丁文输入的[全部输入字符][CharInput.getKeys] */
        Latin,
        /** 短语补全：替换或补充指定范围内的短语输入的[输入字][CharInput.getWord] */
        Phrase_Word,
        ;
    }

    /** 补全的应用范围 */
    class Range(
        @JvmField val start: Int,
        @JvmField val end: Int,
    )

    companion object {
        @JvmStatic
        fun create(type: Type, rangeStart: Int, rangeEnd: Int): InputCompletions {
            return InputCompletions(type, Range(rangeStart, rangeEnd))
        }
    }
}