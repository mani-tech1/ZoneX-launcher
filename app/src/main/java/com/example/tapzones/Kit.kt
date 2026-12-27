package com.example.tapzones

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView

abstract class PanelBase(val m: MainActivity) : FrameLayout(m) {
    protected val cfg: Cfg get() = m.cfg
    protected val d = resources.displayMetrics.density
    protected fun dp(v: Int) = (v * d).toInt()
    protected var th = Th(true)
    protected var accent = 0

    protected abstract fun refresh()
    protected open fun live() {}

    protected fun themeUp() {
        th = Th(cfg.b("dark", true)); accent = cfg.color("accent", 1)
        setBackgroundColor(th.base)
    }

    protected fun tv(t: String, sp: Float, color: Int, bold: Boolean = false) = TextView(m).apply {
        text = t; textSize = sp; setTextColor(color)
        typeface = if (bold) medium() else regular()
    }

    protected fun headerBar(title: String, actionText: String, onAction: () -> Unit): LinearLayout {
        val bar = LinearLayout(m).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(th.base)
        }
        val row = LinearLayout(m).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(20), sysTop(this@PanelBase) + dp(12), dp(16), dp(12))
        }
        row.addView(tv(title, 22f, th.text, true).apply {
            letterSpacing = -0.02f
        }, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(tv(actionText, 13.5f, textOn(accent), true).apply {
            gravity = Gravity.CENTER
            setPadding(dp(18), dp(8), dp(18), dp(8))
            background = rippleBg(accent, th.ripple, 20f, d)
            setOnClickListener { onAction() }
        })
        bar.addView(row)
        bar.addView(hairline(m, th))
        return bar
    }

    protected fun sec(c: LinearLayout, t: String) {
        c.addView(tv(t.uppercase(), 11.5f, th.sub, true).apply {
            letterSpacing = 0.08f
            setPadding(dp(18), dp(22), dp(18), dp(8))
        })
    }

    protected fun note(c: LinearLayout, t: String) {
        c.addView(tv(t, 12.5f, th.sub).apply {
            setLineSpacing(2f * d, 1f)
            setPadding(dp(18), dp(6), dp(18), dp(10))
        })
    }

    /** Creates a grouped OLED card container with subtle hairline border. */
    protected fun group(c: LinearLayout): LinearLayout {
        val g = LinearLayout(m).apply {
            orientation = LinearLayout.VERTICAL
            background = roundedBg(th.card, 16f, d, th.line, 1f)
        }
        c.addView(g, LinearLayout.LayoutParams(-1, -2).apply {
            setMargins(dp(14), 0, dp(14), dp(2))
        })
        return g
    }

    protected fun div(g: LinearLayout, startDp: Int = 16) {
        g.addView(hairline(m, th, startDp, 16))
    }

    protected fun chip(text: String, selected: Boolean, onClick: () -> Unit): TextView {
        val bg = if (selected) th.sel else th.cardAlt
        val stroke = if (selected) accent else th.line
        return tv(text, 12.5f, if (selected) th.text else th.sub, selected).apply {
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(9), dp(14), dp(9))
            background = rippleBg(bg, th.ripple, 10f, d, stroke, if (selected) 1.25f else 1f)
            setOnClickListener { onClick() }
        }
    }

    protected fun item(c: LinearLayout, title: String, sub: String, trailing: String = "",
                       destructive: Boolean = false, onClick: () -> Unit) {
        val row = LinearLayout(m).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(14), dp(14), dp(14))
            rowRipple(th, 0)
            setOnClickListener { onClick() }
        }
        val textCol = LinearLayout(m).apply { orientation = LinearLayout.VERTICAL }
        textCol.addView(tv(title, 15f, if (destructive) th.danger else th.text))
        if (sub.isNotEmpty()) {
            textCol.addView(tv(sub, 12.5f, th.sub).apply {
                setPadding(0, dp(2), 0, 0)
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
            })
        }
        row.addView(textCol, LinearLayout.LayoutParams(0, -2, 1f))
        if (trailing.isNotEmpty()) {
            row.addView(tv(trailing, 13f, th.sub).apply { setPadding(dp(8), 0, dp(6), 0) })
        }
        if (!destructive) {
            row.addView(ChevronView(m, th.sub), LinearLayout.LayoutParams(dp(14), dp(16)))
        }
        c.addView(row)
    }

    protected fun button(c: LinearLayout, text: String, destructive: Boolean = false, onClick: () -> Unit) {
        val b = tv(text, 14f, if (destructive) th.danger else th.text, true).apply {
            gravity = Gravity.CENTER
            setPadding(dp(18), dp(13), dp(18), dp(13))
            val stroke = if (destructive) withAlpha(th.danger, 90) else th.line
            background = rippleBg(th.card, th.ripple, 14f, d, stroke, 1f)
            setOnClickListener { onClick() }
        }
        c.addView(b, LinearLayout.LayoutParams(-1, -2).apply { setMargins(dp(14), dp(6), dp(14), dp(4)) })
    }

    protected fun toggle(c: LinearLayout, label: String, sub: String = "", get: () -> Boolean, set: (Boolean) -> Unit) {
        var on = get()
        val sw = ToggleSwitch(m, on, accent, th)
        val row = LinearLayout(m).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(13), dp(14), dp(13))
            rowRipple(th, 0)
            setOnClickListener {
                on = !on
                set(on)
                sw.setChecked(on, true)
                live()
                postDelayed({ refresh() }, 170)
            }
        }
        val textCol = LinearLayout(m).apply { orientation = LinearLayout.VERTICAL }
        textCol.addView(tv(label, 15f, th.text))
        if (sub.isNotEmpty()) {
            textCol.addView(tv(sub, 12f, th.sub).apply { setPadding(0, dp(2), dp(8), 0) })
        }
        row.addView(textCol, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(sw)
        c.addView(row)
    }

    protected fun slider(c: LinearLayout, label: String, get: () -> Int, set: (Int) -> Unit,
                         min: Int, max: Int, unit: String) {
        val box = LinearLayout(m).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(13), dp(16), dp(8))
        }
        val head = LinearLayout(m).apply { gravity = Gravity.CENTER_VERTICAL }
        head.addView(tv(label, 15f, th.text), LinearLayout.LayoutParams(0, -2, 1f))
        val valTv = tv("${get()}$unit", 13f, th.sub, true).apply {
            fontFeatureSettings = "tnum"
        }
        head.addView(valTv)
        val sb = SeekBar(m).apply {
            this.max = max - min
            progress = (get() - min).coerceIn(0, max - min)
            progressTintList = ColorStateList.valueOf(accent)
            progressBackgroundTintList = ColorStateList.valueOf(th.trackOff)
            thumbTintList = ColorStateList.valueOf(accent)
            splitTrack = false
            setPadding(dp(8), dp(8), dp(8), dp(4))
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, u: Boolean) {
                    val v = p + min
                    set(v); valTv.text = "$v$unit"; live()
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        }
        box.addView(head)
        box.addView(sb, LinearLayout.LayoutParams(-1, -2))
        c.addView(box)
    }

    protected fun colorRow(c: LinearLayout, label: String, get: () -> Int, set: (Int) -> Unit) {
        val cur = resolveColor(get())
        val row = LinearLayout(m).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(12))
            rowRipple(th, 0)
            setOnClickListener { ColorPicker(m, cfg).show(cur, label) { set(it); live(); refresh() } }
        }
        row.addView(tv(label, 15f, th.text), LinearLayout.LayoutParams(0, -2, 1f))
        val hex = tv(String.format("#%06X", cur and 0xFFFFFF), 12f, th.sub).apply {
            fontFeatureSettings = "tnum"
            setPadding(0, 0, dp(10), 0)
        }
        row.addView(hex)
        val sw = View(m).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(cur)
                setStroke(dp(1), th.lineStrong)
            }
        }
        row.addView(sw, LinearLayout.LayoutParams(dp(26), dp(26)))
        c.addView(row)
    }

    protected fun pickList(title: String, names: List<String>, cur: Int, onPick: (Int) -> Unit) {
        UiDialogs.pick(m, cfg, title, names, cur, onPick)
    }

    protected fun segmented(c: LinearLayout, label: String, opts: List<String>, curIdx: Int, onPick: (Int) -> Unit) {
        val wrap = LinearLayout(m).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(14))
        }
        wrap.addView(tv(label, 15f, th.text).apply { setPadding(0, 0, 0, dp(10)) })
        val track = LinearLayout(m).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(3), dp(3), dp(3), dp(3))
            background = roundedBg(th.cardAlt, 12f, d, th.line, 1f)
        }
        opts.forEachIndexed { i, opt ->
            val sel = i == curIdx
            val seg = tv(opt, 12.5f, if (sel) th.text else th.sub, sel).apply {
                gravity = Gravity.CENTER
                setPadding(dp(6), dp(8), dp(6), dp(8))
                background = if (sel) roundedBg(th.sel, 9f, d, th.lineStrong, 1f)
                    else rippleBg(Color.TRANSPARENT, th.ripple, 9f, d)
                setOnClickListener { if (!sel) onPick(i) }
            }
            track.addView(seg, LinearLayout.LayoutParams(0, -2, 1f))
        }
        wrap.addView(track, LinearLayout.LayoutParams(-1, -2))
        c.addView(wrap)
    }
}
