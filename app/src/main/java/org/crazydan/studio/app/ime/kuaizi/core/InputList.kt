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

package org.crazydan.studio.app.ime.kuaizi.core

import org.crazydan.studio.app.ime.kuaizi.common.utils.CollectionUtils
import org.crazydan.studio.app.ime.kuaizi.core.input.CharInput
import org.crazydan.studio.app.ime.kuaizi.core.input.GapInput
import org.crazydan.studio.app.ime.kuaizi.core.input.InputWord
import org.crazydan.studio.app.ime.kuaizi.core.input.MathExprInput
import org.crazydan.studio.app.ime.kuaizi.core.input.completion.InputCompletion
import org.crazydan.studio.app.ime.kuaizi.core.input.completion.InputCompletions
import org.crazydan.studio.app.ime.kuaizi.core.input.word.PinyinWord
import org.crazydan.studio.app.ime.kuaizi.core.key.InputWordKey
import java.util.ArrayList
import java.util.Collections
import java.util.Objects

/**
 * 输入列表
 * <p/>
 * 输入列表由零个或多个 [Input] 组成，代表用户当前已输入和正在输入的内容
 * <p/>
 * [GapInput] 为两个可见输入之间的间隔，代表输入的一个插入位，也是一个光标位，
 * 其与可见输入成对添加和删除
 * <p/>
 * 通过 [cursor] 指示当前的输入位置，其中，[Cursor.selected]
 * 引用的是 [inputs] 列表中的输入对象（使用引用可消除位置变动所产生的位置同步需求），
 * 其引用的可以是 Gap，也可以是可见输入，但正在输入的内容是记录在 [Cursor.pending]
 * 中的，只有在输入完成并 [confirmPending] 后才会替换 [Cursor.selected]
 * 所引用的输入，该方式还可用于判断待输入[是否已被修改][hasChangedPending]
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2023-06-28
 */
class InputList {
    private val inputs: MutableList<Input> = ArrayList()
    private val cursor: Cursor = Cursor()

    /** 输入补全 */
    private var completions: InputCompletions? = null

    private var frozen: Boolean = false
    private var inputOption: Input.Option? = null

    init {
        // 确保始终至少有一个 GapInput
        reset()
    }

    /** 是否已被冻结 */
    fun isFrozen(): Boolean {
        return this.frozen
    }

    /**
     * 输入列表是否为空
     * <p/>
     * 包含有效的输入时，才不为空
     */
    fun isEmpty(): Boolean {
        for (input in this.inputs) {
            if (input !is GapInput && !Input.isEmpty(input)) {
                return false
            }
        }
        return hasEmptyPending()
    }

    fun getInputOption(): Input.Option? {
        return this.inputOption
    }

    fun setInputOption(option: Input.Option?) {
        this.inputOption = option
    }

    // =================== Start: 整体性处理 ====================

    /** 创建副本，对副本的第一层属性做变更不影响原始对象 */
    fun copy(): InputList {
        val target = InputList()
        target.replaceBy(this)

        return target
    }

    /** 替换为指定的 [InputList]，使二者数据相同，但第一层属性的引用是不相同的，可被直接修改 */
    fun replaceBy(source: InputList) {
        this.inputs.clear()
        this.inputs.addAll(source.inputs)

        this.cursor.replaceBy(source.cursor)
    }

    /** 重置 */
    fun reset() {
        this.inputOption = null

        this.inputs.clear()
        this.cursor.reset()

        // 始终包含并选中一个 Gap 位
        val gap = GapInput()
        this.inputs.add(gap)
        doSelect(gap)
    }

    /** 是否冻结输入列表？ */
    fun freeze(frozen: Boolean) {
        this.frozen = frozen
    }

    // =================== End: 整体性处理 ====================

    // ======================== Start: 处理输入补全 ==========================

    /** 获取输入补全的视图数据 */
    fun getCompletionViewDataList(): List<InputCompletion.ViewData> {
        if (this.completions == null) {
            return emptyList()
        }
        return this.completions!!.data.map { completion ->
            // Note: 使用输入选项，以确保汉字的繁/简转换符合应用的配置要求
            InputCompletion.ViewData.create(completion, getInputOption())
        }
    }

    /**
     * 新建 [输入补全][InputCompletions.Type.Latin] 类型的输入补全
     * <p/>
     * Note: 当前为单输入替换，仅需指定待应用补全的输入即可
     */
    fun newLatinCompletions(input: Input): InputCompletions {
        val index = getInputIndex(input)
        this.completions = InputCompletions.create(InputCompletions.Type.Latin, index, index + 1)

        return this.completions!!
    }

