package com.example.tapzones

import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast

class SettingsPanel(private val a: Activity, private val cfg: Cfg,
                    private val store: GestureStore,
                    private val onApply: () -> Unit,
                    private val onResetZones: () -> Unit,
                    private val onAddGesture: () -> Unit,
                    private val onClocks: () -> Unit) : FrameLayout(a) {
    var onClose: (() -> Unit)? = null
    private val d = resources.displayMetrics.density
    private fun dp(v: Int) = (v * d).toInt()
    private var th = Th(true)
    private var accent = 0
    private val box = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }
    private val scroll = ScrollView(a).apply { isVerticalScrollBarEnabled = false }
    private val col = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }

    init {
        isClickable = true
        visibility = View.GONE
        scroll.addView(col)
        addView(box, LayoutParams(-1, -1))
    }

    private fun tv(t: String, sp: Float, color: Int, bold: Boolean = false) = TextView(a).apply {
        text = t; textSize = sp; setTextColor(color)
        typeface = if (bold) medium() else regular()
    }

    private fun sec(title: String) {
        col.addView(tv(title.uppercase(), 11.5f, th.sub, true).apply {
            letterSpacing = 0.08f
            setPadding(dp(20), dp(22), dp(20), dp(8))
        })
    }

    private fun group(): LinearLayout {
        val g = LinearLayout(a).apply {
            orientation = LinearLayout.VERTICAL
            background = roundedBg(th.card, 16f, d, th.line, 1f)
        }
        col.addView(g, LinearLayout.LayoutParams(-1, -2).apply { setMargins(dp(14), 0, dp(14), 0) })
        return g
    }

    private fun sep(g: LinearLayout, startDp: Int = 16) = g.addView(hairline(a, th, startDp, 16))

    private fun ask(title: String, msg: String, okText: String = "Confirm", destructive: Boolean = true, ok: () -> Unit) {
        UiDialogs.confirm(a, cfg, title, msg, okText, destructive, ok)
    }

    private fun toggle(g: LinearLayout, label: String, key: String, def: Boolean, sub: String = "",
                       rebuildAfter: Boolean = false) {
        var on = cfg.b(key, def)
        val sw = ToggleSwitch(a, on, accent, th)
        val row = LinearLayout(a).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(13), dp(14), dp(13))
            rowRipple(th, 0)
            setOnClickListener {
                on = !on
                cfg.set(key, on)
                sw.setChecked(on, true)
                onApply()
                if (rebuildAfter) postDelayed({ rebuild() }, 170)
            }
        }
        val textCol = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }
        textCol.addView(tv(label, 15f, th.text))
        if (sub.isNotEmpty()) textCol.addView(tv(sub, 12f, th.sub).apply { setPadding(0, dp(2), dp(8), 0) })
        row.addView(textCol, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(sw)
        g.addView(row)
    }

    private fun choice(g: LinearLayout, label: String, key: String, def: Int, opts: List<String>, vals: List<Int>,
                       rebuildAfter: Boolean = false) {
        val wrap = LinearLayout(a).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(14))
        }
        wrap.addView(tv(label, 15f, th.text).apply { setPadding(0, 0, 0, dp(10)) })
        val track = LinearLayout(a).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(3), dp(3), dp(3), dp(3))
            background = roundedBg(th.cardAlt, 12f, d, th.line, 1f)
        }
        val cur = cfg.i(key, def)
        opts.forEachIndexed { i, o ->
            val sel = vals[i] == cur
            val seg = tv(o, 12.5f, if (sel) th.text else th.sub, sel).apply {
                gravity = Gravity.CENTER
                setPadding(dp(6), dp(8), dp(6), dp(8))
                background = if (sel) roundedBg(th.sel, 9f, d, th.lineStrong, 1f)
                    else rippleBg(Color.TRANSPARENT, th.ripple, 9f, d)
                setOnClickListener {
                    if (!sel) {
                        cfg.set(key, vals[i])
                        onApply()
                        if (rebuildAfter) rebuild() else rebuild()
                    }
                }
            }
            track.addView(seg, LinearLayout.LayoutParams(0, -2, 1f))
        }
        wrap.addView(track, LinearLayout.LayoutParams(-1, -2))
        g.addView(wrap)
    }

    private fun slider(g: LinearLayout, label: String, key: String, def: Int, min: Int, max: Int, unit: String) {
        val wrap = LinearLayout(a).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(13), dp(16), dp(8))
        }
        val head = LinearLayout(a).apply { gravity = Gravity.CENTER_VERTICAL }
        head.addView(tv(label, 15f, th.text), LinearLayout.LayoutParams(0, -2, 1f))
        val valTv = tv("${cfg.i(key, def)}$unit", 13f, th.sub, true).apply { fontFeatureSettings = "tnum" }
        head.addView(valTv)
        val sb = SeekBar(a).apply {
            this.max = max - min
            progress = (cfg.i(key, def) - min).coerceIn(0, max - min)
            progressTintList = ColorStateList.valueOf(accent)
            progressBackgroundTintList = ColorStateList.valueOf(th.trackOff)
            thumbTintList = ColorStateList.valueOf(accent)
            splitTrack = false
            setPadding(dp(8), dp(8), dp(8), dp(4))
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, u: Boolean) {
                    val v = p + min
                    cfg.set(key, v); valTv.text = "$v$unit"; onApply()
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        }
        wrap.addView(head)
        wrap.addView(sb, LinearLayout.LayoutParams(-1, -2))
        g.addView(wrap)
    }

    private fun colors(g: LinearLayout, label: String, key: String, def: Int) {
        val cur = resolveColor(cfg.i(key, def))
        val row = LinearLayout(a).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(12))
            rowRipple(th, 0)
            setOnClickListener { ColorPicker(a, cfg).show(cur, label) { cfg.set(key, it); onApply(); rebuild() } }
        }
        row.addView(tv(label, 15f, th.text), LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(tv(String.format("#%06X", cur and 0xFFFFFF), 12f, th.sub).apply {
            fontFeatureSettings = "tnum"
            setPadding(0, 0, dp(10), 0)
        })
        val sw = View(a).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL; setColor(cur); setStroke(dp(1), th.lineStrong)
            }
        }
        row.addView(sw, LinearLayout.LayoutParams(dp(26), dp(26)))
        g.addView(row)
    }

    private fun navRow(g: LinearLayout, title: String, value: String = "", destructive: Boolean = false, onClick: () -> Unit) {
        val row = LinearLayout(a).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(14), dp(14), dp(14))
            rowRipple(th, 0)
            setOnClickListener { onClick() }
        }
        row.addView(tv(title, 15f, if (destructive) th.danger else th.text), LinearLayout.LayoutParams(0, -2, 1f))
        if (value.isNotEmpty()) {
            row.addView(tv(value, 13f, th.sub).apply { setPadding(dp(8), 0, dp(6), 0) })
        }
        if (!destructive) row.addView(ChevronView(a, th.sub), LinearLayout.LayoutParams(dp(14), dp(16)))
        g.addView(row)
    }

    private fun inlineAction(g: LinearLayout, title: String, accentText: Boolean = true, onClick: () -> Unit) {
        val row = tv(title, 14.5f, if (accentText) accent else th.text, true).apply {
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(13), dp(16), dp(13))
            rowRipple(th, 0)
            setOnClickListener { onClick() }
        }
        g.addView(row)
    }

    fun rebuild() {
        th = Th(cfg.b("dark", true)); accent = cfg.color("accent", 1)
        setBackgroundColor(th.base)
        val sy = scroll.scrollY
        box.removeAllViews(); col.removeAllViews()
        col.setPadding(0, dp(4), 0, sysBot(this) + dp(40))

        // Header
        val head = LinearLayout(a).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(20), sysTop(this@SettingsPanel) + dp(12), dp(16), dp(12))
        }
        head.addView(tv("Settings", 22f, th.text, true).apply { letterSpacing = -0.02f },
            LinearLayout.LayoutParams(0, -2, 1f))
        head.addView(tv("Done", 13.5f, textOn(accent), true).apply {
            gravity = Gravity.CENTER
            setPadding(dp(18), dp(8), dp(18), dp(8))
            background = rippleBg(accent, th.ripple, 20f, d)
            setOnClickListener { onClose?.invoke() }
        })
        box.addView(head)
        box.addView(hairline(a, th))
        box.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        // Appearance
        sec("Appearance")
        var g = group()
        toggle(g, "Dark theme", "dark", true, "True black OLED surfaces", rebuildAfter = true)
        sep(g)
        colors(g, "Accent color", "accent", 1)
        sep(g)
        navRow(g, "Clock & widgets") { onClocks() }

        // Background (contextual: only show solid color when Solid is active)
        sec("Background")
        g = group()
        val bgMode = cfg.i("bg_mode", 0)
        choice(g, "Source", "bg_mode", 0, listOf("Wallpaper", "Solid color"), listOf(0, 1), rebuildAfter = true)
        if (bgMode == 1) {
            sep(g)
            colors(g, "Color", "bg_color", 9)
        }
        sep(g)
        slider(g, if (bgMode == 0) "Wallpaper dim" else "Dim", "bg_dim", 0, 0, 80, "%")

        // Tap zones (contextual: only show zone color/opacity when visible or keep accessible)
        sec("Tap zones")
        g = group()
        toggle(g, "Show zones", "z_vis", false, "Keep outlines visible on the home screen", rebuildAfter = true)
        sep(g)
        colors(g, "Zone tint", "z_color", 1)
        sep(g)
        slider(g, "Zone opacity", "z_alpha", 25, 5, 60, "%")
        sep(g)
        slider(g, "Double-tap window", "dt_ms", 300, 150, 600, " ms")
        sep(g)
        toggle(g, "Haptics on launch", "z_vib", true)
        sep(g)
        navRow(g, "Delete all zones", destructive = true) {
            ask("Delete all zones?", "All tap zones across every screen will be removed.", "Delete", true) { onResetZones() }
        }

        // App drawer (contextual: hide extra options when disabled)
        sec("App drawer")
        g = group()
        toggle(g, "Swipe up for apps", "dr_on", true, rebuildAfter = true)
        if (cfg.b("dr_on", true)) {
            sep(g)
            choice(g, "Grid columns", "dr_cols", 4, listOf("3", "4", "5"), listOf(3, 4, 5))
            sep(g)
            slider(g, "Icon size", "dr_icon", 56, 36, 80, " dp")
            sep(g)
            toggle(g, "Show labels", "dr_names", true)
            toggle(g, "Open keyboard automatically", "dr_kb", true)
            sep(g)
            slider(g, "Backdrop opacity", "dr_dim", 90, 40, 100, "%")
        }
        val hiddenCount = cfg.hidden().size
        if (hiddenCount > 0) {
            sep(g)
            navRow(g, "Restore hidden apps", "$hiddenCount hidden") {
                cfg.setHidden(emptySet())
                Toast.makeText(a, "Hidden apps restored", Toast.LENGTH_SHORT).show()
                rebuild()
            }
        }

        // Screens
        sec("Screens")
        g = group()
        toggle(g, "Swipe between screens", "pg_on", true, rebuildAfter = true)
        if (cfg.b("pg_on", true)) {
            sep(g)
            val fxIdx = cfg.i("fx", 0).coerceIn(0, Fx.NAMES.size - 1)
            navRow(g, "Transition", Fx.NAMES[fxIdx]) {
                UiDialogs.pick(a, cfg, "Screen transition", Fx.NAMES, fxIdx) { i ->
                    cfg.set("fx", i); onApply(); rebuild()
                }
            }
            sep(g)
            slider(g, "Speed", "pg_ms", 280, 150, 500, " ms")
            sep(g)
            toggle(g, "Page indicator", "dots_on", true)
        }

        // Draw gestures (contextual: hide stroke & list when disabled)
        sec("Gestures")
        g = group()
        toggle(g, "Swipe down for notifications", "sd_on", true)
        sep(g)
        toggle(g, "Draw shapes to launch", "g_on", true, rebuildAfter = true)
        if (cfg.b("g_on", true)) {
            sep(g)
            toggle(g, "Show stroke while drawing", "g_show", true, rebuildAfter = true)
            if (cfg.b("g_show", true)) {
                sep(g)
                colors(g, "Stroke color", "g_color", 1)
            }
            sep(g)
            choice(g, "Match accuracy", "g_acc", 1, listOf("Strict", "Normal", "Relaxed"), listOf(0, 1, 2))
            if (store.list.isNotEmpty()) {
                val strokeColor = cfg.color("g_color", 1)
                store.list.forEachIndexed { i, gs ->
                    sep(g, 64)
                    val row = LinearLayout(a).apply {
                        gravity = Gravity.CENTER_VERTICAL
                        setPadding(dp(16), dp(10), dp(14), dp(10))
                    }
                    row.addView(GestureThumbView(a, gs.temps.firstOrNull(), strokeColor, th),
                        LinearLayout.LayoutParams(dp(38), dp(38)))
                    val info = LinearLayout(a).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(dp(12), 0, dp(8), 0)
                    }
                    info.addView(tv(appLabel(a, gs.pkg), 14.5f, th.text, true))
                    info.addView(tv("Gesture ${i + 1}", 12f, th.sub))
                    row.addView(info, LinearLayout.LayoutParams(0, -2, 1f))
                    row.addView(tv("Remove", 12.5f, th.danger, true).apply {
                        setPadding(dp(12), dp(8), dp(12), dp(8))
                        background = rippleBg(Color.TRANSPARENT, th.ripple, 10f, d)
                        setOnClickListener {
                            ask("Remove gesture?", "This shape will no longer launch ${appLabel(a, gs.pkg)}.", "Remove", true) {
                                store.remove(i); rebuild()
                            }
                        }
                    })
                    g.addView(row)
                }
            }
            sep(g)
            inlineAction(g, "+ Record new gesture") { onAddGesture() }
        }

        // Hold timing
        sec("Hold timing")
        g = group()
        slider(g, "Edit mode", "hold_edit", 1000, 500, 2000, " ms")
        sep(g)
        slider(g, "Settings", "hold_set", 5000, 2000, 8000, " ms")

        // Reset
        sec("Reset")
        g = group()
        navRow(g, "Reset all settings", destructive = true) {
            ask("Reset settings?", "Every preference returns to its default value. Your zones and gestures stay intact.", "Reset", true) {
                cfg.resetAll(); onApply(); rebuild()
            }
        }

        // Subtle indie footer
        col.addView(tv("ZoneX  ·  Fully offline  ·  Hold longer on home for more", 11.5f, th.sub).apply {
            gravity = Gravity.CENTER
            setPadding(dp(20), dp(22), dp(20), dp(8))
        })

        scroll.post { scroll.scrollTo(0, sy) }
    }
}
