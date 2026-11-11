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

package org.crazydan.studio.app.ime.kuaizi.core.keyboard

import org.crazydan.studio.app.ime.kuaizi.common.utils.CollectionUtils
import org.crazydan.studio.app.ime.kuaizi.core.Input
import org.crazydan.studio.app.ime.kuaizi.core.InputList
import org.crazydan.studio.app.ime.kuaizi.core.Key
import org.crazydan.studio.app.ime.kuaizi.core.KeyFactory
import org.crazydan.studio.app.ime.kuaizi.core.Keyboard
import org.crazydan.studio.app.ime.kuaizi.core.KeyboardContext
import org.crazydan.studio.app.ime.kuaizi.core.input.CharInput
import org.crazydan.studio.app.ime.kuaizi.core.input.InputWord
import org.crazydan.studio.app.ime.kuaizi.core.input.completion.InputCompletion
import org.crazydan.studio.app.ime.kuaizi.core.input.completion.InputCompletions
import org.crazydan.studio.app.ime.kuaizi.core.input.word.EmojiWord
import org.crazydan.studio.app.ime.kuaizi.core.input.word.PinyinWord
import org.crazydan.studio.app.ime.kuaizi.core.key.CtrlKey
import org.crazydan.studio.app.ime.kuaizi.core.key.InputWordKey
import org.crazydan.studio.app.ime.kuaizi.core.keyboard.keytable.PinyinCandidateKeyTable
import org.crazydan.studio.app.ime.kuaizi.core.keyboard.state.PinyinCandidateAdvanceFilterStateData
import org.crazydan.studio.app.ime.kuaizi.core.keyboard.state.PinyinCandidateChooseStateData
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserKeyMsg
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserKeyMsgType
import org.crazydan.studio.app.ime.kuaizi.dict.PinyinCharsTree
import org.crazydan.studio.app.ime.kuaizi.dict.PinyinDict
import java.util.ArrayList
import java.util.Objects
import java.util.function.Consumer

/**
 * [拼音候选字键盘][Type.Pinyin_Candidate]
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2024-12-10
 */
class PinyinCandidateKeyboard : InputCandidateKeyboard() {

    override fun getType(): Keyboard.Type {
        return Keyboard.Type.Pinyin_Candidate
    }

    override fun start(context: KeyboardContext) {
        start_InputCandidate_Choosing(context, false)
    }

    private fun createKeyTable(context: KeyboardContext): PinyinCandidateKeyTable {
        val keyTableConf = createKeyTableConfig(context)

        return PinyinCandidateKeyTable.create(keyTableConf)
    }

    override fun buildKeyFactory(context: KeyboardContext): KeyFactory {
        val keyTable = createKeyTable(context)

        return when (this.state.type) {
            State.Type.InputCandidate_Choose_Doing -> {
                val stateData: PinyinCandidateChooseStateData = this.state.data()

                val dict = context.dict!!.usePinyinDict()
                val charsTree = dict.getPinyinCharsTree()

                KeyFactory {
                    keyTable.createGrid(
                        charsTree,
                        stateData.input,
                        stateData.getSpells(),
                        stateData.getPagingData(),
                        stateData.getPageStart(),
                        stateData.getFilter()
                    )
                }
            }
            State.Type.InputCandidate_Advance_Filter_Doing -> {
                val stateData: PinyinCandidateAdvanceFilterStateData = this.state.data()

                KeyFactory {
                    keyTable.createAdvanceFilterGrid(
                        stateData.getSpells(),
                        stateData.getPagingData(),
                        stateData.getPageStart(),
                        stateData.getFilter()
                    )
                }
            }
            else -> throw IllegalStateException("Unexpected state: " + this.state.type)
        }
    }

    override fun try_On_Common_UserKey_Msg(context: KeyboardContext, msg: UserKeyMsg): Boolean {
        if (super.try_On_Common_UserKey_Msg(context, msg)) {
            return true
        }

        // 仅需处理高级过滤状态的操作
        if (this.state.type != State.Type.InputCandidate_Advance_Filter_Doing) {
            return false
        }

        val key: Key = context.key()
        if (msg.type == UserKeyMsgType.FingerFlipping) {
            // Note: 高级过滤的翻页与普通翻页共享逻辑代码
            on_InputCandidate_Choose_Doing_FingerFlipping_Msg(context, msg)
        }
        // Note: 部首和拼音过滤均为 CtrlKey 类型
        else if (key is CtrlKey) {
            on_InputCandidate_Advance_Filter_Doing_CtrlKey_Msg(context, msg)
        }
        return true
    }