    /** 新建 [输入补全][InputCompletions.Type.Phrase_Word] 类型的输入补全 */
    fun newPhraseWordCompletions(start: Input, end: Input): InputCompletions {
        val startIndex = getInputIndex(start)
        val endIndex = getInputIndex(end)
        this.completions = InputCompletions.create(InputCompletions.Type.Phrase_Word, startIndex, endIndex + 1)

        return this.completions!!
    }

    /**
     * 检查输入补全，若针对[当前选中输入][getSelected]无有效的输入补全，
     * 则清空已有的输入补全数据，否则，保留现有的输入补全数据
     *
     * @return 若有有效的输入补全数据，则返回 <code>true</code>，
     * 否则，返回 <code>false</code>
     */
    fun verifyCompletions(): Boolean {
        if (this.completions == null || this.frozen) {
            return false
        }

        val selectedIndex = getSelectedIndex()
        val isGapSelected = isGapSelected()

        // 当前选中输入在补全的应用范围之外时，对其不做补全
        if (selectedIndex < this.completions!!.applyRange.start
            || selectedIndex >= this.completions!!.applyRange.end
        ) {
            this.completions = null
            return false
        }

        val selected = getSelected()
        val pending = getPending()

        when (this.completions!!.type) {
            // 拉丁文补全仅针对拉丁文输入
            InputCompletions.Type.Latin -> {
                if ((Input.isEmpty(pending) && !CharInput.isLatin(selected))
                    || (!Input.isEmpty(pending) && !CharInput.isLatin(pending))
                ) {
                    this.completions = null
                    return false
                }
            }
            // 短语补全仅针对拼音输入
            InputCompletions.Type.Phrase_Word -> {
                // 拼音是单输入并直接确认的，因此，只有光标在 Gap 上时，才会构造输入补全
                if (!isGapSelected) {
                    this.completions = null
                    return false
                }
            }
        }
        return !this.completions!!.data.isEmpty()
    }

    /** 应用指定位置的输入补全。应用后，当前的输入补全将被清空，并将光标移到补全内容的尾部 */
    fun applyCompletion(position: Int) {
        val completions = this.completions!!
        this.completions = null

        val selectedIndex = getSelectedIndex()
        val isGapSelected = isGapSelected()
        var rangeStart = completions.applyRange.start
        var rangeEnd = completions.applyRange.end

        // 先确认当前的待输入，以确保补全位置是确定的
        confirmPending()
        // 补充在 Gap 上的待输入确认后的补全应用位置的偏移量
        // Note: 当前选中输入的位置必然已在补全的应用范围内，否则，是不会气泡显示补全内容的
        if (isGapSelected) {
            rangeStart += if (selectedIndex == rangeStart) 1 else 0
            rangeEnd += 1 // Note: 当光标在列表尾部时，该值可能会超出列表长度
        }

        // 在补全应用范围内的非空 CharInput 列表
        val charInputsInRange = CollectionUtils.subList(this.inputs, rangeStart, rangeEnd)
            .filter { input -> input is CharInput && !Input.isEmpty(input) }
            .map { input -> input as CharInput }

        val completion = completions.data[position]
        // 在应用范围内的输入，实施补全替换
        for (i in charInputsInRange.indices) {
            val target = charInputsInRange[i]
            val source = completion.inputs[i]

            when (completions.type) {
                InputCompletions.Type.Latin -> {
                    select(target)
                    withPending(source)
                    confirmPending()
                }
                InputCompletions.Type.Phrase_Word -> {
                    if (!target.isWordConfirmed() && source.hasWord()) {
                        target.setWord(source.getWord())
                        // 直接确认输入字，以避免后续进行的短语预测对其的修改
                        target.confirmWord()
                    }
                }
            }
        }

        // 在应用范围之外多余的补全，做输入新增：倒序新增，以确保新增位置始终不变
        var i = completion.inputs.size - 1
        while (i >= charInputsInRange.size) {
            val source = completion.inputs[i]

            select(rangeEnd)
            withPending(source)
            confirmPending()

            i--
        }

        // 确保光标移动到后续位置
        confirmPendingAndSelectNext()
    }

    // ======================== End: 处理输入补全 ==========================

    // ======================== Start: 处理待输入 ==========================

    /**
     * 获取[当前选中输入][getSelected]的待输入
     * <p/>
     * 有可能为 [MathExprInput]，默认均为 [CharInput]
     *
     * @return 不会为 null
     */
    fun getPending(): Input {
        return this.cursor.pending!!
    }

