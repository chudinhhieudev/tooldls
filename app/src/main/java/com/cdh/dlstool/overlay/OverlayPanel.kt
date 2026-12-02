package com.cdh.dlstool.overlay

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import com.cdh.dlstool.R

internal class OverlayControl(
    val view: LinearLayout,
    private val icon: ImageView,
    private val modeBadge: FrameLayout,
    private val modeIcon: ImageView,
    private val context: Context,
) {
    var playing: Boolean = false
        private set

    fun showSide(side: MatchSide?) {
        if (side == null) {
            modeBadge.visibility = View.GONE
            return
        }
        val attack = side == MatchSide.ATTACK
        modeBadge.visibility = View.VISIBLE
        modeBadge.background = circle(if (attack) "#E65100" else "#1565C0")
        modeIcon.setImageResource(
            if (attack) R.drawable.ic_overlay_attack else R.drawable.ic_overlay_defense,
        )
        modeBadge.contentDescription = context.getString(
            if (attack) R.string.overlay_attack else R.string.overlay_defense,
        )
    }

    fun toggle() {
        playing = !playing
        ToolController.setPlaying(playing)
        val description = context.getString(
            if (playing) R.string.overlay_stop else R.string.overlay_play,
        )
        icon.setImageResource(
            if (playing) R.drawable.ic_overlay_stop else R.drawable.ic_overlay_play,
        )
        view.contentDescription = description
    }
}

internal fun createOverlayControl(context: Context): OverlayControl {
    val size = dp(context, 40)
    val iconView = ImageView(context).apply {
        setImageResource(R.drawable.ic_overlay_play)
        scaleType = ImageView.ScaleType.FIT_CENTER
        importantForAccessibility = ImageView.IMPORTANT_FOR_ACCESSIBILITY_NO
    }
    val panel = FrameLayout(context).apply {
        background = GradientDrawable().apply {
            cornerRadius = size / 2f
            setColor(Color.parseColor("#D01C2433"))
        }
        clipToOutline = true
        isClickable = true
        isFocusable = true
        contentDescription = context.getString(R.string.overlay_play)
        foreground = RippleDrawable(
            ColorStateList.valueOf(Color.parseColor("#33FFFFFF")),
            null,
            GradientDrawable().apply {
                cornerRadius = size / 2f
                setColor(Color.WHITE)
            },
        )
        minimumWidth = size
        minimumHeight = size
        addView(
            iconView,
            FrameLayout.LayoutParams(dp(context, 26), dp(context, 26), Gravity.CENTER),
        )
    }
    val badgeSize = dp(context, 28)
    val modeIconView = ImageView(context).apply {
        scaleType = ImageView.ScaleType.FIT_CENTER
        importantForAccessibility = ImageView.IMPORTANT_FOR_ACCESSIBILITY_NO
    }
    val modeBadge = FrameLayout(context).apply {
        background = circle("#1565C0")
        visibility = View.GONE
        addView(
            modeIconView,
            FrameLayout.LayoutParams(dp(context, 16), dp(context, 16), Gravity.CENTER),
        )
    }
    val column = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        addView(panel, LinearLayout.LayoutParams(size, size))
        addView(
            modeBadge,
            LinearLayout.LayoutParams(badgeSize, badgeSize).apply {
                topMargin = dp(context, 6)
            },
        )
    }
    return OverlayControl(column, iconView, modeBadge, modeIconView, context)
}

private fun circle(color: String): GradientDrawable {
    return GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(Color.parseColor(color))
    }
}

private fun dp(context: Context, value: Int): Int {
    return (value * context.resources.displayMetrics.density).toInt()
}
