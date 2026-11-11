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

import org.crazydan.studio.app.ime.kuaizi.common.log.Logger
import org.crazydan.studio.app.ime.kuaizi.core.input.InputViewData
import org.crazydan.studio.app.ime.kuaizi.core.input.MathExprInput
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgType
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserInputMsgType
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserInputMsg
import org.crazydan.studio.app.ime.kuaizi.core.msg.user.UserInputCompletionMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.user.UserInputListInputMsgData
import java.util.function.Supplier

/**
 * 输入面板
 * <p/>
 * 负责处理与 [Input] 相关的 [UserInputMsg] 消息
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2025-01-04
 */
class Inputboard {
    protected val log: Logger = Logger.getLogger(javaClass)

    private var stage: Stage

    init {
        this.stage = Stage.none()
    }

    /** 构建 [InputFactory] */
    fun buildInputFactory(context: InputboardContext): InputFactory {
        val inputList = context.inputList!!
        val inputOption = inputList.getInputOption()

        return InputFactory { InputViewData.build(inputList, inputOption) }
    }

    // =============================== Start: 消息处理 ===================================

    /** 响应来自上层派发的 [UserInputMsg] 消息 */
    fun onMsg(context: InputboardContext, msg: UserInputMsg) {
        val inputList = context.inputList!!
        if (inputList.isFrozen()) {
            this.log.warn("InputList is frozen, ignore message %s") { arrayOf<Any?>(msg.type) }
            return
        }

        when (msg.type) {
            UserInputMsgType.SingleTap_Input -> {
                val data: UserInputListInputMsgData = msg.data()

                var input: Input?
                if (data.positionInParent < 0) {
                    input = getInputAt(inputList, data.position)
                }
                // 处理输入列表被嵌套的情况
                else {
                    input = getInputAt(inputList, data.positionInParent)

                    if (input is MathExprInput) {
                        val subInputList = (input as MathExprInput).getInputList()
                        input = getInputAt(subInputList, data.position)
                    }
                }

                // Note: 在算术输入嵌套时，点击算术输入列表中的输入会先触发上层视图的选择消息，
                // 再触发算术输入列表视图中的选择消息，故而，可以保证算术输入列表先被整体选中，
                // 再选中算术输入列表内的输入
                fire_InputMsg(context, InputMsgType.Input_Choose_Doing, input)
            }
            UserInputMsgType.SingleTap_InputCompletion -> {
                val data: UserInputCompletionMsgData = msg.data()

                inputList.applyCompletion(data.position)

                fire_InputMsg(context, InputMsgType.InputCompletion_Apply_Done, null)
            }
            UserInputMsgType.SingleTap_Btn_Clean_InputList -> {
                storeCleaned(context, true)

                fire_InputMsg(context, InputMsgType.InputList_Clean_Done, null)
            }
            UserInputMsgType.SingleTap_Btn_Cancel_Clean_InputList -> {
                restoreCleaned(context)

                val input = inputList.getSelected()
                fire_InputMsg(context, InputMsgType.InputList_Cleaned_Cancel_Done, input)
            }
            else -> {
                this.log.warn("Ignore message %s") { arrayOf<Any?>(msg.type) }
            }
        }
    }

    /** 发送 [InputMsg] 消息 */
    private fun fire_InputMsg(context: InputboardContext, type: InputMsgType, input: Input?) {
        context.fireInputMsg(type, input)
    }

    private fun getInputAt(inputList: InputList, position: Int): Input? {
        if (position == UserInputListInputMsgData.POSITION_END_IN_INPUT_LIST) {
            return inputList.getLastInput()
        } else if (position >= UserInputListInputMsgData.POSITION_START_IN_INPUT_LIST) {
            // 若当前的选中输入在开始位置，则表示当前为 Gap 输入，
            // 需要先确认当前待输入后，再选中开始位置
            if (inputList.getSelectedIndex() == UserInputListInputMsgData.POSITION_START_IN_INPUT_LIST) {
                inputList.confirmPending()
            }

            return inputList.getInput(position)
        }

        if (inputList.isGapSelected()) {
            val gapIndex = inputList.getSelectedIndex()
            // Note: 必须确认待输入后，才会在当前输入的左右两侧补充上 Gap
            inputList.confirmPending()

            if (position == UserInputListInputMsgData.POSITION_LEFT_IN_GAP_INPUT_PENDING) {
                return inputList.getInput(gapIndex)
            } else if (position == UserInputListInputMsgData.POSITION_RIGHT_IN_GAP_INPUT_PENDING) {
                return inputList.getInput(gapIndex + 2)
            }
        }
        return null
    }