    /**
     * 获取[当前选中输入][getSelected]的待输入
     * <p/>
     * 待输入必须为 [CharInput] 类型
     */
    fun getCharPending(): CharInput {
        val pending = getPending()
        assert(pending is CharInput)

        return pending as CharInput
    }

    /**
     * 获取[当前选中输入][getSelected]的待输入
     * <p/>
     * 待输入必须为 [MathExprInput] 类型
     */
    fun getMathExprPending(): MathExprInput {
        val pending = getPending()
        assert(pending is MathExprInput)

        return pending as MathExprInput
    }

    /** 获取指定输入上的待输入 */
    fun getPendingOn(input: Input): Input? {
        return if (isSelected(input)) getPending() else null
    }

    /** 获取指定输入上的非空待输入 */
    fun getNoneEmptyPendingOn(input: Input): Input? {
        val pending = getPendingOn(input)
        return if (Input.isEmpty(pending)) null else pending
    }

    /** 若存在则获取非空待输入，否则，返回输入自身 */
    private fun getNoneEmptyPendingOrSelf(input: Input?): Input? {
        val pending = getNoneEmptyPendingOn(input!!)
        return pending ?: input
    }

    /** 当前的待输入是否为空 */
    fun hasEmptyPending(): Boolean {
        return Input.isEmpty(getPending())
    }

    /**
     * 当前的待输入是否已被修改
     * <p/>
     * 待输入内容与 [getSelected] 内容不一致，则表示其已被修改
     */
    fun hasChangedPending(): Boolean {
        val selected = getSelected()
        val pending = getPending()

        return !selected.equals(pending)
    }

    /**
     * 为[当前选中输入][getSelected]创建空白的 [CharInput] 类型的[待输入][getPending]
     * <p/>
     * Note: 现有的待输入不做[确认][confirmPending]
     */
    fun newCharPending(): CharInput {
        val pending = CharInput()
        withPending(pending)

        return pending
    }

    /**
     * 为[当前选中输入][getSelected]创建空白的 [MathExprInput] 类型的[待输入][getPending]
     * <p/>
     * Note: 现有的待输入不做[确认][confirmPending]
     */
    fun newMathExprPending(): MathExprInput {
        val pending = MathExprInput()
        withPending(pending)

        return pending
    }

    /**
     * 使用[当前选中输入][getSelected]的[副本][Input.copy]重建其[待输入][getPending]
     * <p/>
     * Note: 现有的待输入不做[确认][confirmPending]
     */
    fun newSelectedPending(): Input {
        val pending = getSelected().copy()
        withPending(pending)

        return pending
    }

    /**
     * 将[当前选中输入][getSelected]的[待输入][getPending]设置为指定输入
     * <p/>
     * Note: 现有的待输入不做[确认][confirmPending]
     */
    private fun withPending(input: Input) {
        this.cursor.withPending(input)
    }

    /**
     * 丢弃[当前选中输入][getSelected]的[待输入][getPending]
     * <p/>
     * 根据当前选中输入的类型构造新的空白待输入，若当前选中输入为 [GapInput]，则构造
     * [CharInput] 类型的待输入
     */
    fun dropPending() {
        val selected = getSelected()

        if (selected is MathExprInput) {
            newMathExprPending()
        } else {
            newCharPending()
        }
    }

    /**
     * [确认当前待输入][confirmPending]，再后移光标，并在新位置新建待输入
     * <p/>
     * 即，[confirmPendingAndSelectByOffset] 的参数为 <code>1</code>
     */
    fun confirmPendingAndSelectNext() {
        confirmPendingAndSelectByOffset(1)
    }

    /**
     * [确认当前待输入][confirmPending]，再前移光标，并在新位置新建待输入
     * <p/>
     * 即，[confirmPendingAndSelectByOffset] 的参数为 <code>-1</code>
     */
    fun confirmPendingAndSelectPrevious() {
        confirmPendingAndSelectByOffset(-1)
    }

    /**
     * [确认当前待输入][confirmPending]，
     * 再后移光标到指定的偏移位置，并在该位置新建待输入
     */
    fun confirmPendingAndSelectByOffset(offset: Int) {
        val confirmedPendingIndex = confirmPending()
        if (confirmedPendingIndex < 0) {
            return
        }

        val newSelected = this.inputs[confirmedPendingIndex + offset]
        doSelect(newSelected)
    }

    /** [确认当前待输入][confirmPending]，并[选中指定输入][select] */
    fun confirmPendingAndSelect(input: Input) {
        confirmPendingAndSelect(input, false)
    }

