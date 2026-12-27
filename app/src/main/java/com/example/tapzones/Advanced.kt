package com.example.tapzones

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Toast

class Bars(ctx: Context, private val data: IntArray, private val accent: Int, private val th: Th) : View(ctx) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onDraw(c: Canvas) {
        val d = resources.displayMetrics.density
        val w = width.toFloat(); val h = height - 20 * d
        val mx = maxOf(1, data.max())
        val peak = data.indices.maxByOrNull { data[it] } ?: -1
        val bw = w / data.size
        // baseline hairline
        p.color = th.line
        c.drawRect(0f, h, w, h + 1 * d, p)
        for (i in data.indices) {
            val bh = if (data[i] == 0) 2 * d else maxOf(4 * d, (h - 4 * d) * data[i] / mx)
            p.color = when {
                data[i] == 0 -> th.trackOff
                i == peak -> accent
                else -> withAlpha(accent, 110)
            }
            c.drawRoundRect(i * bw + bw * 0.2f, h - bh, (i + 1) * bw - bw * 0.2f, h, 2.5f * d, 2.5f * d, p)
        }
        p.color = th.sub; p.textSize = 10 * d; p.textAlign = Paint.Align.CENTER; p.typeface = regular()
        for (i in listOf(0, 6, 12, 18, 23)) c.drawText(i.toString(), i * bw + bw / 2, height.toFloat() - 4 * d, p)
    }
}

class AdvancedPanel(m: MainActivity) : PanelBase(m) {
    private val stack = ArrayList<Pair<String, (LinearLayout) -> Unit>>()
    private val box = LinearLayout(m).apply { orientation = LinearLayout.VERTICAL }
    private val scroll = ScrollView(m).apply { isVerticalScrollBarEnabled = false }
    private val col = LinearLayout(m).apply { orientation = LinearLayout.VERTICAL }
    private var range = 1
    val isOpen get() = visibility == View.VISIBLE

    init { isClickable = true; visibility = View.GONE; scroll.addView(col); addView(box, LayoutParams(-1, -1)) }

    fun open() {
        stack.clear()
        stack.add("Advanced" to { c: LinearLayout -> menu(c) })
        visibility = View.VISIBLE
        render(false)
    }

    fun close() { visibility = View.GONE; stack.clear() }

    fun back() { if (stack.size > 1) { stack.removeAt(stack.size - 1); render(false) } else close() }

    private fun push(title: String, b: (LinearLayout) -> Unit) { stack.add(title to b); render(false) }

    override fun refresh() = render(true)

    private fun render(keep: Boolean) {
        themeUp()
        val sy = scroll.scrollY
        box.removeAllViews(); col.removeAllViews()
        col.setPadding(0, dp(4), 0, sysBot(this) + dp(40))
        box.addView(headerBar(stack.last().first, if (stack.size > 1) "Back" else "Done") { back() })
        box.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        stack.last().second(col)
        scroll.post { scroll.scrollTo(0, if (keep) sy else 0) }
    }

    // ---------------- main menu ----------------
    private fun menu(c: LinearLayout) {
        note(c, "Optional extras for layout, privacy, and usage insight.")
        sec(c, "Personalize")
        var g = group(c)
        item(g, "Clocks & widgets", "Built-in clocks, cards, and app widgets") { push("Clocks & widgets") { clocks(it) } }
        div(g)
        item(g, "Screen backgrounds", "Override wallpaper per screen") { push("Screen backgrounds") { looks(it) } }
        div(g)
        item(g, "Looks & schedule", "Save presets and auto-switch day/night") { push("Looks & schedule") { presets(it) } }

        sec(c, "Privacy & data")
        g = group(c)
        item(g, "PIN lock", if (cfg.hasPin()) "Enabled" else "Not set") { push("PIN lock") { security(it) } }
        div(g)
        item(g, "Hidden apps vault", "${cfg.hidden().size} hidden") { push("Hidden apps vault") { vault(it) } }
        div(g)
        item(g, "Usage stats", "See what you open most") { push("Usage stats") { statsScreen(it) } }
        div(g)
        item(g, "Backup & restore", "Export or import a JSON snapshot") { push("Backup & restore") { backup(it) } }
    }

