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

import android.content.ClipData
import android.content.ClipboardManager
import org.crazydan.studio.app.ime.kuaizi.common.log.Logger
import org.crazydan.studio.app.ime.kuaizi.common.utils.CharUtils
import org.crazydan.studio.app.ime.kuaizi.common.utils.CollectionUtils
import org.crazydan.studio.app.ime.kuaizi.common.widget.EditorAction
import org.crazydan.studio.app.ime.kuaizi.core.input.InputClip
import org.crazydan.studio.app.ime.kuaizi.core.input.InputFavorite
import org.crazydan.studio.app.ime.kuaizi.core.input.InputTextType
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.InputMsgType
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserInputMsgType
import org.crazydan.studio.app.ime.kuaizi.core.msg.UserInputMsg
import org.crazydan.studio.app.ime.kuaizi.core.msg.input.EditorEditMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.input.InputClipMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.input.InputFavoriteDeleteMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.input.InputFavoriteMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.input.InputTextCommitMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.user.UserInputClipMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.user.UserInputDeleteMsgData
import org.crazydan.studio.app.ime.kuaizi.core.msg.user.UserInputFavoriteMsgData
import org.crazydan.studio.app.ime.kuaizi.dict.UserInputFavoriteDict
import java.util.Collections
import java.util.LinkedHashMap
import java.util.regex.Matcher
import java.util.regex.Pattern

/**
 * 收藏面板
 * <p/>
 * 负责处理 [InputClip] 与 [InputFavorite] 的管理
 *
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2025-02-21
 */
class Favoriteboard(private val clipboard: ClipboardManager) {
    protected val log: Logger = Logger.getLogger(javaClass)

    private var clipChangedListener: ClipboardManager.OnPrimaryClipChangedListener? = null
    private var latestUsedClipCode: String? = null
    private var latestClips: List<InputClip>? = null

    // =============================== Start: 生命周期 ===================================

    fun start(context: FavoriteboardContext) {
        if (context.clipsDisabled) {
            this.latestClips = null
            this.latestUsedClipCode = null
        } else {
            this.latestUsedClipCode = context.usedClipCode

            updateClips(context)
            bindClipboard(context)
        }
    }

    fun close(context: FavoriteboardContext) {
        unbindClipboard()
    }

    private fun bindClipboard(context: FavoriteboardContext) {
        unbindClipboard()

        this.clipChangedListener = ClipboardManager.OnPrimaryClipChangedListener {
            // Note: 剪贴板监听仅输入法处于前台时才会触发，因此，复制/剪切均将由输入法触发，
            // 故而，不提示可粘贴
            val clip = readClip(this.clipboard)
            trySave(context, clip, InputClipMsgData.ClipSourceType.copy_cut)
        }
        this.clipboard.addPrimaryClipChangedListener(this.clipChangedListener)
    }

    private fun unbindClipboard() {
        if (this.clipChangedListener != null) {
            this.clipboard.removePrimaryClipChangedListener(this.clipChangedListener)
            this.clipChangedListener = null
        }
    }

    // =============================== End: 生命周期 ===================================

    // =============================== Start: 消息处理 ===================================

    /** 响应来自上层派发的 [UserInputMsg] 消息 */
    fun onMsg(context: FavoriteboardContext, msg: UserInputMsg) {
        when (msg.type) {
            UserInputMsgType.SingleTap_InputClip -> {
                on_SingleTap_InputClip_Msg(context, msg)
            }
            UserInputMsgType.SingleTap_Btn_Paste_InputFavorite -> {
                on_SingleTap_Btn_Paste_InputFavorite_Msg(context, msg)
            }
            UserInputMsgType.SingleTap_Btn_Open_Favoriteboard -> {
                on_SingleTap_Btn_Open_Favoriteboard_Msg(context)
            }
            UserInputMsgType.SingleTap_Btn_Save_As_Favorite -> {
                on_SingleTap_Btn_Save_As_Favorite_Msg(context, msg)
            }
            UserInputMsgType.SingleTap_Btn_Delete_Selected_InputFavorite -> {
                on_SingleTap_Btn_Delete_Selected_InputFavorite_Msg(context, msg)
            }
            UserInputMsgType.SingleTap_Btn_Clear_All_InputFavorite -> {
                on_SingleTap_Btn_Clear_All_InputFavorite_Msg(context)
            }
            else -> {
                this.log.warn("Ignore message %s") { arrayOf<Any?>(msg.type) }
            }
        }
    }