    /**
     * [确认当前待输入][confirmPending]，并[选中指定输入][select]
     *
     * @param force
     *         若为 true，则对于已选中的 input，将强制重新[选择][doSelect]
     */
    fun confirmPendingAndSelect(input: Input, force: Boolean) {
        confirmPending()

        val index = getInputIndex(input)
        if (index < 0) {
            return
        }

        if (force || !isSelected(input)) {
            doSelect(input)
        }
    }

    /** [确认当前待输入][confirmPending]，并[选中最后一个输入][selectLast] */
    fun confirmPendingAndSelectLast() {
        confirmPending()
        selectLast()
    }

    /**
     * 与 [confirmPending] 的逻辑一致，
     * 只是待输入的 [Input.confirm] 接口将被调用，
     * 也即，始终传参 <code>false</code>
     */
    fun confirmPending(): Int {
        return confirmPending(false)
    }

    /**
     * 确认当前待输入，并返回确认后的[当前选中输入位置][getSelectedIndex]
     * <p/>
     * <ul>
     * <li>待输入为空时，不做处理；</li>
     * <li>原位置为 Gap 时，插入待输入；</li>
     * <li>原位置为字符输入时，将其替换为待输入；</li>
     * </ul>
     *
     * @param notConfirmPendingSelf
     *         是否不调用待输入的 [Input.confirm] 接口？
     *         对于 [MathExprInput]，调用该接口会使得其内嵌输入列表的待输入也被确认，
     *         这在输入过程中手动选择其他输入时，会造成点击时的视图状态与确认后的数据状态不一致，
     *         因此，需保持内嵌输入列表的待输入状态
     * @return 若未作确认（空白待输入无需确认），则返回 <code>-1</code>，否则，返回当前的已选择输入的位置
     */
    fun confirmPending(notConfirmPendingSelf: Boolean): Int {
        val selectedIndex = getSelectedIndex()
        if (selectedIndex < 0) {
            return -1
        }

        val selected = getSelected()
        val pending = getPending()

        if (Input.isEmpty(pending)) {
            // 若当前为空白算术输入，则直接将其移除
            if (selected is MathExprInput && Input.isEmpty(selected)) {
                removeNonGapInputAt(selectedIndex)

                // 选中相邻的后继 Gap
                doSelect(selectedIndex - 1)
            }

            // Note：当前待输入可能为空白的算术输入，
            // 为了确保确认后能继续接受普通输入，需重置当前的待输入
            newCharPending()

            return -1
        }

        // 先由待输入做其内部确认
        if (!notConfirmPendingSelf) {
            pending.confirm()
        }

        if (selected is GapInput) {
            // Note: 新的 Gap 位置自动后移，故无需更新光标的选中对象
            val gap = GapInput()

            this.inputs.addAll(selectedIndex, listOf(gap, pending))
        } else {
            // 保持对配对符号的引用
            if (selected is CharInput && pending is CharInput) {
                pending.setPair(selected.getPair())
            }

            this.inputs[selectedIndex] = pending
        }

        doSelect(pending)

        return getSelectedIndex()
    }

    // ======================== End: 处理待输入 ==========================

    // ======================== Start: 处理当前选中输入 ==========================

    /**
     * 获取当前选中输入，即，[输入光标][Cursor]指向的 [inputs] 中的输入，
     * 其将通过[待输入][getPending]接受输入按键
     *
     * @return 始终不为 null，可能为 [GapInput]
     */
    fun getSelected(): Input {
        return this.cursor.selected!!
    }

    /** 获取[当前选中输入][getSelected]的位置 */
    fun getSelectedIndex(): Int {
        val selected = getSelected()
        return getInputIndex(selected)
    }

    /** 指定输入是否已选中 */
    fun isSelected(input: Input?): Boolean {
        return getSelected() === input
    }

    /** [当前选中输入][getSelected]是否为 Gap 位 */
    fun isGapSelected(): Boolean {
        return getSelected() is GapInput
    }

    /** [选中指定的输入][select] */
    fun select(input: Input) {
        val index = getInputIndex(input)
        select(index)
    }

    /**
     * 选中指定位置的输入
     * <p/>
     * 注：<ul>
     * <li>若指定输入已选中，则不做处理；</li>
     * <li>自动确认当前的待输入；</li>
     * </ul>
     */
    fun select(index: Int) {
        val input = getInput(index)
        if (input == null || isSelected(input)) {
            return
        }

        confirmPendingAndSelectNext()

        doSelect(input)
    }