    // ---------------- clocks ----------------
    private fun nameOf(w: Widget) = if (w.type == 0) ClockStyles.NAMES[w.style.coerceIn(0, ClockStyles.NAMES.size - 1)]
        else if (w.type == 1) "Battery card" else "Date card"

    private fun clocks(c: LinearLayout) {
        note(c, "Tap an item to customize. Move and resize items in edit mode.")
        if (m.look.widgets.isNotEmpty()) {
            sec(c, "Placed")
            val g = group(c)
            m.look.widgets.forEachIndexed { idx, w ->
                if (idx > 0) div(g)
                item(g, nameOf(w), "Screen ${w.page + 1}") { m.editor.open(w) }
            }
        }
        sec(c, "Add to current screen")
        val g2 = group(c)
        item(g2, "Clock", "${ClockStyles.NAMES.size} styles") { m.pickStyle { s -> m.zv.addWidget(0, s); refresh() } }
        div(g2)
        item(g2, "Battery card", "Minimal circular percentage") { m.zv.addWidget(1, 0); refresh() }
        div(g2)
        item(g2, "Date card", "Day, date, and month") { m.zv.addWidget(2, 0); refresh() }
        div(g2)
        item(g2, "Android app widget", "From installed apps") { m.picker.open() }
    }

    // ---------------- screen looks ----------------
    private val MODES = listOf("Wallpaper", "Solid color", "Gradient")

    private fun looks(c: LinearLayout) {
        note(c, "Set a custom background override for individual screens.")
        sec(c, "Screens")
        val g = group(c)
        val count = m.zv.contentPages()
        for (i in 0 until count) {
            if (i > 0) div(g)
            item(g, "Screen ${i + 1}", "", MODES[m.look.page(i).mode.coerceIn(0, 2)]) {
                push("Screen ${i + 1}") { pageLook(it, i) }
            }
        }
    }

    private fun pageLook(c: LinearLayout, i: Int) {
        val pl = m.look.page(i)
        sec(c, "Background")
        val g = group(c)
        segmented(g, "Style", MODES, pl.mode.coerceIn(0, 2)) {
            pl.mode = it; m.zv.persistLook(); refresh()
        }
        if (pl.mode >= 1) {
            div(g)
            colorRow(g, if (pl.mode == 2) "Top color" else "Color", { pl.c1 }, { pl.c1 = it; m.zv.persistLook() })
        }
        if (pl.mode == 2) {
            div(g)
            colorRow(g, "Bottom color", { pl.c2 }, { pl.c2 = it; m.zv.persistLook() })
        }
        div(g)
        slider(g, "Dim", { pl.dim }, { pl.dim = it; m.zv.persistLook() }, 0, 80, "%")
    }

    // ---------------- security ----------------
    private fun security(c: LinearLayout) {
        if (!cfg.hasPin()) {
            note(c, "Protect edit mode, settings, or this menu with a 4–6 digit PIN. Forgetting it requires erasing app data.")
            button(c, "Set PIN") { m.askNewPin { pin -> cfg.setPin(pin); refresh() } }
            return
        }
        sec(c, "Require PIN for")
        var g = group(c)
        toggle(g, "Edit mode", "", { cfg.b("lock_edit", false) }, { cfg.set("lock_edit", it) })
        div(g)
        toggle(g, "Settings", "", { cfg.b("lock_set", true) }, { cfg.set("lock_set", it) })
        div(g)
        toggle(g, "Advanced menu", "", { cfg.b("lock_adv", true) }, { cfg.set("lock_adv", it) })

        sec(c, "Manage")
        g = group(c)
        item(g, "Change PIN", "") {
            m.askPin("Current PIN", false) { cur ->
                if (cfg.checkPin(cur)) m.askNewPin { pin -> cfg.setPin(pin); refresh() }
                else Toast.makeText(m, "Wrong PIN", Toast.LENGTH_SHORT).show()
            }
        }
        div(g)
        item(g, "Remove PIN", "", destructive = true) {
            m.askPin("Current PIN", false) { cur ->
                if (cfg.checkPin(cur)) { cfg.setPin(null); refresh() }
                else Toast.makeText(m, "Wrong PIN", Toast.LENGTH_SHORT).show()
            }
        }
        note(c, "This prevents casual changes. It does not encrypt app data.")
    }

