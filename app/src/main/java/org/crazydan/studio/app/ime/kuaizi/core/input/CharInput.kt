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

package org.crazydan.studio.app.ime.kuaizi.core.input

import org.crazydan.studio.app.ime.kuaizi.core.Input
import org.crazydan.studio.app.ime.kuaizi.core.Key
import org.crazydan.studio.app.ime.kuaizi.core.input.word.EmojiWord
import org.crazydan.studio.app.ime.kuaizi.core.input.word.PinyinWord
import org.crazydan.studio.app.ime.kuaizi.core.key.CharKey
import org.crazydan.studio.app.ime.kuaizi.core.key.CtrlKey
import org.crazydan.studio.app.ime.kuaizi.core.key.InputWordKey
import org.crazydan.studio.app.ime.kuaizi.core.key.MathOpKey
import org.crazydan.studio.app.ime.kuaizi.core.key.SymbolKey
import java.util.Collections
import java.util.Objects
import java.util.function.Predicate

/**
 * 字符[输入][Input]
 * <p/>
 * 记录任意可见输入字符
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-07-06
 */
class CharInput : Input() {
    private var keys: MutableList<Key> = ArrayList()

    private var pair: CharInput? = null
    private var word: ConfirmableWord = ConfirmableWord(null)

    // ======================= Start: 输入按键相关处理 ======================

    override fun isEmpty(): Boolean {
        return this.keys.isEmpty()
    }

    override fun copy(): Input {
        val copied = CharInput()

        copied.setWord(getWord())
        if (isWordConfirmed()) {
            copied.confirmWord()
        }

        copied.replaceAllKeys(this.keys)

        return copied
    }

    /** 获取输入按键列表（只读） */
    fun getKeys(): List<Key> {
        return Collections.unmodifiableList(this.keys)
    }

    /** 获取按键数量 */
    fun countKeys(): Int {
        return this.keys.size
    }

    /** 获取第一个按键 */
    fun getFirstKey(): Key? {
        return if (this.keys.isEmpty()) null else this.keys[0]
    }

    /** 获取最后一个按键 */
    fun getLastKey(): Key? {
        return if (this.keys.isEmpty()) null else this.keys[this.keys.size - 1]
    }

    /** 是否包含指定条件的按键 */
    fun hasAnyKey(filter: Predicate<Key>): Boolean {
        for (k in this.keys) {
            if (filter.test(k)) {
                return true
            }
        }
        return false
    }

    /** 是否所有的按键均满足指定的条件 */
    fun hasAllKeys(filter: Predicate<Key>): Boolean {
        for (key in this.keys) {
            if (!filter.test(key)) {
                return false
            }
        }
        return !isEmpty()
    }

    /** 追加输入按键 */
    fun appendKey(key: Key) {
        this.keys.add(key)
    }

    /** 丢弃最后一个按键 */
    fun dropLastKey() {
        if (this.keys.isNotEmpty()) {
            this.keys.removeAt(this.keys.size - 1)
        }
    }

    /** 丢弃所有按键 */
    fun dropAllKeys() {
        this.keys.clear()
    }

    /** 替换所有按键为指定按键 */
    protected fun replaceAllKeys(keys: List<Key>) {
        this.keys = ArrayList(keys)
    }

    /**
     * 替换指定[按键级别][CharKey.Level]之后的按键
     * <p/>
     * 先删除指定级别之后的按键，再追加新按键
     */
    fun replaceKeysAfterLevel(level: CharKey.Level, newKey: Key) {
        var removing = false

        val it = this.keys.iterator()
        while (it.hasNext()) {
            val oldKey = it.next()

            if (removing) {
                it.remove()
            }
            // 移除指定级别之后的按键：连续移除匹配之后的按键
            else {
                removing = oldKey is CharKey && level == (oldKey as CharKey).level
            }
        }

        // 追加按键
        this.keys.add(newKey)
    }

    /**
     * 替换 指定按键的 最后一次的 添加位置为新的按键
     * <p/>
     * [Key] 的实例是只读的，因此，相同的按键会被复用
     */
    fun replaceLatestKey(oldKey: Key?, newKey: Key) {
        if (oldKey == null) {
            return
        }

        val oldKeyIndex = this.keys.lastIndexOf(oldKey)
        if (oldKeyIndex >= 0) {
            this.keys[oldKeyIndex] = newKey
        }
    }

    /**
     * 替换最后一个按键
     * <p/>
     * 若其按键列表为空，则追加新按键
     */
    fun replaceLastKey(newKey: Key) {
        dropLastKey()
        appendKey(newKey)
    }