    private fun on_SingleTap_InputClip_Msg(context: FavoriteboardContext, msg: UserInputMsg) {
        // 提前废弃数据，以避免后面的数据粘贴消息更新气泡提示
        discardClips()

        val data: UserInputClipMsgData = msg.data()
        when (data.clip!!.type) {
            InputTextType.captcha -> {
                commitClipText(context, data.clip, true)
            }
            else -> {
                if (data.position > 0) {
                    // 从原始内容中提取的数据需单独提交
                    commitClipText(context, data.clip, false)
                } else {
                    // 直接粘贴剪贴板原始内容
                    val msgData: InputMsgData = EditorEditMsgData(EditorAction.paste)
                    context.fireInputMsg(InputMsgType.Editor_Edit_Doing, msgData)
                }
            }
        }

        val msgData = InputClipMsgData(data.clip)
        context.fireInputMsg(InputMsgType.InputClip_Apply_Done, msgData)

        trySave(context, data.clip, InputClipMsgData.ClipSourceType.paste)
    }

    private fun on_SingleTap_Btn_Paste_InputFavorite_Msg(context: FavoriteboardContext, msg: UserInputMsg) {
        val data: UserInputFavoriteMsgData = msg.data()

        val msgData: InputMsgData = InputTextCommitMsgData(data.favorite!!.text, false)
        context.fireInputMsg(InputMsgType.InputFavorite_Text_Commit_Doing, msgData)

        val dict = context.dict!!.useUserInputFavoriteDict()
        dict.updateUsage(data.favorite)
            .thenAccept { favorite ->
                context.fireInputMsg(InputMsgType.InputFavorite_Paste_Done, InputFavoriteMsgData(favorite))
            }
    }

    private fun on_SingleTap_Btn_Open_Favoriteboard_Msg(context: FavoriteboardContext) {
        context.fireInputMsg(InputMsgType.InputFavorite_Query_Doing)

        val dict = context.dict!!.useUserInputFavoriteDict()
        dict.getAll()
            .thenAccept { favorites ->
                context.fireInputMsg(InputMsgType.InputFavorite_Query_Done, InputFavoriteMsgData(favorites))
            }
    }

    private fun on_SingleTap_Btn_Save_As_Favorite_Msg(context: FavoriteboardContext, msg: UserInputMsg) {
        val data: UserInputClipMsgData = msg.data()

        val clip = data.clip
        val favorite = InputFavorite.from(clip!!)

        val dict = context.dict!!.useUserInputFavoriteDict()
        dict.save(favorite)
            .thenAccept { f ->
                context.fireInputMsg(InputMsgType.InputFavorite_Save_Done, InputFavoriteMsgData(f))
            }
    }

    private fun on_SingleTap_Btn_Delete_Selected_InputFavorite_Msg(
        context: FavoriteboardContext, msg: UserInputMsg
    ) {
        val data: UserInputDeleteMsgData = msg.data()

        val dict = context.dict!!.useUserInputFavoriteDict()
        dict.remove(data.selected!!)
            .thenRun {
                context.fireInputMsg(
                    InputMsgType.InputFavorite_Delete_Done, InputFavoriteDeleteMsgData(data.selected)
                )
            }
    }

    private fun on_SingleTap_Btn_Clear_All_InputFavorite_Msg(context: FavoriteboardContext) {
        val dict = context.dict!!.useUserInputFavoriteDict()

        dict.clearAll()
            .thenRun {
                context.fireInputMsg(InputMsgType.InputFavorite_Clear_All_Done)
            }
    }

    private fun commitClipText(context: FavoriteboardContext, clip: InputClip, oneByOne: Boolean) {
        val msgData = InputTextCommitMsgData(clip.text, oneByOne)

        context.fireInputMsg(InputMsgType.InputClip_Text_Commit_Doing, msgData)
    }

    private fun trySave(context: FavoriteboardContext, clip: InputClip?, source: InputClipMsgData.ClipSourceType) {
        if (clip == null || CharUtils.isBlank(clip.text) || clip.text!!.length < 3) {
            return
        }

        val dict = context.dict!!.useUserInputFavoriteDict()
        dict.exist(clip.text!!)
            .thenApply { exist: Boolean ->
                // 若已存在，则不可收藏
                if (exist) {
                    return@thenApply null
                }

                // Note: 对于未确定类型或来自复制/剪切的数据，需要做类型检测
                if (clip.type == null || source == InputClipMsgData.ClipSourceType.copy_cut) {
                    deeplyCollectClips(clip).get(0)
                } else {
                    clip
                }
            }.thenAccept { c ->
                if (c == null) {
                    return@thenAccept
                }

                val msgData = InputClipMsgData(source, c)
                context.fireInputMsg(InputMsgType.InputClip_CanBe_Favorite, msgData)
            }
    }

