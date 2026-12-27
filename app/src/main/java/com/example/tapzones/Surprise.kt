package com.example.tapzones

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.app.Activity
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View
import android.view.animation.DecelerateInterpolator
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/** Restrained OLED reveal when the hidden hold gesture unlocks Advanced mode. */
class SurpriseView(a: Activity, private val cfg: Cfg) : View(a) {
    private val d = resources.displayMetrics.density
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private var t = 0f
    private var anim: ValueAnimator? = null

    init { visibility = GONE; isClickable = false }

    fun play(ms: Long) {
        anim?.cancel()
        visibility = VISIBLE
        anim = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = ms
            interpolator = DecelerateInterpolator(1.2f)
            addUpdateListener { t = it.animatedValue as Float; invalidate() }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) { visibility = GONE }
            })
            start()
        }
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat(); val cx = w / 2; val cy = h / 2
        val accent = cfg.color("accent", 1)
        val env = sin(PI * t).toFloat().coerceIn(0f, 1f)
        c.drawColor(Color.argb((env * 215).toInt(), 0, 0, 0))

        // single quiet expanding hairline ring
        val ringT = t.coerceIn(0f, 1f)
        val maxR = min(w, h) * 0.42f
        p.style = Paint.Style.STROKE
        p.strokeWidth = 1.5f * d
        p.color = withAlpha(accent, ((1f - ringT) * 210).toInt())
        c.drawCircle(cx, cy, (0.28f + 0.72f * ringT) * maxR, p)

        // clean centered typography
        p.style = Paint.Style.FILL
        val ta = when {
            t < 0.22f -> t / 0.22f
            t > 0.78f -> (1f - t) / 0.22f
            else -> 1f
        }.coerceIn(0f, 1f)
        val shiftY = (1f - ta) * 6 * d

        p.textAlign = Paint.Align.CENTER
        p.typeface = medium()
        p.textSize = 26 * d
        p.color = Color.argb((ta * 245).toInt(), 244, 244, 245)
        c.drawText("Advanced", cx, cy - 4 * d + shiftY, p)

        p.typeface = regular()
        p.textSize = 13 * d
        p.letterSpacing = 0.08f
        p.color = withAlpha(accent, (ta * 230).toInt())
        c.drawText("UNLOCKED", cx, cy + 20 * d + shiftY, p)
        p.letterSpacing = 0f
    }
}
