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

package org.crazydan.studio.app.ime.kuaizi.ui.view.input

import android.animation.ValueAnimator
import android.view.View
import android.view.animation.AlphaAnimation
import android.view.animation.Animation
import android.view.animation.AnimationSet
import androidx.annotation.NonNull
import org.crazydan.studio.app.ime.kuaizi.R
import org.crazydan.studio.app.ime.kuaizi.common.utils.ViewUtils
import org.crazydan.studio.app.ime.kuaizi.core.input.InputViewData

class GapInputViewHolder(@NonNull itemView: View) : InputViewHolder(itemView) {
    private val blinkView: View = itemView.findViewById(R.id.blink)

    override fun bind(data: InputViewData) {
        // Note: 空白只能加在根视图上，否则不会立即生效
        addGapSpacePadding(this.itemView, data.gapSpaces)

        whenViewReady(this.blinkView) { view ->
            ViewUtils.visible(view, data.selected)

            if (data.selected) {
                startCursorBlink(view)
            } else {
                stopCursorBlink(view)
            }
        }
    }

    private fun stopCursorBlink(view: View) {
        view.clearAnimation()
    }

    private fun startCursorBlink(view: View) {
        // 图形扩散淡化消失的效果
        val animationSet = AnimationSet(true)

        val animations = arrayOf<Animation>(
            AlphaAnimation(0.8f, 0.3f),
        )
        for (animation in animations) {
            // Note: 可以将闪动当作秒表
            animation.duration = 1000
            animation.repeatCount = ValueAnimator.INFINITE

            animationSet.addAnimation(animation)
        }

        view.startAnimation(animationSet)
    }
}
