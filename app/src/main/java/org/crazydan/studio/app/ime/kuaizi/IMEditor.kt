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

package org.crazydan.studio.app.ime.kuaizi

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.Message
import org.crazydan.studio.app.ime.kuaizi.common.log.Logger
import org.crazydan.studio.app.ime.kuaizi.common.utils.CollectionUtils
import org.crazydan.studio.app.ime.kuaizi.common.utils.SystemUtils
import org.crazydan.studio.app.ime.kuaizi.common.widget.EditorAction
import org.crazydan.studio.app.ime.kuaizi.conf.Config
import org.crazydan.studio.app.ime.kuaizi.conf.ConfigChangeListener
import org.crazydan.studio.app.ime.kuaizi.conf.ConfigKey
import org.crazydan.studio.app.ime.kuaizi.core.BaseInputContext
import org.crazydan.studio.app.ime.kuaizi.core.Favoriteboard
import org.crazydan.studio.app.ime.kuaizi.core.FavoriteboardContext
import org.crazydan.studio.app.ime.kuaizi.core.InputFactory
import org.crazydan.studio.app.ime.kuaizi.core.InputList
import org.crazydan.studio.app.ime.kuaizi.core.Inputboard
import org.crazydan.studio.app.ime.kuaizi.core.InputboardContext
import org.crazydan.studio.app.ime.kuaizi.core.Key
import org.crazydan.studio.app.ime.kuaizi.core.KeyFactory
import org.crazydan.studio.app.ime.kuaizi.core.Keyboard
import org.crazydan.studio.app.ime.kuaizi.core.KeyboardContext
import org.crazydan.studio.app.ime.kuaizi.core.input.CharInput
import org.crazydan.studio.app.ime.kuaizi.core.input.InputWord
import org.crazydan.studio.app.ime.kuaizi.core.input.word.PinyinWord
import org.crazydan.studio.app.ime.kuaizi.core.key.CharKey
import org.crazydan.studio.app.ime.kuaizi.core.keyboard.EditorKeyboard
import org.crazydan.studio.app.ime.kuaizi.core.keyboard.EmojiKeyboard
import org.crazydan.studio.app.ime.kuaizi.core.keyboard.InputListCommitOptionKeyboard
import org.crazydan.studio.app.ime.kuaizi.core.keyboard.LatinKeyboard
import org.crazydan.studio.app.ime.kuaizi.core.keyboard.MathKeyboard
import org.crazydan.studio.app.ime.kuaizi.core.keyboard.NumberKeyboard
import org.crazydan.studio.app.ime.kuaizi.core.keyboard.PinyinCandidateKeyboard
import org.crazydan.studio.app.ime.kuaizi.core.keyboard.PinyinKeyboard
import org.crazydan.studio.app.ime.kuaizi.core.keyboard.SymbolKeyboard
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsg
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgListener
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgType
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserInputMsg
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserKeyMsg
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserKeyMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserMsgListener
import org.crazydan.studio.app.ime.kuaizi.core.msg.input.ConfigUpdateMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.input.EditorEditMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.input.InputClipMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.input.InputListCommitMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.input.KeyboardHandModeSwitchMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.input.KeyboardSwitchMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.input.KeyboardThemeSwitchMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.user.UserEditorActionSingleTapMsgData
import java.util.function.Consumer
import java.util.function.Function

/**
 * Input Method Editor (IME)
 * <p/>
 * 负责实现输入法的核心逻辑，由[键盘][Keyboard]和[输入面板][Inputboard]组成
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2024-12-03
 */