    /** 获取输入按键的字符列表：[Key.value] 为 null 的将被排除 */
    fun getKeyChars(): List<String> {
        return this.keys.mapNotNull { key -> key.value }
    }

    /** 获取合并后的 [getKeyChars] 字符串 */
    fun getJoinedKeyChars(): String {
        return getKeyChars().joinToString("")
    }

    override fun getText(option: Option?): StringBuilder {
        val sb = StringBuilder()

        val word = getWord()
        if (word == null) {
            getKeyChars().forEach { ch -> sb.append(ch) }
            return sb
        }

        var value = word.value
        if (word is PinyinWord && option != null) {
            val spell = word.spell!!.value
            val variant = word.variant

            if (option.wordVariantUsed && variant != null) {
                value = variant
            }
            if (option.wordSpellUsedMode != null && spell != null) {
                when (option.wordSpellUsedMode) {
                    PinyinWord.SpellUsedMode.following -> {
                        value = String.format("%s(%s)", value, spell)
                    }
                    PinyinWord.SpellUsedMode.replacing -> {
                        value = spell
                    }
                }
            }
        }

        if (value != null) {
            sb.append(value)
        }
        return sb
    }

    // ======================= End: 输入按键相关处理 ======================

    // ======================= Start: 配对符号输入 ======================

    fun getPair(): CharInput? {
        return this.pair
    }

    fun setPair(pair: CharInput?) {
        if (pair == null) {
            clearPair()
            return
        }

        this.pair = pair
        // 同步设置对端关联
        this.pair!!.pair = this
    }

    fun clearPair() {
        if (this.pair != null) {
            this.pair!!.pair = null
        }
        this.pair = null
    }

    fun hasPair(): Boolean {
        return this.pair != null
    }

    // ======================= End: 配对符号输入 ======================

    // ======================= Start: 输入字 ======================

    /** 获取[输入字][InputWord] */
    fun getWord(): InputWord? {
        return this.word.value
    }

    /** 设置[输入字][InputWord] */
    fun setWord(word: InputWord?) {
        this.word = ConfirmableWord(word)
    }

    /** 是否有[输入字][getWord] */
    fun hasWord(): Boolean {
        return getWord() != null
    }

    /** 确认[输入字][getWord] */
    fun confirmWord() {
        this.word.confirmed = true
    }

    /** [输入字][getWord]是否已确认，已确认的字不会被词组预测等替换 */
    fun isWordConfirmed(): Boolean {
        return this.word.confirmed
    }

    // ======================= End: 输入字 ======================

    // ======================= Start: 拼音输入转换 ======================

    /** 是否为拼音 平/翘舌 开头 */
    fun is_Pinyin_SCZ_Starting(): Boolean {
        val chars = getKeyChars()
        if (chars.isEmpty()) {
            return false
        }

        val ch = chars[0]
        return ch.startsWith("s") || ch.startsWith("c") || ch.startsWith("z")
    }

    /** 切换拼音输入的平翘舌 */
    fun toggle_Pinyin_SCZ_Starting() {
        val key = getFirstKey() as CharKey
        var keyText = key.value!!

        if (keyText.startsWith("sh") || keyText.startsWith("ch") || keyText.startsWith("zh")) {
            keyText = keyText[0] + keyText.substring(2)
        } else if (keyText.startsWith("s") || keyText.startsWith("c") || keyText.startsWith("z")) {
            keyText = keyText[0] + "h" + keyText.substring(1)
        }

        replaceCharKeyText(key, 0, keyText)
    }

    /** 是否为拼音 前/后鼻韵 */
    fun is_Pinyin_NG_Ending(): Boolean {
        val chars = getKeyChars()
        if (chars.isEmpty()) {
            return false
        }

        val ch = chars[chars.size - 1]
        return ch.endsWith("eng") || ch.endsWith("ing") || ch.endsWith("ang")
            || ch.endsWith("en") || ch.endsWith("in") || ch.endsWith("an")
    }

    /** 切换拼音输入的前/后鼻韵 */
    fun toggle_Pinyin_NG_Ending() {
        val key = getLastKey() as CharKey
        var keyText = key.value!!

        if (keyText.endsWith("eng") || keyText.endsWith("ing") || keyText.endsWith("ang")) {
            keyText = keyText.substring(0, keyText.length - 1)
        } else if (keyText.endsWith("en") || keyText.endsWith("in") || keyText.endsWith("an")) {
            keyText += "g"
        }

        replaceCharKeyText(key, this.keys.size - 1, keyText)
    }

    /** 是否为拼音 n/l 开头 */
    fun is_Pinyin_NL_Starting(): Boolean {
        val chars = getKeyChars()
        if (chars.isEmpty()) {
            return false
        }

        val ch = chars[0]
        return ch.startsWith("n") || ch.startsWith("l")
    }