    // =============================== End: 消息处理 ===================================

    /** 尝试收藏用户输入的文本 <code>text</code>，并发送 [InputMsgType.InputClip_CanBe_Favorite] 消息 */
    fun trySave(context: FavoriteboardContext, text: String) {
        val clip = InputClip.build { b -> b.text(text) }

        trySave(context, clip, InputClipMsgData.ClipSourceType.user_input)
    }

    /**
     * 废弃剪贴数据，不再使用
     * <p/>
     * 一般在有新的输入或超过一定的时间后，需废弃剪贴数据
     */
    fun discardClips(): String? {
        if (!verifyClips()) {
            return null
        }
        this.log.debug("Discard Clips")

        val clipCode = this.latestClips!![0].code
        this.latestClips = null

        return clipCode
    }

    /** 检查是否有有效的剪贴数据 */
    fun verifyClips(): Boolean {
        return !CollectionUtils.isEmpty(this.latestClips)
    }

    /** 返回剪贴数据 */
    fun getClips(): List<InputClip>? {
        return this.latestClips
    }

    /** 更新剪贴数据，用于剪贴板发生变化时调用 */
    private fun updateClips(context: FavoriteboardContext) {
        val primary = readClip(this.clipboard)
        if (primary == null) {
            discardClips()
            return
        }

        // 若剪贴板数据已使用，则不再处理
        if (primary.code == this.latestUsedClipCode) {
            discardClips()
            return
        }

        val clips = deeplyCollectClips(primary)

        this.latestClips = Collections.unmodifiableList(clips)

        val msgData = InputClipMsgData(primary)
        context.fireInputMsg(InputMsgType.InputClip_Create_Done, msgData)
    }

    // =============================== Start: 内部方法 ===================================

    /** 从指定的剪贴数据中掘取不同[类型][InputTextType]的数据 */
    private fun deeplyCollectClips(primary: InputClip): List<InputClip> {
        var primaryClip = primary
        if (primaryClip.type == null) {
            primaryClip = primaryClip.copy { b -> b.type(InputTextType.text) }
        }

        val clips = ArrayList<InputClip>()
        // Note: 确保原始内容在第一的位置
        clips.add(primaryClip)

        if (primaryClip.type == InputTextType.html) {
            return clips
        }

        val primaryText = cleanClipText(primaryClip)
        val others = extractOtherClips(primaryText, primaryClip.code!!)

        if (others.isNotEmpty()) {
            val first = others[0]

            // 仅更改类型，以保留首尾的空白字符
            if (primaryText == first.text) {
                clips[0] = primaryClip.copy { b -> b.type(first.type) }
                others.removeAt(0)
            }

            clips.addAll(others)
        }

        return clips
    }

    private fun cleanClipText(clip: InputClip): String {
        return clip.text!!.trim()
    }

    private fun readClip(manager: ClipboardManager): InputClip? {
        val data = manager.primaryClip
        if (data == null) {
            return null
        }

        val clip = InputClip.build { b ->
            var text: String? = null
            var html: String? = null

            for (i in 0 until data.itemCount) {
                val item = data.getItemAt(i)

                if (item.text != null) {
                    text = item.text.toString()
                }
                if (item.htmlText != null) {
                    // TODO 暂时没有好的方法粘贴 html，故而，不做识别
                    //html = item.getHtmlText();
                }
            }

            if (!CharUtils.isBlank(text)) {
                if (!CharUtils.isBlank(html)) {
                    b.type(InputTextType.html)
                } else {
                    b.type(InputTextType.text)
                }

                b.text(text).html(html)
            }
        }

        return if (clip.type != null) clip.copy { b -> b.code(clip.hashCode().toString()) } else null
    }