class IMEditor internal constructor(
    private var config: Config.Mutable?,
    private var dict: IMEditorDict?,
) : InputMsgListener, UserMsgListener, ConfigChangeListener {
    protected val log: Logger = Logger.getLogger(javaClass)

    /** 是否正在开启 [IMEditorDict] */
    private var dictOpening: Boolean = false

    private var task: TaskHandler? = TaskHandler(this)

    private var inputList: InputList? = InputList()

    private var keyboard: Keyboard? = null
    private var favoriteboard: Favoriteboard? = null
    private var inputboard: Inputboard? = Inputboard()

    /** 切换前的主键盘类型 */
    private var prevMasterKeyboardType: Keyboard.Type? = null

    private var listener: InputMsgListener? = null

    /** 获取键盘类型 */
    fun getKeyboardType(): Keyboard.Type? {
        return this.keyboard?.getType()
    }

    // =============================== Start: 生命周期 ===================================

    /**
     * 启动 [IMEditor]
     *
     * @param keyboardType
     *         待使用的键盘类型
     */
    fun start(context: Context, keyboardType: Keyboard.Type, resetInputting: Boolean) {
        this.dictOpening = true
        // Note: 字典库是异步开启的，不会阻塞键盘视图的渲染，故而，无需显示提示信息
        this.dict!!.open(context).thenRun { this.dictOpening = false }

        if (this.favoriteboard == null) {
            val clipboard = SystemUtils.getClipboard(context)
            this.favoriteboard = Favoriteboard(clipboard!!)
        }

        // 先切换键盘
        switchKeyboardTo(keyboardType)

        // 再重置输入面板
        if (resetInputting) {
            withInputboardContext { ctx -> this.inputboard!!.reset(ctx) }
        } else {
            withInputboardContext { ctx -> this.inputboard!!.start(ctx) }
        }

        fire_InputMsg(InputMsgType.Keyboard_Start_Done)

        // 启动异步任务
        this.task!!.start()
    }

    /** 关闭 [IMEditor]，仅隐藏面板，但输入状态保持不变 */
    fun close() {
        withFavoriteboardContext { ctx -> this.favoriteboard!!.close(ctx) }

        fire_InputMsg(InputMsgType.Keyboard_Close_Done)
    }

    /** 退出 [IMEditor] */
    fun exit() {
        if (this.favoriteboard != null) {
            withFavoriteboardContext { ctx -> this.favoriteboard!!.close(ctx) }
        }

        // Note: 不重置输入列表，以避免误操作导致输入被清空
        //withInputboardContext(this.inputboard::reset);

        // 重置键盘
        if (this.keyboard != null) {
            withKeyboardContext { ctx -> this.keyboard!!.reset(ctx) }
        }

        fire_InputMsg(InputMsgType.Keyboard_Exit_Done)
    }

    /** 销毁 [IMEditor]，即，关闭并回收资源 */
    fun destroy() {
        this.task!!.stop()
        this.task = null

        // 确保拼音字典库能够被开启方及时关闭
        if (this.keyboard != null) { // 已调用 #start 方法
            this.dict!!.close()
        }

        if (this.favoriteboard != null) {
            withFavoriteboardContext { ctx -> this.favoriteboard!!.close(ctx) }
            this.favoriteboard = null
        }

        this.dict = null
        this.config = null

        this.inputList = null

        this.keyboard = null
        this.inputboard = null
        this.prevMasterKeyboardType = null

        this.listener = null
    }

    /** [start] 的异步后处理，避免阻塞主视图的布局更新 */
    private fun afterStart() {
        withFavoriteboardContext { ctx -> this.favoriteboard!!.start(ctx) }
    }

    // =============================== End: 生命周期 ===================================

    // =============================== Start: 消息处理 ===================================

    fun setListener(listener: InputMsgListener?) {
        this.listener = listener
    }

    // --------------------------------------

    /** 响应 [Config] 变更消息 */
    override fun onChanged(key: ConfigKey, oldValue: Any?, newValue: Any?) {
        withInputboardContext { ctx -> this.inputboard!!.start(ctx) }

        when (key) {
            ConfigKey.hand_mode -> {
                // 若更改系统的左右手模式，则以系统的为准
                val mode = newValue as Keyboard.HandMode?
                val data = KeyboardHandModeSwitchMsgData(mode)

                on_Keyboard_HandMode_Switch_Doing_Msg(data)
            }
            ConfigKey.theme -> {
                val theme = newValue as Keyboard.Theme?
                val data = KeyboardThemeSwitchMsgData(theme)

                fire_InputMsg(InputMsgType.Keyboard_Theme_Switch_Done, data)
            }
            else -> {
                val data = ConfigUpdateMsgData(key, oldValue, newValue)
                fire_InputMsg(InputMsgType.Config_Update_Done, data)
            }
        }
    }

    // --------------------------------------

    /** 响应视图的 [UserKeyMsg] 消息：向下传递消息给 [Keyboard] */
    override fun onMsg(msg: UserKeyMsg) {
        // 字典还在开启中，不响应用户消息
        if (this.dictOpening) {
            return
        }

        val key: Key? = msg.data<UserKeyMsgData>().key
        val context = createKeyboardContext(key)
        this.keyboard!!.onMsg(context, msg)
    }

    /** 响应视图的 [UserInputMsg] 消息：向下传递消息给 [InputList] */
    override fun onMsg(msg: UserInputMsg) {
        // 字典还在开启中，不响应用户消息
        if (this.dictOpening) {
            return
        }

        this.log.beginTreeLog("Handle %s") { arrayOf<Any?>(msg.javaClass) }
            .debug("Message Type: %s") { arrayOf<Any?>(msg.type) }
            .debug("Message Data: %s") { arrayOf<Any?>(msg.data<org.crazydan.studio.app.ime.kuaizi.core.msg.UserInputMsgData>()) }

        when (msg.type) {
            // 直接处理不需要转发的消息
            org.crazydan.studio.app.ime.kuaizi.core.msg.UserInputMsgType.SingleTap_Btn_Close_Keyboard -> {
                fire_InputMsg(InputMsgType.Keyboard_Close_Doing)
            }
            org.crazydan.studio.app.ime.kuaizi.core.msg.UserInputMsgType.SingleTap_Btn_Editor_Action -> {
                val data: UserEditorActionSingleTapMsgData = msg.data()
                val msgData: InputMsgData = EditorEditMsgData(data.action)

                onMsg(InputMsg.build { b -> b.type(InputMsgType.Editor_Edit_Doing).data(msgData) })
            }
            else -> {
                this.log.beginTreeLog("Dispatch %s to %s") {
                    arrayOf<Any?>(msg.javaClass, this.inputboard!!.javaClass)
                }

                withInputboardContext { ctx -> this.inputboard!!.onMsg(ctx, msg) }

                this.log.endTreeLog()
                /////////////////////////////////////////////////////////////////
                this.log.beginTreeLog("Dispatch %s to %s") {
                    arrayOf<Any?>(msg.javaClass, this.favoriteboard!!.javaClass)
                }

                withFavoriteboardContext { ctx -> this.favoriteboard!!.onMsg(ctx, msg) }

                this.log.endTreeLog()
            }
        }

        this.log.endTreeLog()
    }

    // --------------------------------------

    /** 响应键盘的 [InputMsg] 消息：从键盘向上传递给外部监听者 */
    override fun onMsg(msg: InputMsg) {
        // Note: 涉及消息的嵌套处理，可能会发生键盘切换，因此，不能定义 keyboard 的本地变量

        this.log.beginTreeLog("Handle %s") { arrayOf<Any?>(msg.javaClass) }
            .debug("Message Type: %s") { arrayOf<Any?>(msg.type) }
            .debug("Message Data: %s") { arrayOf<Any?>(msg.data<InputMsgData>()) }

        on_InputClip_Related_Msg(msg)

        when (msg.type) {
            InputMsgType.Keyboard_Switch_Doing -> {
                on_Keyboard_Switch_Doing_Msg(msg.data())
                // Note: 在键盘切换过程中，不向上转发消息

                this.log.warn("Do not dispatch message %s") { arrayOf<Any?>(msg.type) }.endTreeLog()
                return
            }
            InputMsgType.Keyboard_HandMode_Switch_Doing -> {
                on_Keyboard_HandMode_Switch_Doing_Msg(msg.data())

                this.log.warn("Do not dispatch message %s") { arrayOf<Any?>(msg.type) }.endTreeLog()
                return
            }
            // 向键盘派发 InputList 的消息
            InputMsgType.Input_Choose_Doing,
            InputMsgType.InputList_Clean_Done,
            InputMsgType.InputList_Cleaned_Cancel_Done -> {
                this.log.beginTreeLog("Dispatch %s to %s") {
                    arrayOf<Any?>(msg.javaClass, this.keyboard!!.javaClass)
                }

                withKeyboardContext { context -> this.keyboard!!.onMsg(context, msg) }

                this.log.endTreeLog()
            }
            InputMsgType.InputList_PairSymbol_Commit_Doing -> {
                // 对于单独的配对符号提交，不保存已提交
                withInputboardContext { ctx -> this.inputboard!!.reset(ctx) }
            }
            InputMsgType.InputList_Commit_Doing -> {
                val data: InputListCommitMsgData = msg.data()
                withInputboardContext { ctx -> this.inputboard!!.storeCommitted(ctx, data.canBeRevoked) }
            }
            InputMsgType.InputList_Committed_Revoke_Doing -> {
                withInputboardContext { ctx -> this.inputboard!!.restoreCommitted(ctx) }
            }
            InputMsgType.Editor_Edit_Doing -> {
                val data: EditorEditMsgData = msg.data()

                // 对编辑内容会造成修改的操作，需要清除 已提交 的恢复数据
                if (data.action != null && EditorAction.hasEditorEffect(data.action!!)) {
                    this.inputboard!!.clearCommitted()
                }
            }
            InputMsgType.Input_Pending_Drop_Done,
            InputMsgType.InputChars_Input_Doing,
            InputMsgType.InputChars_Input_Done,
            InputMsgType.InputCandidate_Choose_Done -> {
                // 若产生新的输入，则需要清除 已删除/已提交 的恢复数据
                if (!this.inputList!!.isEmpty()) {
                    this.log.debug("Clear %s's committed/cleaned for message %s") {
                        arrayOf<Any?>(this.inputboard!!.javaClass, msg.type)
                    }

                    this.inputboard!!.clearCommitted()
                    this.inputboard!!.clearCleaned()
                }
            }
            else -> {
                this.log.warn("Ignore message %s") { arrayOf<Any?>(msg.type) }
            }
        }
        this.log.endTreeLog()

        fire_InputMsg(msg.type, msg.data())
    }

    /** 发送 [InputMsg] 消息：附带空的消息数据 */
    private fun fire_InputMsg(type: InputMsgType) {
        fire_InputMsg(type, InputMsgData())
    }

    /** 发送 [InputMsg] 消息 */
    private fun fire_InputMsg(type: InputMsgType, data: InputMsgData) {
        val keyFactory = createKeyFactory()
        val inputFactory = createInputFactory()
        val inputQuickList = getInputQuickList()

        val msg = InputMsg.build { b ->
            b.type(type)
                .data(data)
                .keyFactory(keyFactory)
                .inputFactory(inputFactory)
                .inputQuickList(inputQuickList)
                .inputList(this.inputList!!, this.inputboard!!.canRestoreCleaned())
        }

        this.log.beginTreeLog("Dispatch %s to %s") {
            arrayOf<Any?>(msg.javaClass, this.listener!!.javaClass)
        }

        this.listener!!.onMsg(msg)

        this.log.endTreeLog()
    }

    /** 处理 [Keyboard_Switch_Doing][InputMsgType.Keyboard_Switch_Doing] 消息 */
    private fun on_Keyboard_Switch_Doing_Msg(data: KeyboardSwitchMsgData) {
        val newType: Keyboard.Type = data.type ?: this.prevMasterKeyboardType!!
        assert(newType != null)

        val prevMaster = this.keyboard != null && this.keyboard!!.isMaster()
        val prevType = switchKeyboardTo(newType)
        if (prevMaster) {
            this.prevMasterKeyboardType = prevType
        }

        fire_InputMsg(InputMsgType.Keyboard_Switch_Done, KeyboardSwitchMsgData(data.key, newType))
    }

    /** 处理 [Keyboard_HandMode_Switch_Doing][InputMsgType.Keyboard_HandMode_Switch_Doing] 消息 */
    private fun on_Keyboard_HandMode_Switch_Doing_Msg(data: KeyboardHandModeSwitchMsgData) {
        val mode = data.mode
        this.config!!.set(ConfigKey.hand_mode, mode)

        fire_InputMsg(InputMsgType.Keyboard_HandMode_Switch_Done, data)
    }

    /** 处理与剪贴数据相关的消息 */
    private fun on_InputClip_Related_Msg(msg: InputMsg) {
        if (this.config!!.bool(ConfigKey.disable_input_clip_popup_tips) == true) {
            return
        }

        when (msg.type) {
            InputMsgType.InputClip_Apply_Done -> {
                val data: InputClipMsgData = msg.data()
                // Note: 在该消息发送前，剪贴数据已被废弃，故而，这里无需再做处理
                disableClips(data.clip!!.code)
            }
            InputMsgType.InputList_Commit_Doing -> {
                val data: InputListCommitMsgData = msg.data()
                // 仅换行和空格的输入不影响剪贴数据的处理
                if ("\n".contentEquals(data.text) || " ".contentEquals(data.text)) {
                    return
                }
                // 仅非替换且可撤回的输入才可被收藏
                if (data.canBeRevoked && CollectionUtils.isEmpty(data.replacements)) {
                    // TODO 在输入提交后提示可收藏会遮挡对目标编辑器的操作，故而，暂时不做支持
                    //asyncSaveTextToFavorite(data.text);
                }
            }
            InputMsgType.InputList_PairSymbol_Commit_Doing,
            InputMsgType.InputChars_Input_Doing -> {
                // 若正在输入，则废弃 #start 时读取的剪贴数据
                discardClips()
            }
            InputMsgType.Editor_Edit_Doing -> {
                val data: EditorEditMsgData = msg.data()
                // 剪贴板内容发生变化时，需废弃 #start 时读取的剪贴数据
                if (data.action != null && EditorAction.hasClipEffect(data.action!!)) {
                    discardClips()
                }
            }
            else -> {}
        }
    }

    // =============================== End: 消息处理 ===================================

    /**
     * 切换到指定类型的键盘
     *
     * @return 切换前的键盘类型，若为 null，则表示为首次创建键盘，或者，未发生键盘切换
     */
    private fun switchKeyboardTo(newType: Keyboard.Type): Keyboard.Type? {
        val current = this.keyboard
        val currentType = getKeyboardType()

        var targetType = newType

        // 保持键盘不变，仅需重置键盘即可
        if (currentType != null
            && (currentType == targetType
                || targetType == Keyboard.Type.Keep_Current)
        ) {
            withKeyboardContext { ctx -> current!!.reset(ctx) }

            return null
        }

        when (targetType) {
            // 首次切换到本输入法时的情况
            Keyboard.Type.Keep_Current,
            // 切换本输入法到不同的系统键盘时的情况
            Keyboard.Type.By_ImeSubtype -> {
                // Note: ImeService 将在每次 start 本键盘时更新该项配置
                val imeSubtype: IMESubtype? = this.config!!.get(ConfigKey.ime_subtype)

                targetType = if (imeSubtype == IMESubtype.latin) {
                    Keyboard.Type.Latin
                } else {
                    Keyboard.Type.Pinyin
                }
            }
            else -> {}
        }

        // 确保前序键盘完成退出清理工作
        // Note: 若切换到输入列表提交选项键盘，则保持前序键盘的输入状态不变，
        // 从而确保退出该键盘后，依然能够回到切换前的状态
        if (current != null && targetType != Keyboard.Type.InputList_Commit_Option) {
            withKeyboardContext { ctx -> current.stop(ctx) }
        }
        this.config!!.set(ConfigKey.prev_keyboard_type, currentType)

        // Note: 对特定的键盘需冻结输入列表，以避免打断当前的键盘操作
        val frozen = CollectionUtils.contains(
            arrayOf(Keyboard.Type.Editor, Keyboard.Type.InputList_Commit_Option), targetType
        )
        this.inputList!!.freeze(frozen)

        this.keyboard = createKeyboard(targetType)
        withKeyboardContext { ctx -> this.keyboard!!.start(ctx) }

        return currentType
    }

    private fun createKeyboard(type: Keyboard.Type): Keyboard {
        return when (type) {
            Keyboard.Type.Number -> NumberKeyboard()
            Keyboard.Type.Editor -> EditorKeyboard()
            Keyboard.Type.InputList_Commit_Option -> InputListCommitOptionKeyboard()
            Keyboard.Type.Math -> MathKeyboard()
            Keyboard.Type.Symbol -> SymbolKeyboard()
            Keyboard.Type.Latin -> LatinKeyboard()
            Keyboard.Type.Emoji -> EmojiKeyboard()
            Keyboard.Type.Pinyin_Candidate -> PinyinCandidateKeyboard()
            else -> PinyinKeyboard()
        }
    }

    protected fun withKeyboardContext(c: Consumer<KeyboardContext>) {
        withKeyboardContext(Function { context ->
            c.accept(context)
            null
        })
    }

    fun <T> withKeyboardContext(c: Function<KeyboardContext, T>): T {
        val context = createKeyboardContext(null)
        return c.apply(context)
    }

    private fun createKeyboardContext(key: Key?): KeyboardContext {
        return KeyboardContext.build { b ->
            withInputContextBuilder(b.config(this.config!!, this.inputboard!!).key(key))
        }
    }

    protected fun withInputboardContext(c: Consumer<InputboardContext>) {
        val context = createInputboardContext()
        c.accept(context)
    }

    private fun createInputboardContext(): InputboardContext {
        return InputboardContext.build { b -> withInputContextBuilder(b.config(this.config!!)) }
    }

    /** 创建 [KeyFactory] 以使其携带[无动画][KeyFactory.NoAnimation]和[左手模式][KeyFactory.LeftHandMode]信息 */
    private fun createKeyFactory(): KeyFactory? {
        var factory: KeyFactory? =
            if (this.keyboard != null) this.keyboard!!.buildKeyFactory(createKeyboardContext(null)) else null

        val leftHandMode = this.config!!.get<Keyboard.HandMode>(ConfigKey.hand_mode) == Keyboard.HandMode.left
        if (!leftHandMode || factory == null) {
            return factory
        }

        if (factory is KeyFactory.NoAnimation) {
            return object : KeyFactory.LeftHandMode_NoAnimation {
                override fun getKeys(): Array<Array<Key?>> {
                    return factory!!.getKeys()
                }
            }
        } else {
            return object : KeyFactory.LeftHandMode {
                override fun getKeys(): Array<Array<Key?>> {
                    return factory!!.getKeys()
                }
            }
        }
    }

    /** 创建 [InputFactory] */
    private fun createInputFactory(): InputFactory {
        val context = createInputboardContext()
        return this.inputboard!!.buildInputFactory(context)
    }

    private fun withInputContextBuilder(builder: BaseInputContext.Builder<*, *>) {
        builder.dict(this.dict).inputList(this.inputList).listener(this)
    }

    private fun getInputQuickList(): List<*>? {
        if (this.inputList!!.verifyCompletions()) {
            return this.inputList!!.getCompletionViewDataList()
        } else if (this.config!!.bool(ConfigKey.disable_input_clip_popup_tips) != true
            && this.favoriteboard!!.verifyClips()
        ) {
            return this.favoriteboard!!.getClips()
        }
        return null
    }

    protected fun withFavoriteboardContext(c: Consumer<FavoriteboardContext>) {
        val usedClipCode: String? = this.config!!.get(ConfigKey.used_input_clip_code)
        val clipsDisabled = this.config!!.bool(ConfigKey.disable_input_clip_popup_tips) == true

        val context = FavoriteboardContext.build { b ->
            withInputContextBuilder(b.usedClipCode(usedClipCode).clipsDisabled(clipsDisabled))
        }
        c.accept(context)
    }

    private fun disableClips(clipCode: String?) {
        this.config!!.set(ConfigKey.used_input_clip_code, clipCode)
    }

    /** 废弃剪贴数据，且重新激活输入法也不再提示 */
    private fun discardClips() {
        if (this.config!!.bool(ConfigKey.disable_input_clip_popup_tips) == true
            || !this.favoriteboard!!.verifyClips()
        ) {
            return
        }

        val clipCode = this.favoriteboard!!.discardClips()
        disableClips(clipCode)

        fire_InputMsg(InputMsgType.InputClip_Discard_Done)
    }

    private fun asyncSaveTextToFavorite(text: CharSequence) {
        this.task!!.removeMessages(TaskHandler.MSG_FAVORITE_TEXT)

        val msg = Message.obtain()
        msg.what = TaskHandler.MSG_FAVORITE_TEXT
        msg.obj = text

        this.task!!.sendMessage(msg)
    }

    private fun saveTextToFavorite(text: CharSequence) {
        withFavoriteboardContext { context -> this.favoriteboard!!.trySave(context, text.toString()) }
    }

    // =============================== Start: 自动化，用于模拟输入等 ===================================

    fun getConfig(): Config {
        return this.config!!.immutable()
    }

    /** 更改最后一个输入的候选字 */
    fun changeLastInputWord(word: InputWord) {
        val input = this.inputList!!.getLastCharInput()!!
        input.setWord(word)
        input.confirmWord()
    }

    /**
     * 向输入列表做预备输入
     *
     * @param tuples
     *         其元素为 <code>["chars", "word value", "word spell"]</code> 三元数组
     */
    fun prepareInputs(tuples: List<Array<String>>) {
        withInputboardContext { ctx -> this.inputboard!!.reset(ctx) }

        for (i in tuples.indices) {
            val tuple = tuples[i]
            val chars = tuple[0]
            val wordValue = tuple[1]
            val wordSpell = tuple[2]

            this.inputList!!.selectLast()

            val key = CharKey.build { b -> b.type(CharKey.Type.Alphabet).value(chars) }
            val pending = this.inputList!!.newCharPending()
            pending.appendKey(key)

            val wordId = 100 + i
            val word = PinyinWord.build { b -> b.id(wordId).value(wordValue).spell(wordSpell) }
            pending.setWord(word)

            this.inputList!!.confirmPending()
        }
    }

    // =============================== End: 自动化，用于模拟输入等 ===================================

    private class TaskHandler(private val editor: IMEditor) : Handler(Looper.getMainLooper()) {

        fun start() {
            stop()
            sendEmptyMessage(MSG_START)
        }

        fun stop() {
            removeMessages(MSG_START)
            removeMessages(MSG_FAVORITE_TEXT)
        }

        override fun handleMessage(msg: Message) {
            when (msg.what) {
                MSG_START -> {
                    this.editor.afterStart()
                }
                MSG_FAVORITE_TEXT -> {
                    val text = msg.obj as CharSequence
                    this.editor.saveTextToFavorite(text)
                }
            }
        }

        companion object {
            const val MSG_START = 0
            const val MSG_FAVORITE_TEXT = 2
        }
    }

    companion object {
        /** 创建 [IMEditor] */
        @JvmStatic
        fun create(config: Config.Mutable): IMEditor {
            val dict = IMEditorDict.instance()

            return IMEditor(config, dict)
        }
    }
}