    /** 切换拼音输入的 n/l */
    fun toggle_Pinyin_NL_Starting() {
        val key = getFirstKey() as CharKey
        var keyValue = key.value!!

        if (keyValue.startsWith("n")) {
            keyValue = "l" + keyValue.substring(1)
        } else if (keyValue.startsWith("l")) {
            keyValue = "n" + keyValue.substring(1)
        }

        replaceCharKeyText(key, 0, keyValue)
    }

    protected fun replaceCharKeyText(key: CharKey, keyIndex: Int, keyValue: String) {
        val newKey = CharKey.build { b -> b.from(key).value(keyValue).label(keyValue) }

        this.keys[keyIndex] = newKey
    }

    // ======================= End: 拼音输入转换 ======================

    override fun equals(o: Any?): Boolean {
        if (this === o) {
            return true
        }
        if (o == null || javaClass != o.javaClass) {
            return false
        }

        val that = o as CharInput
        return this.keys == that.keys && Objects.equals(getWord(), that.getWord())
    }

    override fun hashCode(): Int {
        return Objects.hash(this.keys, getWord())
    }

    /** 已确认的字不会被词组预测等替换 */
    class ConfirmableWord internal constructor(internal val value: InputWord?) {
        internal var confirmed: Boolean = false
    }

    companion object {
        @JvmStatic
        fun from(keys: List<Key>): CharInput {
            val input = CharInput()

            input.replaceAllKeys(keys)

            return input
        }

        @JvmStatic
        fun from(vararg keys: Key): CharInput {
            return from(keys.toList())
        }

        /** 指定输入是否为[字符输入][CharInput]且仅包含[空格按键][CtrlKey.Type.Space] */
        @JvmStatic
        fun isSpace(input: Input?): Boolean {
            return input is CharInput && input.hasAllKeys { key -> CtrlKey.Type.Space.match(key) }
        }

        /** 指定输入是否为[字符输入][CharInput]且为有效拼音输入 */
        @JvmStatic
        fun isPinyin(input: Input?): Boolean {
            return input is CharInput && input.getWord() is PinyinWord
        }

        /** 是指定输入是否为[字符输入][CharInput]且仅包含标点符号 */
        @JvmStatic
        fun isSymbol(input: Input?): Boolean {
            return input is CharInput && input.hasAllKeys { key ->
                CharKey.Type.Symbol.match(key)
                    || key is SymbolKey
                    || (key is MathOpKey && !MathOpKey.Type.isOperator(key))
            }
        }

        /** 指定输入是否为[字符输入][CharInput]且仅包含英文字母、数字或二者的组合输入 */
        @JvmStatic
        fun isLatin(input: Input?): Boolean {
            return input is CharInput
                && !isPinyin(input)
                && input.hasAllKeys { key ->
                    CharKey.Type.Number.match(key)
                        || CharKey.Type.Alphabet.match(key)
                        // 确保括号与数字和运算符之间都有空格
                        || MathOpKey.Type.Brackets.match(key)
                        || MathOpKey.Type.Dot.match(key)
                }
        }

        /**
         * 指定输入是否为[字符输入][CharInput]且仅包含数字和唯一的[小数点][MathOpKey.Type.Dot]
         * <p/>
         * 注意，百分号需为独立的输入，不应该在数字输入中出现
         */
        @JvmStatic
        fun isNumber(input: Input?): Boolean {
            return input is CharInput && input.hasAllKeys { key ->
                CharKey.Type.Number.match(key) || MathOpKey.Type.Dot.match(key)
            }
        }

        /** 指定输入是否为[字符输入][CharInput]且仅包含表情符号 */
        @JvmStatic
        fun isEmoji(input: Input?): Boolean {
            return input is CharInput
                && (input.getWord() is EmojiWord
                    || input.hasAllKeys { key ->
                        CharKey.Type.Emoji.match(key) || InputWordKey.isEmoji(key)
                    })
        }

        /** 指定输入是否为[字符输入][CharInput]且仅包含[数学运算符][MathOpKey.Type.isOperator] */
        @JvmStatic
        fun isMathOp(input: Input?): Boolean {
            return input is CharInput && input.hasAllKeys { key -> MathOpKey.Type.isOperator(key) }
        }

        /** 是否仅使用[输入字][getWord]的[读音][PinyinWord.spell]作为指定输入的[文本内容][Input.getText] */
        @JvmStatic
        fun useWordSpellAsText(input: Input?, option: Option): Boolean {
            return option.wordSpellUsedMode == PinyinWord.SpellUsedMode.replacing
                && input is CharInput
                && input.getWord() is PinyinWord
        }
    }
}