    /**
     * 从当前位置向后选中匹配到的第一个输入
     * <p/>
     * 若未匹配到输入，则不做任何处理
     */
    fun selectNextFirstMatched(filter: java.util.function.Predicate<Input>): Input? {
        val index = getSelectedIndex()
        val lastIndex = this.inputs.size - 1
        if (index >= lastIndex) {
            return null
        }

        for (i in index + 1..lastIndex) {
            val next = this.inputs[i]

            if (filter.test(next)) {
                doSelect(next)

                return next
            }
        }
        return null
    }

    /**
     * 选中最后一个输入
     * <p/>
     * 若已选中最后一个输入，则不做处理
     *
     * @return 返回选中的输入
     */
    fun selectLast(): Input {
        val last = getLastInput()!!

        if (!isSelected(last)) {
            doSelect(last)
        }
        return last
    }

    /** 清除在当前输入上的[配对符号输入][CharInput.getPair] */
    fun clearPairOnSelected() {
        val selected = getSelected()

        if (selected is CharInput) {
            selected.clearPair()
        }
    }

    /**
     * 删除[当前选中输入][getSelected]
     * <p/>
     * 对于 Gap 输入，则仅清空其[待输入][getPending]内容
     */
    fun deleteSelected() {
        val selected = getSelected()

        if (selected !is GapInput) {
            doDeleteBackward(false)
        }

        // 重建待输入
        dropPending()
    }

    /** 选中指定的输入，并重建其待输入 */
    private fun doSelect(input: Input) {
        this.cursor.select(input)
    }

    /** 选中指定的输入，并重建其待输入 */
    private fun doSelect(index: Int) {
        val input = this.inputs[index]
        doSelect(input)
    }

    /** 判断当前输入列表是否有唯一的配对输入 */
    fun hasOnlyOnePairInputs(): Boolean {
        if (this.inputs.size == 5) {
            val first = this.inputs[1]
            val middle = getNoneEmptyPendingOrSelf(this.inputs[2])
            val last = this.inputs[3]

            return (middle == null || middle is GapInput)
                && first is CharInput
                && last is CharInput
                && first.getPair() === last
                && last.getPair() === first
        }
        return false
    }

    // ======================== End: 处理当前选中输入 ==========================

    // ======================== Start: 处理普通输入 ==========================

    /** 是否包含指定的输入 */
    fun hasInput(input: Input?): Boolean {
        return getInputIndex(input, true) >= 0
    }

    /** 获取全部 [Input]，用于遍历列表中的输入 */
    fun getInputs(): List<Input> {
        return Collections.unmodifiableList(this.inputs)
    }

    /** 获取全部 [CharInput]：不包含[待输入][getCharPending] */
    fun getCharInputs(): MutableList<CharInput> {
        return this.inputs.filterIsInstance<CharInput>().toMutableList()
    }

    /** 获取指定输入的位置 */
    fun getInputIndex(input: Input?): Int {
        return getInputIndex(input, false)
    }

    /**
     * 获取指定输入所在的位置
     *
     * @param matchPending
     *         在确定位置时，是否匹配[待输入][getPending]，
     *         即，若指定输入为待输入，则返回[当前选中输入][getSelected]的位置
     */
    private fun getInputIndex(input: Input?, matchPending: Boolean): Int {
        var target = input
        if (target == null) {
            return -1
        } else if (matchPending && getPending() === target) {
            target = getSelected()
        }

        // Note: 这里需要做对象引用的判断，以避免内容相同的输入被判定为已选择
        return CollectionUtils.indexOfRef(this.inputs, target)
    }

    /** 获取指定位置的输入 */
    fun getInput(index: Int): Input? {
        return getInput(index, false)
    }

    /**
     * 获取指定位置的输入
     *
     * @param pendingFirst
     *         [待输入][getPending]优先，
     *         即，当指定位置为[已选中输入][getSelected]时，
     *         返回待输入
     */
    private fun getInput(index: Int, pendingFirst: Boolean): Input? {
        if (index < 0 || index >= this.inputs.size) {
            return null
        }

        val input = this.inputs[index]
        return if (pendingFirst && input === getSelected()) getPending() else input
    }

    fun getFirstInput(): Input? {
        return CollectionUtils.first(this.inputs)
    }

    fun getLastInput(): Input? {
        return CollectionUtils.last(this.inputs)
    }

    fun getFirstCharInput(): CharInput? {
        for (input in this.inputs) {
            if (input is CharInput) {
                return input as CharInput
            }
        }
        return null
    }