    // ---------------- vault ----------------
    private fun vault(c: LinearLayout) {
        note(c, "Long-press an app in the drawer to hide it. Hidden apps still launch from tap zones.")
        sec(c, "Access")
        val g = group(c)
        item(g, "Hidden apps", "", "${cfg.hidden().size}") { m.showVault() }
        div(g)
        val w = cfg.s("vault_word", "")
        item(g, "Secret search word", "Type it in the drawer search bar to open the vault", if (w.isEmpty()) "None" else "••••") {
            m.askText("Secret word", w) { t -> cfg.setS("vault_word", t.trim()); refresh() }
        }
    }

    // ---------------- stats ----------------
    private fun statsScreen(c: LinearLayout) {
        val st = m.stats
        val segWrap = LinearLayout(m).apply {
            setPadding(dp(14), dp(14), dp(14), dp(4))
        }
        val track = LinearLayout(m).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(3), dp(3), dp(3), dp(3))
            background = roundedBg(th.card, 12f, d, th.line, 1f)
        }
        listOf("Today", "7 days", "All time").forEachIndexed { i, s ->
            val sel = range == i
            track.addView(tv(s, 12.5f, if (sel) th.text else th.sub, sel).apply {
                gravity = Gravity.CENTER
                setPadding(dp(8), dp(8), dp(8), dp(8))
                background = if (sel) roundedBg(th.sel, 9f, d, th.lineStrong, 1f)
                    else rippleBg(0, th.ripple, 9f, d)
                setOnClickListener { range = i; refresh() }
            }, LinearLayout.LayoutParams(0, -2, 1f))
        }
        segWrap.addView(track, LinearLayout.LayoutParams(-1, -2))
        c.addView(segWrap)

        val days = when (range) { 0 -> 1; 1 -> 7; else -> 0 }
        val top = st.top(days, 8)
        val total = st.top(days, 100000).sumOf { it.second }
        sec(c, "Launches ($total)")
        val g = group(c)
        if (top.isEmpty()) {
            g.addView(tv("No launches recorded for this period.", 13.5f, th.sub).apply {
                setPadding(dp(16), dp(18), dp(16), dp(18))
            })
        } else {
            val mx = top[0].second
            top.forEachIndexed { idx, (pkg, n) ->
                if (idx > 0) div(g)
                val r = LinearLayout(m).apply {
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(16), dp(11), dp(16), dp(11))
                }
                r.addView(tv(appLabel(m, pkg), 14f, th.text), LinearLayout.LayoutParams(dp(116), -2))
                val barWrap = LinearLayout(m).apply {
                    background = roundedBg(th.trackOff, 4f, d)
                    layoutParams = LinearLayout.LayoutParams(0, dp(7), 1f)
                }
                val bar = View(m).apply { background = roundedBg(accent, 4f, d) }
                barWrap.addView(bar, LinearLayout.LayoutParams(0, -1, n.toFloat()))
                if (mx > n) barWrap.addView(View(m), LinearLayout.LayoutParams(0, -1, (mx - n).toFloat()))
                r.addView(barWrap)
                r.addView(tv(n.toString(), 12.5f, th.sub, true).apply {
                    fontFeatureSettings = "tnum"
                    gravity = Gravity.END
                    setPadding(dp(10), 0, 0, 0)
                }, LinearLayout.LayoutParams(dp(36), -2))
                g.addView(r)
            }
        }

        val src = st.sources()
        sec(c, "By source (all time)")
        val sg = group(c)
        val sRow = LinearLayout(m).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(12), dp(14), dp(12), dp(14))
        }
        listOf("Zones" to (src["zone"] ?: 0), "Shapes" to (src["shape"] ?: 0), "Drawer" to (src["list"] ?: 0)).forEach { (lbl, cnt) ->
            val cell = LinearLayout(m).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
            cell.addView(tv(cnt.toString(), 20f, th.text, true).apply { fontFeatureSettings = "tnum" })
            cell.addView(tv(lbl, 11.5f, th.sub).apply { setPadding(0, dp(2), 0, 0) })
            sRow.addView(cell, LinearLayout.LayoutParams(0, -2, 1f))
        }
        sg.addView(sRow)

        val hrs = st.hours()
        sec(c, "Activity by hour")
        val hg = group(c)
        hg.addView(Bars(m, hrs, accent, th), LinearLayout.LayoutParams(-1, dp(120)).apply {
            setMargins(dp(12), dp(14), dp(12), dp(8))
        })
        val best = hrs.indices.maxByOrNull { hrs[it] } ?: 0
        if (hrs[best] > 0) {
            hg.addView(tv("Peak hour: $best:00 – ${(best + 1) % 24}:00", 12f, th.sub).apply {
                setPadding(dp(16), 0, dp(16), dp(12))
            })
        }

        button(c, "Clear stats", destructive = true) {
            UiDialogs.confirm(m, cfg, "Clear usage stats?", "All launch counts and hourly history will be deleted.", "Clear", true) {
                st.reset(); refresh()
            }
        }
    }

    // ---------------- presets ----------------
    private fun presets(c: LinearLayout) {
        note(c, "Presets store clocks, backgrounds, colors, and transitions. Tap zones are never modified.")
        button(c, "Save current look") {
            m.askText("Name this look", "") { n -> if (n.isNotBlank()) { m.savePreset(n.trim()); refresh() } }
        }
        val names = m.presetNames()
        if (names.isNotEmpty()) {
            sec(c, "Saved looks")
            val g = group(c)
            names.forEachIndexed { idx, n ->
                if (idx > 0) div(g)
                val badge = listOfNotNull(
                    if (cfg.s("p_day", "") == n) "Day" else null,
                    if (cfg.s("p_night", "") == n) "Night" else null
                ).joinToString(" · ")
                item(g, n, "", badge) {
                    UiDialogs.menu(m, cfg, n, listOf("Apply now", "Set as day look", "Set as night look", "Delete")) { i ->
                        when (i) {
                            0 -> m.applyPreset(n)
                            1 -> cfg.setS("p_day", n)
                            2 -> cfg.setS("p_night", n)
                            else -> m.deletePreset(n)
                        }
                        refresh()
                    }
                }
            }
        }
        sec(c, "Schedule")
        val g2 = group(c)
        toggle(g2, "Auto-switch day & night", "", { cfg.b("auto_on", false) }, { cfg.set("auto_on", it) })
        if (cfg.b("auto_on", false)) {
            div(g2)
            slider(g2, "Night starts", { cfg.i("auto_start", 22) }, { cfg.set("auto_start", it) }, 0, 23, ":00")
            div(g2)
            slider(g2, "Night ends", { cfg.i("auto_end", 6) }, { cfg.set("auto_end", it) }, 0, 23, ":00")
        }
    }

    // ---------------- backup ----------------
    private fun backup(c: LinearLayout) {
        note(c, "Includes zones, shapes, looks, settings, and stats. Your PIN is excluded for safety.")
        sec(c, "Snapshot")
        var g = group(c)
        item(g, "Export backup", "Save as JSON file") { m.exportBackup() }
        div(g)
        item(g, "Restore backup", "Replace current layout and settings") {
            UiDialogs.confirm(m, cfg, "Restore backup?", "Your current zones and preferences will be overwritten.", "Restore", true) {
                m.importBackup()
            }
        }
        sec(c, "Danger zone")
        g = group(c)
        item(g, "Erase all app data", "Resets everything including PIN", destructive = true) {
            UiDialogs.confirm(m, cfg, "Erase everything?", "Zones, shapes, looks, stats, settings, and your PIN will be permanently deleted.", "Erase", true) {
                m.wipeAll()
            }
        }
    }
}