    private fun extractOtherClips(primaryText: String, code: String): MutableList<InputClip> {
        val matchers = LinkedHashMap<InputTextType, Matcher>()
        // <<<<<<< 可重复匹配的类型，但每种类型仅支持匹配到一条数据
        matchers[InputTextType.url] = REGEX_URL.matcher(primaryText)
        matchers[InputTextType.email] = REGEX_EMAIL.matcher(primaryText)
        matchers[InputTextType.id_card] = REGEX_ID_CARD.matcher(primaryText)
        matchers[InputTextType.credit_card] = REGEX_CREDIT_CARD.matcher(primaryText)
        matchers[InputTextType.phone] = REGEX_PHONE.matcher(primaryText)
        matchers[InputTextType.address] = REGEX_ADDRESS.matcher(primaryText)
        // >>>>>>>
        // <<<<<<< 不可重复匹配的类型：在有其他类型的匹配数据时，不再匹配这些类型的数据
        matchers[InputTextType.captcha] = REGEX_CAPTCHA.matcher(primaryText)
        // >>>>>>>

        val clips = ArrayList<InputClip>()
        for ((type, matcher) in matchers) {
            if (!matcher.matches()) {
                continue
            }

            if (clips.isNotEmpty() && type == InputTextType.captcha) {
                continue
            }

            val text = matcher.group(1)
            val clip = InputClip.build { b -> b.type(type).code(code).text(text) }

            clips.add(clip)
        }

        return clips
    }

    // =============================== End: 内部方法 ===================================

    companion object {
        private val REGEX_CAPTCHA = Pattern.compile(
            "^.*?\\D(\\d{6,8})\\D.*$",
            Pattern.DOTALL or Pattern.MULTILINE
        )
        /**
         * 匹配：
         * - http://example.com
         * - https://www.example.com/path?query=string#fragment
         * - ftp://ftp.example.com:21/files
         */
        private val REGEX_URL = Pattern.compile(
            "^.*?((https?|ftp)://([\\w-]+\\.)+\\w{2,}(:\\d+)?(/[^\\s?#]*)?(\\?[^#]*)?(#\\S*)?).*$",
            Pattern.DOTALL or Pattern.MULTILINE
        )
        /**
         * 匹配：
         * - +86-13812345678, 086-13812345678
         * - 13812345678
         * - 010-12345678, 021 12345678
         * - (0755)1234567
         */
        private val REGEX_PHONE = Pattern.compile(
            "^.*?((\\+?0?86-?)?1[3-9]\\d{9}|(\\+?0?86-?)?(\\(\\d{3,4}\\)|\\d{3,4})[- ]?\\d{7,8}).*$",
            Pattern.DOTALL or Pattern.MULTILINE
        )
        /**
         * 匹配：
         * - user@example.com
         * - user.name+tag@mail.co.uk
         * - john_doe123@sub.domain.org
         */
        private val REGEX_EMAIL = Pattern.compile(
            "^.*?([\\w.%+-]+@[\\w.-]+\\.[a-zA-Z]{2,}).*$",
            Pattern.DOTALL or Pattern.MULTILINE
        )
        /** 匹配：18位新版（带校验码） */
        private val REGEX_ID_CARD = Pattern.compile(
            "^.*?([1-9]\\d{5}(18|19|20)\\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\\d|3[01])\\d{3}[\\dXx]).*$",
            Pattern.DOTALL or Pattern.MULTILINE
        )
        /**
         * 匹配：
         * - Visa（13或16位）
         * - MasterCard（16位）
         * - American Express（15位）
         * - 银联卡（16-19位）
         * - Discover（16-19位）
         */
        private val REGEX_CREDIT_CARD = Pattern.compile(
            "^.*?((4\\d{12,15})|(5[1-5]\\d{14})|(3[47]\\d{13})|(62\\d{14,17})|(6(?:011|5[0-9]{2})\\d{12,15})).*$",
            Pattern.DOTALL or Pattern.MULTILINE
        )
        /**
         * 匹配：
         * - 广东省深圳市南山区科技园路123号 A 栋8层 1902 室
         */
        private val REGEX_ADDRESS = Pattern.compile(
            "^.*?([\\u4e00-\\u9fa5]{2,8}(省|自治区|特别行政区)[\\u4e00-\\u9fa5]{2,8}(市|自治州)[\\u4e00-\\u9fa5]{2,8}([区县市])[\\u4e00-\\u9fa5\\w\\-\\s号路街巷弄]+(号)?[\\u4e00-\\u9fa5\\w\\-\\s栋幢单元楼层室房]*).*$",
            Pattern.DOTALL or Pattern.MULTILINE
        )
    }
}