    fun getLastCharInput(): CharInput? {
        for (i in this.inputs.size - 1 downTo 0) {
            val input = this.inputs[i]
            if (input is CharInput) {
                return input as CharInput
            }
        }
        return null
    }

    /** 获取指定输入之前的输入 */
    fun getInputBefore(input: Input): Input? {
        val index = getInputIndex(input)
        if (index <= 0) {
            return null
        }
        return this.inputs[index - 1]
    }

    /** 获取已选中输入之前的输入 */
    fun getInputBeforeSelected(): Input? {
        return getInputBefore(getSelected())
    }

    /**
     * 回删输入
     * <p/>
     * 若当前为光标位，则删除其前面的输入；
     * 若当前为拉丁字符输入，则从其尾部逐字删除该输入；
     * 若当前为配对符号输入，则同时删除其另一侧的符号输入；
     * 若为其他输入，则直接删除该输入
     */
    fun deleteBackward() {
        doDeleteBackward(true)
    }

    /**
     * 回删输入
     * <p/>
     * 若当前为光标位，则删除其前面的输入；
     * 若当前为拉丁字符输入，则从其尾部逐字删除该输入；
     * 若当前为配对符号输入，则同时删除其另一侧的符号输入；
     * 若为其他输入，则直接删除该输入
     */
    private fun doDeleteBackward(byStep: Boolean) {
        var selectedIndex = getSelectedIndex()
        if (selectedIndex < 0) {
            return
        }

        val selected = getSelected()
        val pending = getPending()
        val current = if (!Input.isEmpty(pending)) pending else selected
        // 逐字删除拉丁字符输入的最后一个字符
        if (byStep && CharInput.isLatin(current)) {
            val input = current as CharInput
            if (input.countKeys() > 1) {
                input.dropLastKey()
                return
            }
        }

        // 删除当前光标之前的输入或其待输入
        if (selected is GapInput) {
            if (selectedIndex > 0 && hasEmptyPending()) {
                val prevIndex = selectedIndex - 1
                val prev = this.inputs[prevIndex]

                if (CharInput.isLatin(prev) && (prev as CharInput).countKeys() > 1) {
                    doSelect(prev)
                } else {
                    removePairCharInputOf(prev)

                    // Note：当光标在 中间没有字符输入的配对符号 的中间位置时，
                    // 先删除其后的 配对字符输入 会导致该光标也被删除，
                    // 且其所在位置由 被删除的配对字符输入 的后继 Gap 填充，
                    // 故而，新光标位置不变但对应的 Gap 引用需更新
                    if (getSelectedIndex() < 0) {
                        doSelect(this.inputs[selectedIndex])
                    }

                    removeNonGapInput(prev)
                }
            } else {
                dropPending()
            }
        }
        // 删除当前选中输入及其 Gap 位
        else {
            removePairCharInputOf(selected)

            // Note：当选中 左侧配对符号输入 且 配对符号中间 没有其他字符输入时，
            // 先删除右侧的 配对符号输入 会导致待选中的 Gap 一并被删除，
            // 且该光标所在位置由 被删除的配对字符输入 的后继 Gap 填充，
            // 故而，新光标位置不变但对应的 Gap 引用需更新
            selectedIndex = getSelectedIndex()
            val newSelected = this.inputs[selectedIndex + 1]

            removeNonGapInput(selected)

            // 再将当前光标后移
            doSelect(newSelected)
        }
    }

    /** 删除指定的非 Gap 输入 */
    private fun removeNonGapInput(input: Input) {
        val index = getInputIndex(input)

        removeNonGapInputAt(index)
    }

    /** 删除指定位置的非 Gap 输入 */
    private fun removeNonGapInputAt(index: Int) {
        if (index <= 0) {
            return
        }

        val input = this.inputs[index]
        if (input is GapInput) {
            return
        }

        // 输入位
        this.inputs.removeAt(index)
        // Gap 位
        this.inputs.removeAt(index - 1)
    }

    /** 删除指定输入的[配对输入][CharInput.getPair] */
    private fun removePairCharInputOf(input: Input) {
        if (input !is CharInput) {
            return
        }

        val pairInput = input.getPair()

        val pairInputIndex = getInputIndex(pairInput)
        if (pairInputIndex < 0) {
            return
        }

        pairInput!!.clearPair()
        removeNonGapInputAt(pairInputIndex)
    }

    // ======================== End: 处理普通输入 ==========================

    // ======================== Start: 处理输入间的空格 ==========================

