package com.example.tapzones

import android.app.Activity
import android.graphics.*
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import kotlin.math.min

class RecorderPanel(private val a: Activity, private val cfg: Cfg,
                    private val onRecorded: (List<FloatArray>) -> Unit) : FrameLayout(a) {
    var onCancel: (() -> Unit)? = null
    private val d = resources.displayMetrics.density
    private fun dp(v: Int) = (v * d).toInt()
    private val temps = ArrayList<FloatArray>()
    private val pts = ArrayList<PointF>()
    private val path = Path()
    private val ghostPath = Path()
    private var th = Th(true)
    private var accent = 0

    private val strokeP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 5 * d
        strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }
    private val ghostP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 3 * d
        strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }
    private val frameP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 1f * d
    }
    private val bgP = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dotP = Paint(Paint.ANTI_ALIAS_FLAG)

    private val title = TextView(a).apply { textSize = 20f; gravity = Gravity.CENTER; typeface = medium() }
    private val sub = TextView(a).apply { textSize = 13.5f; gravity = Gravity.CENTER; typeface = regular() }
    private val dots = object : View(a) {
        override fun onDraw(c: Canvas) {
            val cy = height / 2f; val cx = width / 2f; val gap = 14 * d
            for (i in 0..1) {
                val active = i < temps.size
                dotP.color = if (active) accent else th.trackOff
                c.drawCircle(cx + (i - 0.5f) * gap, cy, if (active) 4.5f * d else 3.5f * d, dotP)
            }
        }
    }
    private val cancel = TextView(a).apply {
        text = "Cancel"; textSize = 14f; gravity = Gravity.CENTER; typeface = medium()
        setPadding(dp(28), dp(12), dp(28), dp(12))
        setOnClickListener { onCancel?.invoke() }
    }

    private val canvasView = object : View(a) {
        override fun onDraw(c: Canvas) {
            val pad = 20 * d
            val w = width.toFloat(); val h = height.toFloat()
            val boxTop = sysTop(this@RecorderPanel) + 128 * d
            val boxBot = h - sysBot(this@RecorderPanel) - 110 * d
            val r = RectF(pad, boxTop, w - pad, maxOf(boxTop + 120 * d, boxBot))
            bgP.color = th.card
            c.drawRoundRect(r, 22 * d, 22 * d, bgP)
            frameP.color = th.line
            c.drawRoundRect(r, 22 * d, 22 * d, frameP)

            // faint ghost outline of first attempt while drawing the second
            if (temps.size == 1 && !ghostPath.isEmpty) {
                ghostP.color = withAlpha(cfg.color("g_color", 1), 60)
                c.drawPath(ghostPath, ghostP)
            }

            if (!path.isEmpty) {
                strokeP.color = cfg.color("g_color", 1)
                c.drawPath(path, strokeP)
            }
        }

        override fun onTouchEvent(e: MotionEvent): Boolean {
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    pts.clear(); path.reset(); path.moveTo(e.x, e.y); pts.add(PointF(e.x, e.y))
                    invalidate()
                }
                MotionEvent.ACTION_MOVE -> {
                    path.lineTo(e.x, e.y); pts.add(PointF(e.x, e.y)); invalidate()
                }
                MotionEvent.ACTION_UP -> {
                    val n = if (pts.size >= 8) Rec.norm(pts) else null
                    if (n == null) {
                        Toast.makeText(a, "Too short — try drawing a larger shape", Toast.LENGTH_SHORT).show()
                    } else {
                        temps.add(n)
                        if (temps.size == 1) {
                            buildGhost(n)
                            title.text = "Draw it once more"
                            sub.text = "Repeat the faint outline to confirm"
                            dots.invalidate()
                        } else if (temps.size >= 2) {
                            val t = ArrayList(temps); temps.clear(); ghostPath.reset()
                            onRecorded(t)
                        }
                    }
                    path.reset(); invalidate()
                }
            }
            return true
        }
    }

    private fun buildGhost(norm: FloatArray) {
        ghostPath.reset()
        val w = width.toFloat(); val h = height.toFloat()
        val boxTop = sysTop(this) + 128 * d
        val boxBot = h - sysBot(this) - 110 * d
        val cx = w / 2f; val cy = (boxTop + boxBot) / 2f
        val sc = min(w - 80 * d, boxBot - boxTop - 80 * d) * 0.65f
        val n = norm.size / 2
        for (i in 0 until n) {
            val x = cx + norm[2 * i] * sc
            val y = cy + norm[2 * i + 1] * sc
            if (i == 0) ghostPath.moveTo(x, y) else ghostPath.lineTo(x, y)
        }
    }

    private val header = LinearLayout(a).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
    }

    init {
        isClickable = true
        visibility = View.GONE
        addView(canvasView, LayoutParams(-1, -1))
        header.addView(title)
        header.addView(sub, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })
        header.addView(dots, LinearLayout.LayoutParams(dp(60), dp(18)).apply { topMargin = dp(10) })
        addView(header, LayoutParams(-1, -2, Gravity.TOP))
        addView(cancel, LayoutParams(-2, -2, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL))
    }

    fun start() {
        th = Th(cfg.b("dark", true)); accent = cfg.color("accent", 1)
        setBackgroundColor(th.base)
        title.setTextColor(th.text); sub.setTextColor(th.sub)
        cancel.setTextColor(th.text)
        cancel.pressable(th, 22, th.card, th.line)
        (header.layoutParams as LayoutParams).topMargin = sysTop(this) + dp(26)
        (cancel.layoutParams as LayoutParams).bottomMargin = sysBot(this) + dp(34)
        temps.clear(); path.reset(); ghostPath.reset()
        title.text = "Record gesture"
        sub.text = "Draw a simple letter or symbol in the frame"
        dots.invalidate()
        visibility = View.VISIBLE
        canvasView.invalidate()
    }
}
