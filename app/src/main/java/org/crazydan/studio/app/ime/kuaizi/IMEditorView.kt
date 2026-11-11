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
import android.util.AttributeSet
import android.view.View
import android.view.animation.Animation
import android.view.animation.AnimationUtils
import androidx.annotation.NonNull
import androidx.annotation.Nullable
import org.crazydan.studio.app.ime.kuaizi.common.utils.ObjectUtils
import org.crazydan.studio.app.ime.kuaizi.common.utils.ThemeUtils
import org.crazydan.studio.app.ime.kuaizi.common.utils.ViewUtils
import org.crazydan.studio.app.ime.kuaizi.common.widget.AudioPlayer
import org.crazydan.studio.app.ime.kuaizi.common.widget.ViewClosable
import org.crazydan.studio.app.ime.kuaizi.conf.ConfigKey
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsg
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgType
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgListener
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserInputMsg
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserInputMsgType
import org.crazydan.studio.app.ime.kuaizi.core.msg.input.ConfigUpdateMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.input.InputAudioPlayMsgData
import org.crazydan.studio.app.ime.kuaizi.ui.view.BaseThemedView
import org.crazydan.studio.app.ime.kuaizi.ui.view.CandidatesView
import org.crazydan.studio.app.ime.kuaizi.ui.view.FavoriteboardView
import org.crazydan.studio.app.ime.kuaizi.ui.view.MainboardView
import org.crazydan.studio.app.ime.kuaizi.ui.view.xpad.XPadView
import java.util.HashMap

/**
 * [IMEditor] 的视图
 * <p/>
 * 由 [MainboardView]、[FavoriteboardView] 等组成
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2025-03-13
 */