    override fun on_InputCandidate_Choose_Doing_PagingKey_Msg(context: KeyboardContext, msg: UserKeyMsg) {
        // Note: 先做消息过滤，因为，不同的消息会携带不同类型的按键
        if (msg.type != UserKeyMsgType.SingleTap_Key) {
            return
        }

        val key: InputWordKey = context.key()
        val inputList = context.inputList!!

        if (key.disabled) {
            return
        }

        play_SingleTick_InputAudio(context)
        show_InputChars_Input_Popup(context)

        val word = key.word
        // 候选字列表中的表情作为新增插入，不对当前候选字做替换
        if (word is EmojiWord) {
            inputList.confirmPendingAndSelectNext()

            // Note：补充输入按键，以避免待输入为空
            val wordKey = InputWordKey.build(word)
            val pending = inputList.getCharPending()

            pending.appendKey(wordKey)
        }

        // 更新最新的待输入
        val pending = inputList.getCharPending()
        pending.setWord(word)

        // 确认候选字
        confirm_InputList_Pending_InputCandidate(context)
    }

    override fun on_InputCandidate_Choose_Doing_CtrlKey_Msg(context: KeyboardContext, msg: UserKeyMsg) {
        if (msg.type != UserKeyMsgType.SingleTap_Key) {
            return
        }

        val key: CtrlKey = context.key()
        when (key.type) {
            CtrlKey.Type.ConfirmInput -> {
                play_SingleTick_InputAudio(context)

                confirm_InputList_Pending_InputCandidate(context)
            }
            CtrlKey.Type.Toggle_Pinyin_Spell -> {
                play_SingleTick_InputAudio(context)

                val inputList = context.inputList!!
                val pending = inputList.getCharPending()

                val option: CtrlKey.Option<CtrlKey.PinyinToggleMode> = key.option()
                when (option.value) {
                    CtrlKey.PinyinToggleMode.ng_end -> pending.toggle_Pinyin_NG_Ending()
                    CtrlKey.PinyinToggleMode.nl_start -> pending.toggle_Pinyin_NL_Starting()
                    CtrlKey.PinyinToggleMode.zcs_start -> pending.toggle_Pinyin_SCZ_Starting()
                }

                start_InputCandidate_Choosing(context, true)
            }
            CtrlKey.Type.Filter_PinyinCandidate_by_Spell -> {
                play_SingleTick_InputAudio(context)
                show_InputChars_Input_Popup(context)

                val stateData: PinyinCandidateChooseStateData = this.state.data()

                val filter = stateData.getFilter()
                filter.addSpellByKey(key)

                stateData.updateFilter(filter)

                fire_InputCandidate_Choose_Doing(context)
            }
            CtrlKey.Type.Filter_PinyinCandidate_advance -> {
                play_SingleTick_InputAudio(context)

                start_InputCandidate_Advance_Filtering(context)
            }
            else -> {}
        }
    }

    // ===================== Start: 候选字选择 =====================