    /**
     * 判断指定位置是否需要添加 Gap 空格
     * <p/>
     * 需要添加 Gap 空格的输入，在最终输出 [文本内容][getText] 时，
     * 会在其所在位置添加一个空格，用以表示两个输入的内容是不相连的
     * <p/>
     * 由于 Gap 空格是出现在两个可见输入之间的，因此，只需要为 [GapInput]
     * 添加空格，进而只需要判断在 [GapInput] 左右两侧的输入是否需要间隔即可
     * <p/>
     * 注意，该接口只针对已经确认输入后的 [inputs] 列表，
     * 若存在待确认输入，则需要通过 [needGapSpace] 确定待输入左右两侧是否需要添加空格
     */
    fun needGapSpace(i: Int): Boolean {
        val total = this.inputs.size
        // 在首/尾位置均不需要空格
        if (i <= 0 || i >= total - 1) {
            return false
        }

        val input = this.inputs[i]
        if (input !is GapInput) {
            return false
        }

        val left = this.inputs[i - 1]
        val right = this.inputs[i + 1]

        return needGapSpace(left, right)
    }

    /** 判断指定的左右两个输入之间是否需要 Gap 空格 */
    fun needGapSpace(left: Input?, right: Input?): Boolean {
        var l = getNoneEmptyPendingOrSelf(left)
        var r = getNoneEmptyPendingOrSelf(right)

        if (l == null || r == null) {
            return false
        }
        // 已经有显式的空格，则不需要再添加空格
        else if (CharInput.isSpace(l) || CharInput.isSpace(r)) {
            return false
        }

        // Note: 算术输入的结构更复杂，优先检查该类型
        if ((l is MathExprInput && !Input.isEmpty(l))
            || (r is MathExprInput && !Input.isEmpty(r))
        ) {
            return true
        }
        // 数学运算符左右都需有空格
        else if (CharInput.isMathOp(l) || CharInput.isMathOp(r)) {
            return true
        } //
        else if (CharInput.isLatin(l)) {
            return !CharInput.isSymbol(r)
        } //
        else if (CharInput.isLatin(r)) {
            return !CharInput.isSymbol(l)
        }

        val option = getInputOption()
        if (CharInput.useWordSpellAsText(l, option!!)) {
            return !CharInput.isSymbol(r)
        } //
        else if (CharInput.useWordSpellAsText(r, option)) {
            return !CharInput.isSymbol(l)
        }
        return false
    }

    // ======================== End: 处理输入间的空格 ==========================

    // ====================== Start: 处理输入结果 ======================

    /** 获取输入文本内容：必须先确认当前输入，否则，会出现不能正确添加输入间的空格的问题 */
    fun getText(): StringBuilder {
        val option = getInputOption()
        return getText(option)
    }

    /** 获取输入文本内容：必须先确认当前输入，否则，会出现不能正确添加输入间的空格的问题 */
    fun getText(option: Input.Option?): StringBuilder {
        val sb = StringBuilder()

        val total = this.inputs.size
        for (i in 0 until total) {
            val input = this.inputs[i]

            sb.append(input.getText(option))

            if (needGapSpace(i)) {
                sb.append(" ")
            }
        }
        return sb
    }

    /** 获取全部的表情符号 */
    fun getEmojis(): List<InputWord> {
        return this.inputs
            .filter { CharInput.isEmoji(it) }
            .map { it as CharInput }
            .mapNotNull { input ->
                val word = input.getWord()
                val key = input.getFirstKey()

                if (word != null) {
                    word
                } else if (key is InputWordKey) {
                    (key as InputWordKey).word
                } else {
                    null
                }
            }
    }

    /** 获取拉丁文输入 */
    fun getLatins(): List<String> {
        return this.inputs
            .filter { CharInput.isLatin(it) }
            .mapNotNull { input ->
                input.getText().toString()
            }
    }

    /** 获取全部的拼音短语 */
    fun getPinyinPhraseWords(): List<List<PinyinWord>> {
        val phrases = ArrayList<List<PinyinWord>>()

        var phrase = ArrayList<PinyinWord>()
        for (i in 0 until this.inputs.size) {
            val input = getInput(i, true)

            if (isPinyinPhraseEndAt(i)) {
                if (phrase.isNotEmpty()) {
                    phrases.add(phrase)
                    phrase = ArrayList()
                }
            } else if (CharInput.isPinyin(input)) {
                phrase.add((input as CharInput).getWord() as PinyinWord)
            }
        }

        if (phrase.isNotEmpty()) {
            phrases.add(phrase)
        }

        return phrases
    }

