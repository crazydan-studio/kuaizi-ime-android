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

package org.crazydan.studio.app.ime.kuaizi.common.log

import android.util.Log
import org.crazydan.studio.app.ime.kuaizi.BuildConfig
import java.util.Stack
import java.util.function.Supplier

/**
 * @author <a href="mailto:flytreeleft@crazydan.org">flytreeleft</a>
 * @date 2024-12-21
 */
open class Logger internal constructor(private val tag: String?) {

    fun beginTreeLog(title: String): Logger {
        return beginTreeLog(title, null)
    }

    /** 通过 Lamdba 函数 延迟 获取格式化消息的参数，以避免发布版本中不必要代码的运行开销 */
    open fun beginTreeLog(title: String, argsGetter: Supplier<Array<Any?>>?): Logger {
        val newTitle = TreeLog.format(title, argsGetter)
        TreeLog.begin(this.tag, newTitle)

        return this
    }

    open fun endTreeLog() {
        TreeLog.end()
    }

    fun debug(msg: String): Logger {
        return debug(msg, null)
    }

    /** 通过 Lamdba 函数 延迟 获取格式化消息的参数，以避免发布版本中不必要代码的运行开销 */
    fun debug(msg: String, argsGetter: Supplier<Array<Any?>>?): Logger {
        return log(Log.DEBUG, msg, argsGetter)
    }

    fun warn(msg: String): Logger {
        return warn(msg, null)
    }

    /** 通过 Lamdba 函数 延迟 获取格式化消息的参数，以避免发布版本中不必要代码的运行开销 */
    fun warn(msg: String, argsGetter: Supplier<Array<Any?>>?): Logger {
        return log(Log.WARN, msg, argsGetter)
    }

    fun info(msg: String): Logger {
        return info(msg, null)
    }

    /** 通过 Lamdba 函数 延迟 获取格式化消息的参数，以避免发布版本中不必要代码的运行开销 */
    fun info(msg: String, argsGetter: Supplier<Array<Any?>>?): Logger {
        return log(Log.INFO, msg, argsGetter)
    }

    fun error(msg: String): Logger {
        return error(msg, null as Supplier<Array<Any?>>?)
    }

    fun error(msg: String, e: Exception): Logger {
        return error(msg + ": %s") { arrayOf<Any?>(e.message) }
    }

    /** 通过 Lamdba 函数 延迟 获取格式化消息的参数，以避免发布版本中不必要代码的运行开销 */
    fun error(msg: String, argsGetter: Supplier<Array<Any?>>?): Logger {
        return log(Log.ERROR, msg, argsGetter)
    }

    protected open fun log(level: Int, msg: String, argsGetter: Supplier<Array<Any?>>?): Logger {
        TreeLog.log(level, this.tag, msg, argsGetter)

        return this
    }

    private class TreeLog(
        private val level: Int,
        private val tag: String?,
        private val msg: String,
    ) {
        private val timestamp: Long = System.currentTimeMillis()

        private val children: MutableList<TreeLog> = ArrayList()

        companion object {
            private val tree: ThreadLocal<Stack<TreeLog>> = ThreadLocal()

            @JvmStatic
            @Synchronized
            fun begin(tag: String?, title: String) {
                var stack = tree.get()
                if (stack == null) {
                    stack = Stack()
                    tree.set(stack)
                }

                val log = TreeLog(-1, tag, title)

                val parent = if (stack.isEmpty()) null else stack.peek()
                parent?.children?.add(log)
                stack.push(log)
            }

            @JvmStatic
            @Synchronized
            fun end() {
                val stack = tree.get()
                if (stack == null || stack.isEmpty()) {
                    return
                }

                val log = stack.pop()
                if (!stack.isEmpty()) {
                    return
                }

                val sb = StringBuffer()
                sb.append("⤹˜˜˜˜˜˜˜˜˜˜˜˜˜˜˜˜˜˜˜˜˜˜˜˜˜˜˜˜˜˜˜˜˜˜˜˜˜˜˜˜˜˜˜˜˜").append('\n')
                print(sb, log, 0, false)

                val msg = sb.toString()
                cache.cache(msg)

                Log.i("Kuaizi_IME_TreeLog", msg)
            }

            @JvmStatic
            fun log(level: Int, tag: String?, msg: String, argsGetter: Supplier<Array<Any?>>?) {
                val stack = tree.get()

                val newMsg = format(msg, argsGetter)
                if (stack == null || stack.isEmpty()) {
                    Log.println(level, tag, newMsg)
                } else {
                    val parent = stack.peek()
                    val child = TreeLog(level, tag, newMsg)

                    parent.children.add(child)
                }
            }

            @JvmStatic
            fun format(msg: String, argsGetter: Supplier<Array<Any?>>?): String {
                val args: Array<out Any?>? = if (argsGetter != null) argsGetter.get() else null

                if (args != null) {
                    val formatted = args.map { arg -> if (arg is Class<*>) arg.simpleName else arg }.toTypedArray()
                    return String.format(msg, *formatted)
                }
                return msg
            }

            private fun print(sb: StringBuffer, log: TreeLog, depth: Int, last: Boolean) {
                val indents = if (depth > 0) String.format("%" + (depth * 2) + "s", "") else ""

                val level: String? = when (log.level) {
                    Log.DEBUG -> "DEBUG"
                    Log.INFO -> "INFO"
                    Log.WARN -> "WARN"
                    Log.ERROR -> "ERROR"
                    else -> null
                }

                sb.append(indents)
                if (level == null) {
                    sb.append("+ [").append(log.timestamp).append("][").append(log.tag).append("] ")
                } else {
                    if (last) {
                        sb.append("└──")
                    } else {
                        sb.append("├──")
                    }
                    sb.append(" [")
                        .append(log.timestamp)
                        .append("][")
                        .append(level)
                        .append("][")
                        .append(log.tag)
                        .append("] ")
                }
                sb.append(log.msg).append('\n')

                val total = log.children.size
                for (i in 0 until total) {
                    val child = log.children[i]
                    print(sb, child, depth + 1, i == total - 1)
                }
            }
        }
    }

    private class LogCache {
        var enabled: Boolean = false
        val logs: MutableList<String> = ArrayList()

        fun cache(log: String) {
            if (this.enabled) {
                this.logs.add(log)
            }
        }
    }

    companion object {
        private val noop: Logger = object : Logger(null) {
            override fun beginTreeLog(title: String, argsGetter: Supplier<Array<Any?>>?): Logger {
                return this
            }

            override fun endTreeLog() {}

            override fun log(level: Int, msg: String, argsGetter: Supplier<Array<Any?>>?): Logger {
                return this
            }
        }

        private val cache = LogCache()

        @JvmStatic
        fun getLogger(cls: Class<*>): Logger {
            if (!BuildConfig.DEBUG) {
                return noop
            }
            return Logger(cls.simpleName)
        }

        @JvmStatic
        fun enableLogCache(enabled: Boolean) {
            cache.enabled = enabled
            if (!enabled) {
                cache.logs.clear()
            }
        }

        @JvmStatic
        fun getCachedLogs(): List<String> {
            return ArrayList(cache.logs)
        }
    }
}