    /** 进入候选字选择状态，并处理候选字翻页 */
    private fun start_InputCandidate_Choosing(context: KeyboardContext, pinyinChanged: Boolean) {
        val inputList = context.inputList!!
        val pending = inputList.getCharPending()

        val keyTable = createKeyTable(context)
        val pageSize = keyTable.getKeysPageSize()
        val bestCandidatesTop = keyTable.getBestCandidatesCount()
        val bestEmojisTop = pageSize - bestCandidatesTop

        val dict = context.dict!!.usePinyinDict()
        val candidateMap = dict.getCandidates(pending)
        var allCandidates: MutableList<InputWord?> = ArrayList(candidateMap.values)

        val topBestCandidateIds = dict.getTopBestCandidateIds(pending, bestCandidatesTop)
        var topBestCandidates: MutableList<InputWord?> = topBestCandidateIds.mapNotNull { id -> candidateMap[id] }.toMutableList()

        // 拼音修正后，需更新其自动确定的候选字
        if (pinyinChanged) {
            PinyinCandidateKeyboard.determine_NotConfirmed_InputWord(dict, pending)
        }

        // 当前输入确定的拼音字放在最前面
        if (!topBestCandidates.contains(pending.getWord())) {
            topBestCandidates.add(0, pending.getWord()!!)
            topBestCandidates = CollectionUtils.subList(topBestCandidates, 0, bestCandidatesTop).toMutableList()
        }

        // Note：以最新确定的输入候选字做为表情的关键字查询条件
        val emojiKeywords = inputList.getPinyinPhraseWordsFrom(pending)
        val topBestEmojis = dict.findTopBestEmojisMatchedPhrase(emojiKeywords, bestEmojisTop)
        topBestCandidates.addAll(topBestEmojis)

        if (topBestCandidates.isNotEmpty()) {
            val allCandidatesCount = allCandidates.size

            // 最佳候选字不再重复出现在普通候选字列表
            allCandidates.removeAll(topBestCandidates)

            // 若候选字列表总共只有一页，则合并最佳候选字，并确保最佳候选字在最前面位置
            if (allCandidatesCount <= pageSize) {
                allCandidates.addAll(0, topBestCandidates)

                allCandidates = reorder_TopBestCandidates_in_One_Page(
                    allCandidates, bestCandidatesTop, pageSize
                ).toMutableList()
            } else {
                topBestCandidates = reorder_TopBestCandidates_in_One_Page(
                    topBestCandidates, bestCandidatesTop, pageSize
                ).toMutableList()
                allCandidates.addAll(0, topBestCandidates)
            }
        }

        @Suppress("UNCHECKED_CAST")
        val stateData = PinyinCandidateChooseStateData(pending, allCandidates as List<InputWord>, pageSize)
        this.state = State(State.Type.InputCandidate_Choose_Doing, stateData)

        fire_InputCandidate_Choose_Doing(context)
    }

    /** 确认待输入的候选字。若存在下一个拼音输入，则自动切换到对该输入的候选字选择，否则，选中相邻的输入 */
    private fun confirm_InputList_Pending_InputCandidate(context: KeyboardContext) {
        val inputList = context.inputList!!

        val pending = inputList.getCharPending()
        pending.confirmWord()

        inputList.confirmPendingAndSelectNext()

        fire_InputCandidate_Choose_Done(context, pending)

        // 继续选择下一个拼音输入的候选字
        var selected = inputList.selectNextFirstMatched(java.util.function.Predicate { input -> CharInput.isPinyin(input) })
        val hasNextPinyin = selected != null

        if (hasNextPinyin) {
            val dict = context.dict!!.usePinyinDict()
            PinyinCandidateKeyboard.predict_NotConfirmed_Phrase_InputWords(dict, inputList, selected as CharInput, 1, false)
        } else {
            selected = inputList.getSelected()
        }

        if (!CharInput.isPinyin(selected)) {
            exit_Keyboard(context)
        } else {
            choose_InputList_Input(context, selected!!)
        }
    }

    /**
     * 在一页内重新排序最佳候选字和表情符号列表，
     * 确保表情符号和候选字各自独占特定区域，
     * 并填充 <code>null</code> 以占满一页
     */
    private fun reorder_TopBestCandidates_in_One_Page(
        candidates: List<InputWord?>, wordCount: Int, pageSize: Int
    ): List<InputWord?> {
        val results = ArrayList<InputWord?>(pageSize)

        var emojiCount = pageSize - wordCount
        val emojis = ArrayList<InputWord?>(emojiCount)
        candidates.forEach { candidate ->
            if (candidate is EmojiWord) {
                emojis.add(candidate)
            } else {
                results.add(candidate)
            }
        }

        CollectionUtils.fillToSize<InputWord?, MutableList<InputWord?>>(results, null, wordCount)

        // Note：在候选字不够一页时，最佳候选字会与剩余的候选字合并，
        // 故而可能会超过最佳候选字的显示数量，因此，需更新表情符号可填充数
        emojiCount = pageSize - results.size
        CollectionUtils.fillToSize<InputWord?, MutableList<InputWord?>>(emojis, null, emojiCount)

        results.addAll(emojis)

        return results
    }

