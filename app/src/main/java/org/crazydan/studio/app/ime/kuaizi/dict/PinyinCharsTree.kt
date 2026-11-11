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

package org.crazydan.studio.app.ime.kuaizi.dict

import org.crazydan.studio.app.ime.kuaizi.core.input.CharInput
import java.util.LinkedHashMap

/**
 * 拼音字母组合树
 * <p/>
 * 按拼音的字母组合逐层分解，最多只有三层，
 * 即，第一层为声母，第二层为除去声母后的第一个字母，
 * 第三层为除去第一二层之后的部分
 */
class PinyinCharsTree internal constructor(
    /** 当前节点所对应的拼音字母组合的 id，若不是有效拼音，则其值为 null */
    @JvmField val id: Int?,
    /** 当前节点所对应的拼音字母组合中的字母 */
    @JvmField val value: String,
) {
    /** 后继字母及其子树：按字母顺序升序排序 */
    private val children: MutableMap<String, PinyinCharsTree> = LinkedHashMap()

    // <<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<

    /** 获取子树的数量 */
    fun countChild(): Int {
        return this.children.size
    }

    /** 是否有子树 */
    fun hasChild(): Boolean {
        return countChild() != 0
    }

    /** 获取以指定字符开头的子树 */
    fun getChild(start: String?): PinyinCharsTree? {
        return this.children[start]
    }

    /**
     * 获取后继字母组合列表，元素包含当前节点的 [value]
     * <p/>
     * 结果先按字符长度升序排列，再按字符顺序排列
     */
    fun getNextChars(): List<String> {
        return this.children.keys
            .map { ch -> this.value + ch }
            .sortedWith(compareBy<String> { it.length }.thenBy { it })
    }

    /** 获取指定[输入][CharInput]的拼音字母组合的 id */
    fun getCharsId(input: CharInput): Int? {
        val chars = input.getJoinedKeyChars()

        return getCharsId(chars)
    }

    /** 获取指定拼音字母组合的 id */
    fun getCharsId(chars: String?): Int? {
        val segments = splitChars(chars)
        if (segments.isEmpty()) {
            return null
        }

        var child: PinyinCharsTree? = this
        for (segment in segments) {
            if (segment == null || child == null) {
                break
            }
            child = child.getChild(segment)
        }

        return child?.id
    }
    // >>>>>>>>>>>>>>>>>>>>>>>>>>>>>

    // <<<<<<<<<<<<<<<<<<<<<<<<<<<<

    /** 当前节点是否为拼音 */
    fun isPinyin(): Boolean {
        return this.id != null
    }

    /**
     * 获取当前节点的全部拼音字母组合
     * <p/>
     * 组合的首字母为当前节点的 [value]
     */
    fun getAllPinyinChars(): List<String> {
        val list = ArrayList<String>()

        // 添加自身：因返回结果会附加当前节点的字母，故而，这里添加空字符即可
        if (isPinyin()) {
            list.add("")
        }

        this.children.forEach { (_, p) -> list.addAll(p.getAllPinyinChars()) }

        return list.map { ch -> this.value + ch }
    }

    /** 判断指定的[输入][CharInput]是否为拼音字母组合 */
    fun isPinyinCharsInput(input: CharInput): Boolean {
        return getCharsId(input) != null
    }
    // >>>>>>>>>>>>>>>>>>>>>>>>

    private fun add(
        topChar: String, charsSegments: Array<String?>, pinyinCharsAndIdMap: Map<String, Int>
    ) {
        val start = charsSegments[0] ?: return

        val subChar = topChar + start

        val child = this.children.computeIfAbsent(start) {
            PinyinCharsTree(pinyinCharsAndIdMap[subChar], start)
        }
        if (charsSegments.size > 1) {
            child.add(subChar, charsSegments.copyOfRange(1, charsSegments.size), pinyinCharsAndIdMap)
        }
    }

    companion object {
        /** 根据拼音字母组合及其 id 构造 [PinyinCharsTree] */
        @JvmStatic
        fun create(pinyinCharsAndIdMap: Map<String, Int>): PinyinCharsTree {
            val root = PinyinCharsTree(null, "")

            // 必须先按长度升序排序，以确保没有后继字母的拼音最先被加入树结构中
            pinyinCharsAndIdMap.keys
                .sorted()
                .forEach { chars ->
                    // 将拼音拆分为三层，再依次添加到树中
                    val charsSegments = splitChars(chars)

                    root.add(root.value, charsSegments, pinyinCharsAndIdMap)
                }

            return root
        }

        private fun splitChars(chars: String?): Array<String?> {
            if (chars == null || chars.isEmpty()) {
                return arrayOf()
            }

            var nextCharIndex = 1
            if (chars.startsWith("ch") || chars.startsWith("sh") || chars.startsWith("zh")) {
                nextCharIndex = 2
            }

            // 将拼音拆分为三层，再依次添加到树中
            val charsSegments = arrayOfNulls<String>(3)
            charsSegments[0] = chars.substring(0, nextCharIndex)
            charsSegments[1] = if (chars.length > nextCharIndex) {
                chars.substring(nextCharIndex, nextCharIndex + 1)
            } else {
                null
            }
            charsSegments[2] = if (chars.length > nextCharIndex + 1) chars.substring(nextCharIndex + 1) else null

            return charsSegments
        }
    }
}