class WidgetEditor(m: MainActivity) : PanelBase(m) {
    private var w: Widget? = null
    private var preview: View? = null
    private val box = LinearLayout(m).apply { orientation = LinearLayout.VERTICAL }
    private val scroll = ScrollView(m).apply { isVerticalScrollBarEnabled = false }
    private val col = LinearLayout(m).apply { orientation = LinearLayout.VERTICAL }

    init { isClickable = true; visibility = View.GONE; scroll.addView(col); addView(box, LayoutParams(-1, -1)) }

    fun open(widget: Widget) { w = widget; visibility = View.VISIBLE; render(false) }
    fun close() { visibility = View.GONE; m.zv.persistLook() }

    override fun refresh() = render(true)
    override fun live() { m.zv.persistLook(); preview?.invalidate() }

    private fun render(keep: Boolean) {
        val wd = w ?: return
        themeUp()
        val sy = scroll.scrollY
        box.removeAllViews(); col.removeAllViews()
        col.setPadding(0, dp(4), 0, sysBot(this) + dp(40))
        box.addView(headerBar(if (wd.type == 0) "Clock" else if (wd.type == 1) "Battery card" else "Date card", "Done") { close() })
        val pv = ClockPreview(m, wd) { m.zv.batt }
        preview = pv
        box.addView(pv, LinearLayout.LayoutParams(-1, dp(176)).apply { setMargins(dp(14), dp(14), dp(14), dp(6)) })
        box.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val c = col
        if (wd.type == 0) {
            sec(c, "Style")
            val g = group(c)
            item(g, "Clock style", "", ClockStyles.NAMES[wd.style.coerceIn(0, ClockStyles.NAMES.size - 1)]) {
                m.pickStyle { s -> wd.style = s; ClockStyles.defaults(wd); ClockStyles.resize(wd, d); live(); refresh() }
            }
            div(g)
            item(g, "Font", "", ClockStyles.FONTS[wd.font.coerceIn(0, ClockStyles.FONTS.size - 1)]) {
                pickList("Font", ClockStyles.FONTS, wd.font) { wd.font = it; live(); refresh() }
            }
            if (wd.style == 6 || wd.style == 11 || wd.style == 3) {
                div(g)
                item(g, "Dial marks", "", ClockStyles.TICKS[wd.ticks.coerceIn(0, ClockStyles.TICKS.size - 1)]) {
                    pickList("Dial marks", ClockStyles.TICKS, wd.ticks) { wd.ticks = it; live(); refresh() }
                }
            }
        }

        sec(c, "Colors")
        var g = group(c)
        colorRow(g, "Primary", { wd.c1 }, { wd.c1 = it })
        div(g)
        colorRow(g, "Accent", { wd.c2 }, { wd.c2 = it })
        div(g)
        colorRow(g, "Card / fill", { wd.cb }, { wd.cb = it })

        sec(c, "Display")
        g = group(c)
        if (wd.type == 0) {
            toggle(g, "24-hour time", "", { wd.h24 }, { wd.h24 = it })
            div(g)
            toggle(g, "Show seconds", "", { wd.sec }, { wd.sec = it })
            div(g)
            if (!wd.h24) {
                toggle(g, "Show AM / PM", "", { wd.ampm }, { wd.ampm = it })
                div(g)
            }
            toggle(g, "Show date", "", { wd.date }, { wd.date = it })
            div(g)
            toggle(g, "Show battery", "", { wd.batt }, { wd.batt = it })
            div(g)
        }
        toggle(g, "Text shadow", "", { wd.shadow }, { wd.shadow = it })
        div(g)
        slider(g, "Card opacity", { wd.alpha }, { wd.alpha = it }, 0, 100, "%")
        div(g)
        slider(g, "Stroke weight", { wd.thick }, { wd.thick = it }, 1, 12, "")

        if (wd.type != 0) {
            sec(c, "Typography")
            g = group(c)
            item(g, "Font", "", ClockStyles.FONTS[wd.font.coerceIn(0, ClockStyles.FONTS.size - 1)]) {
                pickList("Font", ClockStyles.FONTS, wd.font) { wd.font = it; live(); refresh() }
            }
        }

        note(c, "Use edit mode on the home screen to move or resize.")
        button(c, "Delete widget", destructive = true) {
            UiDialogs.confirm(m, cfg, "Delete widget?", "This widget will be removed from its screen.", "Delete", true) {
                m.zv.deleteWidget(wd); close()
            }
        }
        scroll.post { scroll.scrollTo(0, if (keep) sy else 0) }
    }
}