    // ===================== End: 候选字选择 =====================

    // ====================== Start: 候选字的高级过滤 =========================

    private fun start_InputCandidate_Advance_Filtering(context: KeyboardContext) {
        val inputList = context.inputList!!
        val pending = inputList.getCharPending()

        val prevStateData: PinyinCandidateChooseStateData = this.state.data()
        val filter = prevStateData.getFilter()

        val keyTable = createKeyTable(context)
        val pageSize = keyTable.getAdvanceFilterKeysPageSize()

        val stateData = PinyinCandidateAdvanceFilterStateData(
            pending, prevStateData.getCandidates(), pageSize
        )
        stateData.updateFilter(filter)

        val state = State(State.Type.InputCandidate_Advance_Filter_Doing, stateData, this.state)
        change_State_To(context, state)

        fire_InputCandidate_Choose_Doing(context)
    }

    /** 高级过滤状态对 [CtrlKey] 的处理 */
    private fun on_InputCandidate_Advance_Filter_Doing_CtrlKey_Msg(context: KeyboardContext, msg: UserKeyMsg) {
        if (msg.type != UserKeyMsgType.SingleTap_Key) {
            return
        }

        val key: CtrlKey = context.key()
        val stateData: PinyinCandidateAdvanceFilterStateData = this.state.data()
        when (key.type) {
            CtrlKey.Type.Filter_PinyinCandidate_by_Spell,
            CtrlKey.Type.Filter_PinyinCandidate_by_Radical -> {
                play_SingleTick_InputAudio(context)
                show_InputChars_Input_Popup(context)

                update_InputCandidate_Advance_Filter(stateData, key)

                fire_InputCandidate_Choose_Doing(context)
            }
            CtrlKey.Type.Confirm_PinyinCandidate_Filter -> {
                play_SingleTick_InputAudio(context)

                val prevStateData: PinyinCandidateChooseStateData = this.state.previous!!.data()
                prevStateData.updateFilter(stateData.getFilter())

                exit_Keyboard(context)
            }
            else -> {}
        }
    }

    /** 更新高级过滤的过滤条件 */
    private fun update_InputCandidate_Advance_Filter(
        stateData: PinyinCandidateAdvanceFilterStateData, key: CtrlKey
    ) {
        val filter = stateData.getFilter()

        var resetPage = true
        when (key.type) {
            CtrlKey.Type.Filter_PinyinCandidate_by_Spell -> {
                filter.addSpellByKey(key)
            }
            CtrlKey.Type.Filter_PinyinCandidate_by_Radical -> {
                // Note: 部首条件的增减不会影响部首的分页结果，故而，不重置分页
                resetPage = false
                filter.addRadicalByKey(key)
            }
            else -> {}
        }

        stateData.updateFilter(filter, resetPage)
    }

    // ====================== End: 候选字的高级过滤 =========================

    override fun after_InputList_Selected_Deleted(context: KeyboardContext) {
        PinyinCandidateKeyboard.predict_NotConfirmed_Phrase_InputWords_with_Completions(
            context,
            null,
            Consumer { ctx -> fire_Input_Completion_Create_Done(ctx) }
        )
    }

    // ================================ Start: 共用静态接口 ==================================