open class IMEditorView(
    @NonNull context: Context,
    @Nullable attrs: AttributeSet?,
) : BaseThemedView(context, attrs, R.layout.ime_root_view, false) {

    private enum class BoardType {
        main,
        favorite,
    }

    private val asyncInputMsgHandler: Handler
    private val audioPlayer: AudioPlayer

    /** Note: 在子类中，可能不存在输入候选视图 */
    private var candidatesView: CandidatesView? = null
    private var enterAnim: Animation? = null

    private var activeBoard: BoardType = BoardType.main
    private var boards: MutableMap<BoardType, View>? = null

    init {
        this.audioPlayer = AudioPlayer()
        this.audioPlayer.load(
            context,
            R.raw.tick_single,
            R.raw.tick_double,
            R.raw.page_flip,
            R.raw.tick_clock,
            R.raw.tick_ping
        )

        this.asyncInputMsgHandler = object : Handler(Looper.getMainLooper()) {
            override fun handleMessage(@NonNull msg: Message) {
                handleMsgInMainLooper(msg.obj as InputMsg)
            }
        }
    }

    fun getXPadView(): XPadView? {
        val mainboard: MainboardView = getBoard(BoardType.main)
        return mainboard.getXPadView()
    }

    fun close() {
        ObjectUtils.invokeWhenNonNull(this.candidatesView) { v -> v.close() }

        ObjectUtils.invokeWhenNonNull(this.boards) { boards ->
            boards.values.forEach { b ->
                if (b is ViewClosable) {
                    (b as ViewClosable).close()
                }
            }
        }
    }

    // =============================== Start: 视图更新 ===================================

    override fun doLayout() {
        ObjectUtils.invokeWhenNonNull(this.candidatesView) { v -> v.destroy() }

        super.doLayout()

        // //////////////////////////////////////////////////////////
        this.candidatesView = initCandidatesView()

        // Note: 取当前视图主题的配置数据，需通过在主题上下文中布局的视图
        val context = findViewById<View>(R.id.root).context
        val enterAnimResId = ThemeUtils.getResourceByAttrId(context, R.attr.anim_fade_in)
        this.enterAnim = AnimationUtils.loadAnimation(context, enterAnimResId)

        val mainboardView = findViewById<MainboardView>(R.id.mainboard)
        mainboardView.setConfig(this.config!!)
        mainboardView.setListener(this)

        val favoriteboardView = findViewById<FavoriteboardView>(R.id.favoriteboard)
        favoriteboardView.setConfig(this.config!!)
        favoriteboardView.setListener(this)

        // <<<<<<<<<<<< 面板管理
        this.boards = HashMap<BoardType, View>().apply {
            put(BoardType.main, mainboardView)
            put(BoardType.favorite, favoriteboardView)
        }

        // 确保按已激活的类型显隐面板，而不是按视图中的设置
        activeBoard(this.activeBoard)
        // >>>>>>>>>>>>
    }

    protected open fun initCandidatesView(): CandidatesView? {
        val view = findViewById<CandidatesView>(R.id.candidates)

        view.setConfig(this.config!!)
        view.setListener(this)

        return view
    }

    // =============================== End: 视图更新 ===================================

    // =============================== Start: 消息处理 ===================================

    override fun onMsg(msg: UserInputMsg) {
        super.onMsg(msg)

        // 直接处理面板关闭消息。Note: 关闭无需清理等工作
        when (msg.type) {
            UserInputMsgType.SingleTap_Btn_Close_Favoriteboard -> {
                activeBoard(BoardType.main)
            }
            else -> {}
        }
    }

    // -------------------------------------------

    /** 响应 [InputMsg] 消息：向下传递消息给内部视图 */
    override fun onMsg(msg: InputMsg) {
        when (msg.type) {
            // 处理来自线程的消息
            InputMsgType.InputFavorite_Paste_Done,
            InputMsgType.InputFavorite_Query_Done,
            InputMsgType.InputFavorite_Save_Done,
            InputMsgType.InputFavorite_Delete_Done,
            InputMsgType.InputFavorite_Clear_All_Done,
            InputMsgType.InputClip_CanBe_Favorite -> {
                val m = Message.obtain()
                m.obj = msg

                this.asyncInputMsgHandler.sendMessage(m)
            }
            else -> {
                handleMsgInMainLooper(msg)
            }
        }
    }

    /**
     * 从线程中也会发送涉及视图更新的消息，而视图更新只能在主线程中进行，
     * 故而，在最上层的视图中通过 [Handler] 处理来自线程中的 [InputMsg] 消息
     */
    private fun handleMsgInMainLooper(msg: InputMsg) {
        super.onMsg(msg)

        // Note: 涉及重建视图和视图显隐切换等情况，因此，需在最后转发消息到子视图
        val current: InputMsgListener = currentBoard()
        current.onMsg(msg)

        ObjectUtils.invokeWhenNonNull(this.candidatesView) { v -> post { v.onMsg(msg) } }
    }

    override fun handleMsg(msg: InputMsg) {
        when (msg.type) {
            InputMsgType.InputAudio_Play_Doing -> {
                on_InputAudio_Play_Doing_Msg(msg.data())
            }
            InputMsgType.Keyboard_Start_Done -> {
                // 确保键盘启动后，始终在主面板上，
                // 从而保证可粘贴提示等在主面板上的弹窗能够正常显示
                activeBoard(BoardType.main)
            }
            InputMsgType.InputFavorite_Query_Doing -> {
                activeBoard(BoardType.favorite)
            }
            InputMsgType.Config_Update_Done -> {
                val data: ConfigUpdateMsgData = msg.data()
                // Note: 主题变更的处理将由父类处理
                when (data.configKey) {
                    // 视图相关的配置变更，需要更新视图
                    ConfigKey.enable_x_input_pad,
                    ConfigKey.adapt_desktop_swipe_up_gesture -> {
                        activeBoard(this.activeBoard)
                    }
                    else -> {}
                }
            }
            else -> {
                this.log.warn("Ignore message %s") { arrayOf<Any?>(msg.type) }
            }
        }
    }

    private fun on_InputAudio_Play_Doing_Msg(data: InputAudioPlayMsgData) {
        if (data.audioType == InputAudioPlayMsgData.AudioType.PageFlip) {
            if (this.config!!.bool(ConfigKey.disable_input_candidates_paging_audio) == true) {
                return
            }
        } else if (this.config!!.bool(ConfigKey.disable_key_clicked_audio) == true) {
            return
        }

        this.audioPlayer.play(data.audioType!!.resId)
    }

    // =============================== End: 消息处理 ===================================

    @Suppress("UNCHECKED_CAST")
    private fun <T> getBoard(type: BoardType): T {
        return this.boards!![type] as T
    }

    private fun <T> currentBoard(): T {
        return getBoard(this.activeBoard)
    }

    private fun activeBoard(activeType: BoardType) {
        val currentType = this.activeBoard
        this.activeBoard = activeType

        val activeView = this.boards!![activeType]
        assert(activeView != null)

        // Note: 仅视图进场才需要动画，退场视图直接隐藏即可，从而避免二者出现重影
        val currentView = if (currentType != activeType) this.boards!![currentType] else null
        hideBoardView(currentType, currentView)

        showBoardView(activeView!!)
    }

    private fun showBoardView(view: View) {
        if (view is ViewClosable) {
            (view as ViewClosable).update()
        }

        if (ViewUtils.isVisible(view)) {
            return
        }

        val enterAnim = this.enterAnim!!
        enterAnim.setAnimationListener(object : Animation.AnimationListener {
            override fun onAnimationStart(animation: Animation) {}

            override fun onAnimationEnd(animation: Animation) {
                enterAnim.setAnimationListener(null)
            }

            override fun onAnimationRepeat(animation: Animation) {}
        })

        view.startAnimation(enterAnim)
        // Note: 只有已显示的视图才能应用动画
        ViewUtils.show(view)
    }

    private fun hideBoardView(type: BoardType, view: View?) {
        if (view == null || !ViewUtils.isVisible(view)) {
            return
        }

        if (type == BoardType.main) {
            // Note: 因为主面板在最上层，因此，隐藏时需要直接隐藏，以便于下层的面板的进场动画能够显示，
            // 且主面板需始终保有其所占空间，从而确保其他面板在该空间内布局
            view.visibility = View.INVISIBLE
            return
        }

        if (view is ViewClosable) {
            (view as ViewClosable).close()
        }
        // 延迟隐藏，以便于给足视图 close 的时间，避免再次显示时还留有未复位的子视图
        post { ViewUtils.hide(view) }
    }
}