    /** 获取从指定输入开始及其之前的连续拼音字 */
    fun getPinyinPhraseWordsFrom(fromInput: Input): List<PinyinWord> {
        val fromIndex = getInputIndex(fromInput, true)
        if (fromIndex < 0) {
            return emptyList()
        }

        val words = ArrayList<PinyinWord>()
        for (i in fromIndex downTo 0) {
            val input = getInput(i, true)

            if (!CharInput.isPinyin(input)) {
                break
            }
            words.add((input as CharInput).getWord() as PinyinWord)
        }

        Collections.reverse(words)

        return words
    }

    /**
     * 获取指定输入所在的拼音短语输入
     * <p/>
     * 段落为不包含逗号、分号、冒号、句号等符号的连续输入
     *
     * @return 不返回 null
     */
    fun getPinyinPhraseInputWhichContains(fromInput: Input): List<CharInput> {
        val fromIndex = getInputIndex(fromInput, true)
        if (fromIndex < 0) {
            return emptyList()
        }

        val phrase = ArrayList<CharInput>(this.inputs.size)
        // @return false - 中止添加；true - 继续添加
        val addInputToPhrase: (Int) -> Boolean = { index ->
            if (isPinyinPhraseEndAt(index)) {
                false
            } else {
                val input = getInput(index, true)
                if (input is CharInput && !Input.isEmpty(input)) {
                    phrase.add(input as CharInput)
                }
                true
            }
        }

        // 先找之前的（不含起点）
        var i = fromIndex - 1
        while (i >= 0) {
            if (!addInputToPhrase(i)) {
                break
            }
            i--
        }
        Collections.reverse(phrase)

        // 再找之后的（包含起点）
        i = fromIndex
        while (i < this.inputs.size) {
            if (!addInputToPhrase(i)) {
                break
            }
            i++
        }

        return phrase
    }

    /** 指定的输入是否代表段落结束 */
    private fun isPinyinPhraseEndAt(index: Int): Boolean {
        val input = getInput(index, true)
        if (input is GapInput) {
            return false
        } else if (input !is CharInput || CharInput.isSpace(input)) {
            return true
        } else if (!CharInput.isSymbol(input)) {
            return false
        }

        val chars = (input as CharInput).getJoinedKeyChars()
        // 英文结束标点符号左右两边为中文时，则从该符号处结束短语
        if (listOf(",", ".", ";", ":", "?", "!").contains(chars)) {
            val left = getInput(index - 1, true)
            val right = getInput(index + 1, true)

            return (left == null || CharInput.isPinyin(left))
                && (right == null || CharInput.isPinyin(right))
        }

        return listOf("，", "。", "；", "：", "？", "！", "∶", "…").contains(chars)
    }

    override fun toString(): String {
        return getText().toString()
    }

    // ====================== End: 处理输入结果 ======================

    // ========================= Start: 嵌套使用 =======================

    override fun equals(o: Any?): Boolean {
        if (this === o) {
            return true
        }
        if (o == null || javaClass != o.javaClass) {
            return false
        }

        val that = o as InputList
        return this.inputs == that.inputs && this.cursor == that.cursor
    }

    override fun hashCode(): Int {
        return Objects.hash(this.inputs, this.cursor)
    }

    // ========================= End: 嵌套使用 =======================

    private class Cursor {
        /** 光标位置指向的已选中输入 */
        var selected: Input? = null
        /** 光标位置待插入的输入，不能为 [GapInput] */
        var pending: Input? = null

        /** 替换为指定的 [Cursor]，使二者数据相同，其属性的引用相同 */
        fun replaceBy(source: Cursor) {
            this.selected = source.selected
            this.pending = source.pending
        }

        /** 重置 */
        fun reset() {
            this.selected = null
            this.pending = null
        }

        /**
         * 选中指定输入，并将其复制一份作为其待输入，
         * 若输入为 Gap，则为其创建空白的 [CharInput] 类型的待输入
         */
        fun select(input: Input) {
            assert(input != null)

            val pending = if (input is GapInput) CharInput() else input.copy()
            this.selected = input

            withPending(pending)
        }

        /** 设置指定的待输入（不能为 [GapInput]） */
        fun withPending(input: Input) {
            assert(input != null)
            assert(input !is GapInput)

            this.pending = input
        }

        override fun equals(o: Any?): Boolean {
            if (this === o) {
                return true
            }
            if (o == null || javaClass != o.javaClass) {
                return false
            }

            val that = o as Cursor
            return Objects.equals(this.selected, that.selected)
                && Objects.equals(this.pending, that.pending)
        }

        override fun hashCode(): Int {
            return Objects.hash(this.selected, this.pending)
        }
    }
}