    companion object {
        /** [输入短语预测][predict_NotConfirmed_Phrase_InputWords]并[构造输入补全][create_Phrase_InputWord_Completions] */
        @JvmStatic
        fun predict_NotConfirmed_Phrase_InputWords_with_Completions(
            context: KeyboardContext, beforeCompletions: Consumer<KeyboardContext>?,
            afterCompletions: Consumer<KeyboardContext>,
        ) {
            val inputList = context.inputList!!
            val pending = inputList.getCharPending()

            // TODO 需要更好的输入预测机制，当前的方案对预测输入并无很大帮助，仅用于做输入补全的功能测试
            // Note: top 参数大于 1 时，可启用输入补全
            val dict = context.dict!!.usePinyinDict()
            val bestPhrases = PinyinCandidateKeyboard.predict_NotConfirmed_Phrase_InputWords(
                dict, inputList, pending, 1, true
            )

            if (beforeCompletions != null) {
                beforeCompletions.accept(context)
            }

            PinyinCandidateKeyboard.create_Phrase_InputWord_Completions(
                inputList, bestPhrases, Runnable { afterCompletions.accept(context) }
            )
        }

        /**
         * 预测 <code>input</code> 所在拼音短语中 未确认输入 的字
         * <p/>
         * <code>input</code> 也将根据预测的短语结果而进行调整
         *
         * @return 返回应用最佳预测结果后的剩余（<code>top - 1</code>）的短语预测结果
         */
        @JvmStatic
        fun predict_NotConfirmed_Phrase_InputWords(
            dict: PinyinDict, inputList: InputList, currentInput: CharInput, top: Int, forInputting: Boolean
        ): List<List<InputWord>> {
            val inputs = inputList.getPinyinPhraseInputWhichContains(currentInput)
            var bestPhrases = dict.findTopBestMatchedPhrase(
                inputs, if (forInputting) null else currentInput, top
            )

            val bestPhrase = CollectionUtils.first(bestPhrases)
            if (bestPhrase == null) {
                return emptyList()
            }

            for (i in bestPhrase.indices) {
                val target = inputs[i]
                // 已确认的输入，则不做处理
                if (target.isWordConfirmed()) {
                    continue
                }

                val word = bestPhrase[i]
                // Note: 非拼音位置的输入，其拼音字为 null，不覆盖其 word
                if (word != null) {
                    target.setWord(word)
                }
            }

            bestPhrases = ArrayList(bestPhrases)
            bestPhrases.removeAt(0)
            return bestPhrases
        }

        /**
         * 确认 未确认输入 的候选字
         * <p/>
         * 在滑屏输入中实时调用
         */
        @JvmStatic
        fun determine_NotConfirmed_InputWord(dict: PinyinDict, input: CharInput) {
            val pinyinCharsId = dict.getPinyinCharsTree().getCharsId(input)

            var word: InputWord? = null
            if (pinyinCharsId != null
                && (!input.isWordConfirmed()
                    || !input.hasWord()
                    || (input.getWord() is PinyinWord
                        && !Objects.equals((input.getWord() as PinyinWord).spell!!.charsId, pinyinCharsId)))
            ) {
                word = dict.getFirstBestCandidate(pinyinCharsId)
            }

            input.setWord(word)
        }

        /**
         * 创建短语的输入补全
         * <p/>
         * 仅针对待输入确认后，光标位置依然在 [predict_NotConfirmed_Phrase_InputWords]
         * 所处理的[短语内][InputList.getPinyinPhraseInputWhichContains]
         */
        @JvmStatic
        fun create_Phrase_InputWord_Completions(
            inputList: InputList, bestPhrases: List<List<InputWord>>, fireCompletions: Runnable
        ) {
            if (bestPhrases.isEmpty() || !inputList.isGapSelected()) {
                return
            }

            val gap = inputList.getSelected()
            // 在短语预测后会确认待输入，因此，需以新的待输入重新查找其所在的输入短语
            val inputs = inputList.getPinyinPhraseInputWhichContains(gap)

            var first: Input? = CollectionUtils.first(inputs)
            var last: Input? = CollectionUtils.last(inputs)
            val firstIndex = inputList.getInputIndex(first)
            val lastIndex = inputList.getInputIndex(last)

            // 若光标在预测短语的首尾，则需更新输入短语的起止位置
            val gapIndex = inputList.getInputIndex(gap)
            if (gapIndex < firstIndex) {
                first = gap
            } else if (gapIndex > lastIndex) {
                last = gap
            }

            val completions = inputList.newPhraseWordCompletions(first!!, last!!)

            bestPhrases.forEach { phrase ->
                val completion = InputCompletion()
                for (i in phrase.indices) {
                    var target = inputs[i]
                    target = target.copy() as CharInput

                    val word = phrase[i]
                    if (word != null) {
                        target.setWord(word)
                    }

                    completion.inputs.add(target)
                }

                completions.add(completion)
            }

            fireCompletions.run()
        }
    }

    // ================================ End: 共用静态接口 ==================================
}