    // =============================== End: 消息处理 ===================================

    // =============================== Start: 生命周期 ===================================

    fun start(context: InputboardContext) {
        val inputList = context.inputList!!
        val inputOption = context.createInputOption()

        inputList.setInputOption(inputOption)
    }

    /** 重置：[重置][InputList.reset] [InputList]，并清空 [stage] */
    fun reset(context: InputboardContext) {
        storeCleaned(context, false)
    }

    /** 是否可恢复 已提交 */
    fun canRestoreCommitted(): Boolean {
        return this.stage.type == Stage.Type.committed
    }

    /** 保存 已提交：[InputboardContext.inputList] 将会被[重置][InputList.reset] */
    fun storeCommitted(context: InputboardContext, canBeRestored: Boolean) {
        resetWithStage(context, if (canBeRestored) Stage.Type.committed else Stage.Type.none)

        // 提交输入后，需清空只读数据构建器的缓存，以降低内存占用
        InputViewData.clearCachedBuilds()
    }

    /** 恢复 已提交 */
    fun restoreCommitted(context: InputboardContext) {
        if (canRestoreCommitted()) {
            this.stage = Stage.restore(context.inputList!!, this.stage)
        }
    }

    /** 清除 已提交 */
    fun clearCommitted() {
        if (canRestoreCommitted()) {
            this.stage = Stage.none()
        }
    }

    /** 是否可恢复 已清空 */
    fun canRestoreCleaned(): Boolean {
        return this.stage.type == Stage.Type.cleaned
    }

    /** 保存 已清空：[InputboardContext.inputList] 将会被[重置][InputList.reset] */
    fun storeCleaned(context: InputboardContext, canBeRestored: Boolean) {
        resetWithStage(context, if (canBeRestored) Stage.Type.cleaned else Stage.Type.none)

        // 清空输入后，需清空只读数据构建器的缓存，以降低内存占用
        InputViewData.clearCachedBuilds()
    }

    /** 恢复 已清空 */
    fun restoreCleaned(context: InputboardContext) {
        if (canRestoreCleaned()) {
            this.stage = Stage.restore(context.inputList!!, this.stage)
        }
    }

    /** 清除 已清空 */
    fun clearCleaned() {
        if (canRestoreCleaned()) {
            this.stage = Stage.none()
        }
    }

    /** 暂存 [InputList]，并对其进行[重置][InputList.reset] */
    private fun resetWithStage(context: InputboardContext, stageType: Stage.Type) {
        val inputList = context.inputList!!
        if (inputList.isFrozen()) {
            return
        }

        // Note: 在 Staged 中暂存 InputList 的副本
        this.stage = Stage.create(stageType, Supplier { inputList.copy() })

        inputList.reset()

        start(context)
    }

    // =============================== End: 生命周期 ===================================

    /** 用于支持撤销对输入列表的清空和提交 */
    class Stage(
        @JvmField val type: Type,
        private val inputList: InputList?,
    ) {
        enum class Type {
            /** 不暂存数据 */
            none,
            /** 暂存已清空数据 */
            cleaned,
            /** 暂存已提交数据 */
            committed,
        }

        companion object {
            /** 创建 [Type.none] 类型的 [Stage]，即，不存储任何 [InputList] 数据 */
            @JvmStatic
            fun none(): Stage {
                return Stage(Type.none, null)
            }

            /** 创建指定 [Type] 的 [Stage] */
            @JvmStatic
            fun create(type: Type, s: Supplier<InputList>): Stage {
                return when (type) {
                    Type.none -> {
                        none()
                    }
                    else -> {
                        val inputList = s.get()
                        // 为空的输入列表的无需暂存
                        if (inputList.isEmpty()) none() else Stage(type, inputList)
                    }
                }
            }

            /** 还原 [Stage] 中的数据到指定的 [InputList]，并返回 [none] */
            @JvmStatic
            fun restore(inputList: InputList, stage: Stage): Stage {
                if (stage.type != Type.none) {
                    inputList.replaceBy(stage.inputList!!)
                }

                return none()
            }
        }
    }
}