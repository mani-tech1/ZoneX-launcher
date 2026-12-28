package com.example.tapzones

import android.Manifest
import android.app.Activity
import android.app.WallpaperManager
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.os.Build
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.os.BatteryManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

class MainActivity : Activity() {
    lateinit var cfg: Cfg
    lateinit var zv: ZoneView
    lateinit var look: Look
    lateinit var stats: Stats
    lateinit var editor: WidgetEditor
    private lateinit var bMore: TextView
    private lateinit var barRow: LinearLayout
    lateinit var advanced: AdvancedPanel
    private lateinit var store: GestureStore
    private lateinit var top: LinearLayout
    private lateinit var panel: LinearLayout
    private lateinit var hint: TextView
    private lateinit var tvPage: TextView
    private lateinit var bPrev: TextView
    private lateinit var bNext: TextView
    private lateinit var bAddZ: TextView
    private lateinit var bAddW: TextView
    private lateinit var bClear: TextView
    private lateinit var bDone: TextView
    private lateinit var bHide: TextView
    private lateinit var bDbl: LinearLayout
    private lateinit var bSgl: LinearLayout
    private lateinit var bNorm: LinearLayout
    private lateinit var vDbl: TextView
    private lateinit var vSgl: TextView
    private lateinit var vNorm: TextView
    private lateinit var bDel: TextView
    private lateinit var bWid: TextView
    private lateinit var bWdel: TextView
    private lateinit var bNatDel: TextView
    private lateinit var bNatCfg: TextView
    private lateinit var dTop1: View
    private lateinit var dTop2: View
    private lateinit var dBot1: View
    private lateinit var dBot2: View
    private lateinit var dBot3: View
    lateinit var awm: AppWidgetManager
    lateinit var host: ZHost
    lateinit var nativeLayer: NativeLayer
    lateinit var picker: AppWidgetPicker
    private lateinit var bShow: TextView
    private lateinit var bDone2: TextView
    private var collapsed = false
    private lateinit var dimView: View
    private lateinit var drawer: DrawerPanel
    private lateinit var settings: SettingsPanel
    private lateinit var recorder: RecorderPanel
    private lateinit var surprise: SurpriseView

    private val h = Handler(Looper.getMainLooper())
    private var ticks = 0
    private var lastAuto = ""
    private val tick = object : Runnable {
        override fun run() {
            zv.batt = readBattery()
            zv.invalidate()
            if (ticks % 60 == 0) checkAuto()
            ticks++
            h.postDelayed(this, 1000)
        }
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun df() = resources.displayMetrics.density
    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
    private fun launchPkg(pkg: String, src: String) {
        val i = packageManager.getLaunchIntentForPackage(pkg)
        if (i != null) { stats.hit(pkg, src); startActivity(i, launchOptions(this)) }
        else { drawer.close(); toast("App not found") }
    }

    private fun pillBtn(t: String, f: () -> Unit) = TextView(this).apply {
        text = t; textSize = 13f; typeface = medium(); gravity = Gravity.CENTER
        setPadding(dp(14), dp(10), dp(14), dp(10))
        setOnClickListener { f() }
    }

    private fun assignRow(label: String, onClick: () -> Unit): Pair<LinearLayout, TextView> {
        val valTv = TextView(this).apply { textSize = 13.5f; typeface = regular(); setPadding(dp(8), 0, dp(6), 0) }
        val row = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(12), dp(12), dp(12))
            setOnClickListener { onClick() }
        }
        row.addView(TextView(this).apply { text = label; textSize = 14.5f; typeface = medium() },
            LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(valTv)
        return row to valTv
    }

    private fun styleEditChrome() {
        val th = Th(cfg.b("dark", true))
        val accent = cfg.color("accent", 1)
        val d = df()

        top.background = roundedBg(th.glass, 20f, d, th.lineStrong, 1f)
        panel.background = roundedBg(th.glass, 20f, d, th.lineStrong, 1f)
        tvPage.setTextColor(th.text)
        hint.setTextColor(th.sub)

        for (b in listOf(bMore, bPrev, bNext, bAddZ, bAddW)) {
            b.setTextColor(th.text)
            b.background = rippleBg(th.cardAlt, th.ripple, 12f, d, th.line, 1f)
        }
        bClear.setTextColor(th.danger)
        bClear.background = rippleBg(th.cardAlt, th.ripple, 12f, d, th.line, 1f)
        for (b in listOf(bDone, bDone2)) {
            b.setTextColor(textOn(accent))
            b.background = rippleBg(accent, th.ripple, 14f, d)
        }
        bShow.setTextColor(th.text)
        bShow.background = rippleBg(th.glass, th.ripple, 18f, d, th.lineStrong, 1f)
        bHide.setTextColor(th.sub)
        bHide.background = rippleBg(Color.TRANSPARENT, th.ripple, 10f, d)

        for (row in listOf(bSgl, bDbl, bNorm)) {
            (row.getChildAt(0) as TextView).setTextColor(th.text)
            (row.getChildAt(1) as TextView).setTextColor(th.sub)
            row.background = rippleBg(Color.TRANSPARENT, th.ripple, 12f, d)
        }
        bWid.setTextColor(th.text)
        bWid.background = rippleBg(th.cardAlt, th.ripple, 12f, d, th.line, 1f)
        bNatCfg.setTextColor(th.text)
        bNatCfg.background = rippleBg(th.cardAlt, th.ripple, 12f, d, th.line, 1f)
        for (b in listOf(bDel, bWdel, bNatDel)) {
            b.setTextColor(th.danger)
            b.background = rippleBg(th.cardAlt, th.ripple, 12f, d, withAlpha(th.danger, 80), 1f)
        }
        for (dv in listOf(dTop1, dTop2, dBot1, dBot2, dBot3)) dv.setBackgroundColor(th.line)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT

        cfg = Cfg(this)
        look = Look(this)
        stats = Stats(this)
        store = GestureStore(this)
        if (look.isNew()) makeDefaultClock()

        val root = FrameLayout(this)
        dimView = View(this)
        root.addView(dimView, FrameLayout.LayoutParams(-1, -1))

        zv = ZoneView(this, cfg, store, look, stats)
        root.addView(zv, FrameLayout.LayoutParams(-1, -1))
        awm = AppWidgetManager.getInstance(this)
        host = ZHost(this)
        nativeLayer = NativeLayer(this)
        root.addView(nativeLayer, FrameLayout.LayoutParams(-1, -1))

        // Collapsible toolbar: a small arrow that unfolds the actions left to right
        top = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(6), dp(6), dp(6), dp(6))
            visibility = View.GONE
        }
        bMore = pillBtn(">") { barOpen = !barOpen; showBar() }.apply { textSize = 18f }
        top.addView(bMore, LinearLayout.LayoutParams(dp(44), -2))
        barRow = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; visibility = View.GONE }
        bPrev = pillBtn("\u2039") { zv.goTo(zv.cur() - 1) }
        tvPage = TextView(this).apply { textSize = 12f; typeface = medium(); setPadding(dp(6), 0, dp(6), 0) }
        bNext = pillBtn("\u203A") { zv.goTo(zv.cur() + 1) }
        bAddZ = pillBtn("+ Zone") { zv.addZone() }
        bAddW = pillBtn("+ Widget") {
            UiDialogs.menu(this, cfg, "Add widget", listOf("Clock…", "Battery card", "Date card", "App widget…")) { i ->
                when (i) {
                    0 -> pickStyle { s -> zv.addWidget(0, s) }
                    1 -> zv.addWidget(1, 0)
                    2 -> zv.addWidget(2, 0)
                    else -> picker.open()
                }
            }
        }
        bClear = pillBtn("Clear") {
            UiDialogs.confirm(this, cfg, "Clear everything?", "Delete every zone and widget on all screens?", "Clear", true) {
                zv.resetEverything()
            }
        }
        bDone = pillBtn("Done") { zv.setEditMode(false) }
        for (v in listOf<View>(bAddZ, bAddW, bClear, bDone, bPrev, tvPage, bNext))
            barRow.addView(v, LinearLayout.LayoutParams(-2, -2).apply { leftMargin = dp(6) })
        top.addView(android.widget.HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(barRow)
        }, LinearLayout.LayoutParams(-2, -2))
        dTop1 = View(this); dTop2 = View(this)
        root.addView(top, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.START).apply {
            setMargins(dp(10), dp(36), dp(10), 0)
        })

        // Floating glass bottom inspector for edit mode
        panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(12))
            visibility = View.GONE
        }
        val panelHead = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        hint = TextView(this).apply {
            textSize = 13f; typeface = regular()
            text = "Tap to select · Drag to move · Pull corners to resize"
            setPadding(dp(6), dp(4), dp(6), dp(4))
        }
        bHide = pillBtn("Hide") { collapsed = true; refreshUi() }.apply {
            textSize = 12.5f; setPadding(dp(12), dp(6), dp(12), dp(6))
        }
        panelHead.addView(hint, LinearLayout.LayoutParams(0, -2, 1f))
        panelHead.addView(bHide)
        panel.addView(panelHead)

        val pSgl = assignRow("Single Tap") {
            choose { p -> zv.sel?.let { it.sgl = p; if (p != null) { it.dbl = null; it.app = null } } }
        }
        bSgl = pSgl.first; vSgl = pSgl.second
        val pDbl = assignRow("Double Tap") {
            choose { p -> zv.sel?.let { it.dbl = p; if (p != null) { it.sgl = null; it.app = null } } }
        }
        bDbl = pDbl.first; vDbl = pDbl.second
        val pNorm = assignRow("Normal App") {
            choose { p -> zv.sel?.let { it.app = p; if (p != null) { it.sgl = null; it.dbl = null } } }
        }
        bNorm = pNorm.first; vNorm = pNorm.second

        dBot1 = View(this)
        dBot2 = View(this)
        dBot3 = View(this)
        bDel = pillBtn("Delete zone") { zv.deleteSelected() }
        bWid = pillBtn("Customize widget") { zv.selW?.let { editor.open(it) } }
        bWdel = pillBtn("Delete widget") { zv.deleteSelected() }
        bNatCfg = pillBtn("Widget settings") { zv.selN?.let { configureNative(it) } }
        bNatDel = pillBtn("Remove app widget") { zv.deleteSelected() }

        panel.addView(dBot1, LinearLayout.LayoutParams(-1, dp(1).coerceAtLeast(1)).apply { setMargins(dp(4), dp(4), dp(4), dp(2)) })
        panel.addView(bSgl)
        panel.addView(dBot2, LinearLayout.LayoutParams(-1, dp(1).coerceAtLeast(1)).apply { setMargins(dp(12), 0, dp(12), 0) })
        panel.addView(bDbl)
        panel.addView(dBot3, LinearLayout.LayoutParams(-1, dp(1).coerceAtLeast(1)).apply { setMargins(dp(12), 0, dp(12), 0) })
        panel.addView(bNorm)
        for (b in listOf(bDel, bWid, bWdel, bNatCfg, bNatDel)) {
            panel.addView(b, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        }
        root.addView(panel, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM).apply {
            setMargins(dp(12), 0, dp(12), dp(20))
        })

        bShow = pillBtn("Options") { collapsed = false; refreshUi() }.apply {
            visibility = View.GONE
            setPadding(dp(22), dp(11), dp(22), dp(11))
        }
        root.addView(bShow, FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply { bottomMargin = dp(24) })
        bDone2 = pillBtn("Done") { zv.setEditMode(false) }.apply {
            visibility = View.GONE
            setPadding(dp(20), dp(10), dp(20), dp(10))
        }
        root.addView(bDone2, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.END).apply { topMargin = dp(36); rightMargin = dp(12) })

        drawer = DrawerPanel(this, cfg,
            { pkg -> launchPkg(pkg, "list") },
            { pkg -> drawer.close(); guard("lock_edit", false) { zv.setEditMode(true); zv.addZone(pkg) } },
            { drawer.close(); guard("lock_adv", true) { showVault() } })
        root.addView(drawer, FrameLayout.LayoutParams(-1, -1))
        drawer.preload()

        settings = SettingsPanel(this, cfg, store, { applyConfig() }, { zv.resetAll() },
            { recorder.start() }, { clocksDialog() })
        settings.onClose = { settings.visibility = View.GONE }
        root.addView(settings, FrameLayout.LayoutParams(-1, -1))

        advanced = AdvancedPanel(this)
        root.addView(advanced, FrameLayout.LayoutParams(-1, -1))
        editor = WidgetEditor(this)
        root.addView(editor, FrameLayout.LayoutParams(-1, -1))
        picker = AppWidgetPicker(this)
        root.addView(picker, FrameLayout.LayoutParams(-1, -1))

        recorder = RecorderPanel(this, cfg) { temps ->
            choose(false, { recorder.start() }) { pkg ->
                if (pkg != null) {
                    store.add(pkg, temps)
                    recorder.visibility = View.GONE
                    settings.rebuild()
                }
            }
        }
        recorder.onCancel = { recorder.visibility = View.GONE }
        root.addView(recorder, FrameLayout.LayoutParams(-1, -1))

        surprise = SurpriseView(this, cfg)
        root.addView(surprise, FrameLayout.LayoutParams(-1, -1))

        setContentView(root)
        styleEditChrome()

        zv.onChange = { refreshUi() }
        zv.onCorner = { b, x, y -> showPopup(b, x, y) }
        zv.onTouchStart = { hidePopup() }
        zv.onSwipeUp = { if (cfg.b("dr_on", true)) drawer.open() }
        zv.onSwipeDown = { expandNotifications() }
        zv.onDrawerDrag = { off -> drawer.dragOpen(off) }
        zv.onDrawerEnd = { vy, cancel -> drawer.endOpenDrag(vy, cancel) }
        zv.onGesture = { pkg ->
            zv.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
            launchPkg(pkg, "shape")
        }
        zv.onEditRequest = { guard("lock_edit", false) { zv.setEditMode(true) } }
        zv.onSettings = { guard("lock_set", true) { settings.rebuild(); settings.visibility = View.VISIBLE } }
        zv.onAdvanced = { guard("lock_adv", true) { advanced.open() } }
        zv.onAdvCue = {
            val first = !cfg.b("adv_seen", false)
            cfg.set("adv_seen", true)
            surprise.play(if (first) 2200L else 1200L)
        }

        zv.onScroll = { nativeLayer.applyTf(zv.scrollPos) }
        zv.onNativeGeom = { n, fin -> nativeLayer.relayout(n); if (fin) pushSize(n) }
        zv.onNativeRemoved = { n ->
            nativeLayer.remove(n)
            try { host.deleteAppWidgetId(n.id) } catch (e: Exception) { }
        }
        nativeLayer.onLongPress = { guard("lock_edit", false) { zv.setEditMode(true) } }
        for (n in look.natives) nativeLayer.add(n, makeNativeView(n))
        nativeLayer.applyTf(zv.scrollPos)

        if (checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE), 1)
        }
        applyConfig()
    }

    override fun onStart() {
        super.onStart()
        try { host.startListening() } catch (e: Exception) { }
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        Touch.x = ev.rawX.toInt(); Touch.y = ev.rawY.toInt()
        return super.dispatchTouchEvent(ev)
    }

    private var wasAway = false

    private fun bounceHome() {
        for (v in listOf<View>(zv, nativeLayer)) {
            v.animate().cancel()
            v.scaleX = 0.92f; v.scaleY = 0.92f; v.alpha = 0.4f
            v.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(320)
                .setInterpolator(android.view.animation.OvershootInterpolator(1.4f)).start()
        }
    }

    override fun onStop() {
        wasAway = true
        drawer.hideNow()
        try { host.stopListening() } catch (e: Exception) { }
        super.onStop()
    }

    override fun onResume() {
        super.onResume(); h.post(tick); drawer.preload()
        if (wasAway) { wasAway = false; bounceHome() }
    }
    override fun onPause() { super.onPause(); h.removeCallbacks(tick) }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        drawer.close(); settings.visibility = View.GONE; recorder.visibility = View.GONE
        editor.visibility = View.GONE; advanced.close(); picker.close()
        if (!zv.edit) zv.goTo(0)
    }

    // ---------- default clock for first run / upgrade ----------
    private fun makeDefaultClock() {
        if (cfg.b("clock_show", true)) {
            val dm = resources.displayMetrics
            val w = Widget(0f, 0f, 0f, 0f, 0, 0, 5)
            ClockStyles.defaults(w)
            w.h24 = cfg.b("clock24", false); w.sec = cfg.b("sec_show", false)
            w.date = cfg.b("date_show", true); w.batt = cfg.b("batt_show", true)
            w.c1 = cfg.i("clock_color", 0)
            val (wd, hd) = ClockStyles.size(w)
            val cx = dm.widthPixels / 2f
            val top = when (cfg.i("clock_pos", 0)) {
                1 -> (dm.heightPixels - hd * dm.density) / 2f
                2 -> dm.heightPixels - 140 * dm.density - hd * dm.density
                else -> 90 * dm.density
            }
            w.l = cx - wd * dm.density / 2; w.r = cx + wd * dm.density / 2
            w.t = top; w.b = top + hd * dm.density
            look.widgets.add(w)
        }
        look.save()
    }

    private fun readBattery(): Int {
        val bi = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val lv = bi?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val sc = bi?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        return if (lv >= 0 && sc > 0) lv * 100 / sc else -1
    }

    private fun applyConfig() {
        dimView.setBackgroundColor((cfg.i("bg_dim", 0) * 255 / 100) shl 24)
        applyBackground()
        styleEditChrome()
        nativeLayer.applyTf(zv.scrollPos)
        zv.invalidate()
    }

    private var barOpen = false
    private var popup: View? = null

    private fun showBar() {
        bMore.text = if (barOpen) "<" else ">"
        barRow.visibility = if (barOpen) View.VISIBLE else View.GONE
        if (!barOpen) return
        for (i in 0 until barRow.childCount) barRow.getChildAt(i).apply {
            alpha = 0f; translationX = -dp(30).toFloat()
            animate().alpha(1f).translationX(0f).setStartDelay(i * 30L).setDuration(220)
                .setInterpolator(android.view.animation.OvershootInterpolator(1.6f)).start()
        }
    }

    private fun hidePopup() {
        popup?.let { (it.parent as? FrameLayout)?.removeView(it) }
        popup = null
    }

    private fun showPopup(box: Box, x: Float, y: Float) {
        hidePopup()
        val th = Th(cfg.b("dark", true))
        val menu = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(4), dp(4), dp(4), dp(4))
            background = roundedBg(th.glass, 14f, df(), th.lineStrong, 1f)
            elevation = dp(8).toFloat()
        }
        fun item(label: String, on: Boolean, color: Int, f: () -> Unit) {
            menu.addView(TextView(this).apply {
                text = if (on) "\u2713 $label" else label
                textSize = 13f; typeface = medium(); setTextColor(color)
                setPadding(dp(12), dp(9), dp(14), dp(9))
                background = rippleBg(android.graphics.Color.TRANSPARENT, th.ripple, 10f, df())
                setOnClickListener { hidePopup(); f() }
            }, LinearLayout.LayoutParams(-1, -2))
        }
        when (box) {
            is Zone -> {
                item("Single tap", box.sgl != null, th.text) { bSgl.performClick() }
                item("Double tap", box.dbl != null, th.text) { bDbl.performClick() }
                item("Normal app", box.app != null, th.text) { bNorm.performClick() }
            }
            is Widget -> item("Customize", false, th.text) { bWid.performClick() }
            is NativeWidget -> if (canReconfigure(box)) item("Settings", false, th.text) { bNatCfg.performClick() }
        }
        item("Delete", false, th.danger) { zv.deleteSelected() }

        menu.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED)
        val w = menu.measuredWidth; val h = menu.measuredHeight
        val root = zv.parent as FrameLayout
        val gap = dp(8)
        // open away from the zone; flip to the other side when there is no room
        var left = if (x <= (box.l + box.r) / 2) x.toInt() - w - gap else x.toInt() + gap
        if (left < 0) left = x.toInt() + gap
        if (left + w > root.width) left = x.toInt() - w - gap
        left = left.coerceIn(0, maxOf(0, root.width - w))
        val upper = y <= (box.t + box.b) / 2
        val tp = (if (upper) y.toInt() else y.toInt() - h).coerceIn(dp(32), maxOf(dp(32), root.height - h - dp(32)))
        root.addView(menu, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.LEFT).apply {
            leftMargin = left; topMargin = tp
        })
        popup = menu
        menu.pivotX = (x - left).coerceIn(0f, w.toFloat())
        menu.pivotY = (y - tp).coerceIn(0f, h.toFloat())
        menu.scaleX = 0.3f; menu.scaleY = 0.3f; menu.alpha = 0f
        menu.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(220)
            .setInterpolator(android.view.animation.OvershootInterpolator(2f)).start()
        zv.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
    }

    private fun refreshUi() {
        if (!zv.edit) collapsed = false
        val st = sysTop(top)
        val sb = sysBot(panel)
        (top.layoutParams as FrameLayout.LayoutParams).topMargin = st + dp(10)
        (panel.layoutParams as FrameLayout.LayoutParams).bottomMargin = sb + dp(14)
        (bShow.layoutParams as FrameLayout.LayoutParams).bottomMargin = sb + dp(18)
        (bDone2.layoutParams as FrameLayout.LayoutParams).topMargin = st + dp(10)

        top.visibility = if (zv.edit && !collapsed) View.VISIBLE else View.GONE
        panel.visibility = View.GONE
        bShow.visibility = View.GONE
        bDone2.visibility = View.GONE
        tvPage.text = "${zv.cur() + 1}/${zv.pageCount()}"
        if (!zv.edit) { barOpen = false; barRow.visibility = View.GONE; bMore.text = ">"; hidePopup() }

        val z = zv.sel
        val wd = zv.selW
        val nw = zv.selN
        val hasSel = z != null || wd != null || nw != null
        val isNormal = z?.app != null
        hint.text = when {
            isNormal -> "Normal app selected"
            z != null -> "Zone selected"
            wd != null -> "Widget selected"
            nw != null -> "App widget selected"
            else -> "Tap to select · Drag to move · Pull corners to resize"
        }
        dBot1.visibility = if (z != null) View.VISIBLE else View.GONE
        dBot2.visibility = if (z != null && !isNormal) View.VISIBLE else View.GONE
        dBot3.visibility = if (z != null && !isNormal) View.VISIBLE else View.GONE
        bNatDel.visibility = if (nw != null) View.VISIBLE else View.GONE
        bNatCfg.visibility = if (nw != null && canReconfigure(nw)) View.VISIBLE else View.GONE
        nativeLayer.editing = zv.edit; nativeLayer.selected = nw; nativeLayer.invalidate()
        bSgl.visibility = if (z != null && !isNormal) View.VISIBLE else View.GONE
        bDbl.visibility = if (z != null && !isNormal) View.VISIBLE else View.GONE
        bNorm.visibility = if (z != null) View.VISIBLE else View.GONE
        bDel.visibility = if (z != null) View.VISIBLE else View.GONE
        bDel.text = if (isNormal) "Remove app" else "Delete zone"
        for (v in listOf(bWid, bWdel)) v.visibility = if (wd != null) View.VISIBLE else View.GONE
        if (z != null) {
            vSgl.text = appLabel(this, z.sgl)
            vDbl.text = appLabel(this, z.dbl)
            vNorm.text = appLabel(this, z.app)
        }
        if (hasSel) styleEditChrome()
    }

    // ---------- PIN ----------
    fun guard(flag: String, def: Boolean, ok: () -> Unit) {
        if (!cfg.hasPin() || !cfg.b(flag, def)) { ok(); return }
        askPin("Enter PIN", true) { pin -> if (cfg.checkPin(pin)) ok() else toast("Wrong PIN") }
    }

    fun askPin(title: String, forgot: Boolean, onPin: (String) -> Unit) {
        UiDialogs.prompt(this, cfg, title, "", "PIN", "Unlock", password = true, numeric = true,
            neutralText = if (forgot) "Forgot?" else null,
            onNeutral = if (forgot) {
                {
                    UiDialogs.confirm(this, cfg, "Reset app data?",
                        "Forgetting the PIN requires erasing all zones, shapes, looks, settings, and the PIN.",
                        "Erase", true) { wipeAll() }
                }
            } else null,
            onOk = onPin)
    }

    fun askNewPin(onDone: (String) -> Unit) {
        UiDialogs.newPin(this, cfg, onDone)
    }

    fun askText(title: String, initial: String, onOk: (String) -> Unit) {
        UiDialogs.prompt(this, cfg, title, initial, "", "Save", onOk = onOk)
    }

    // ---------- clocks ----------
    fun pickStyle(onPick: (Int) -> Unit) {
        UiDialogs.pick(this, cfg, "Clock style", ClockStyles.NAMES, -1, onPick)
    }

    private fun clocksDialog() {
        val ws = look.widgets
        val items = ArrayList<String>()
        ws.forEach {
            val n = if (it.type == 0) ClockStyles.NAMES[it.style.coerceIn(0, ClockStyles.NAMES.size - 1)]
                else if (it.type == 1) "Battery card" else "Date card"
            items.add("Screen " + (it.page + 1) + " · " + n)
        }
        items.add("+ Add clock to this screen")
        items.add("+ App widget…")
        UiDialogs.menu(this, cfg, "Clock & widgets", items) { i ->
            if (i < ws.size) editor.open(ws[i])
            else if (i == ws.size) pickStyle { s -> editor.open(zv.addWidget(0, s)) }
            else picker.open()
        }
    }

    // ---------- app lists ----------
    private fun showAppList(title: String, apps: List<App>, allowNone: Boolean, onCancel: () -> Unit, onPick: (App?) -> Unit) {
        UiDialogs.appList(this, cfg, title, apps, allowNone, onCancel, onPick)
    }

    private fun choose(allowNone: Boolean = true, onCancel: () -> Unit = {}, set: (String?) -> Unit) {
        showAppList("Choose app", loadApps(this), allowNone, onCancel) { app ->
            set(app?.pkg); zv.save(); zv.invalidate(); refreshUi()
        }
    }

    fun showVault() {
        val hid = cfg.hidden()
        val apps = loadApps(this).filter { it.pkg in hid }
        if (apps.isEmpty()) { toast("No hidden apps"); return }
        showAppList("Hidden apps", apps, false, {}) { app ->
            if (app != null) {
                UiDialogs.menu(this, cfg, app.label, listOf("Open", "Show in drawer")) { i ->
                    if (i == 0) launchPkg(app.pkg, "list")
                    else { cfg.setHidden(cfg.hidden() - app.pkg); toast("Hidden: " + cfg.hidden().size) }
                }
            }
        }
    }

    // ---------- looks (presets) ----------
    private val presetKeys = listOf("bg_mode", "bg_color", "bg_dim", "fx", "z_vis", "z_color", "z_alpha", "dark", "accent", "dots_on")
    private val presetPrefs by lazy { getSharedPreferences("presets", 0) }

    fun presetNames(): List<String> = presetPrefs.all.keys.sorted()

    fun savePreset(name: String) {
        val c = JSONObject()
        for (k in presetKeys) cfg.raw(k)?.let { c.put(k, it) }
        val o = JSONObject().put("look", look.toJson()).put("cfg", c)
        presetPrefs.edit().putString(name, o.toString()).apply()
    }

    fun deletePreset(name: String) { presetPrefs.edit().remove(name).apply() }

    fun applyPreset(name: String) {
        val s = presetPrefs.getString(name, null) ?: return
        try {
            val o = JSONObject(s)
            look.fromJson(o.getJSONObject("look"))
            var maxP = 0
            for (z in zv.zones) if (z.page > maxP) maxP = z.page
            for (w in look.widgets) if (w.page > maxP) w.page = maxP
            look.pages.keys.filter { it > maxP }.forEach { look.pages.remove(it) }
            val c = o.getJSONObject("cfg")
            val ks = c.keys()
            while (ks.hasNext()) { val k = ks.next(); cfg.putAny(k, c.get(k)) }
            look.save(); applyConfig(); zv.invalidate()
        } catch (e: Exception) { toast("Could not apply look") }
    }

    private fun checkAuto() {
        if (!cfg.b("auto_on", false)) return
        val hr = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val s = cfg.i("auto_start", 22); val e = cfg.i("auto_end", 6)
        val night = if (s > e) (hr >= s || hr < e) else (hr in s until e)
        val name = cfg.s(if (night) "p_night" else "p_day", "")
        if (name.isNotEmpty() && name != lastAuto) { lastAuto = name; applyPreset(name) }
    }

    // ---------- backup ----------
    private val files = listOf("zones", "cfg", "gestures", "look", "presets", "stats")

    fun exportBackup() {
        val i = Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
            .setType("application/json").putExtra(Intent.EXTRA_TITLE, "zonex-backup.json")
        startActivityForResult(i, 101)
    }

    fun importBackup() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
        startActivityForResult(i, 102)
    }

    private fun dump(name: String): JSONObject {
        val o = JSONObject()
        for ((k, v) in getSharedPreferences(name, 0).all) {
            if (name == "cfg" && k.startsWith("pin_")) continue
            val e = JSONObject()
            when (v) {
                is Boolean -> e.put("t", "b").put("v", v)
                is Int -> e.put("t", "i").put("v", v)
                is Long -> e.put("t", "l").put("v", v)
                is Float -> e.put("t", "f").put("v", v.toDouble())
                is String -> e.put("t", "s").put("v", v)
                is Set<*> -> { val a = JSONArray(); v.forEach { a.put(it.toString()) }; e.put("t", "ss").put("v", a) }
                else -> continue
            }
            o.put(k, e)
        }
        return o
    }

    private fun restore(name: String, o: JSONObject) {
        val sp = getSharedPreferences(name, 0)
        val ed = sp.edit()
        for (k in sp.all.keys) if (!(name == "cfg" && k.startsWith("pin_"))) ed.remove(k)
        val ks = o.keys()
        while (ks.hasNext()) {
            val k = ks.next()
            if (name == "cfg" && k.startsWith("pin_")) continue
            val e = o.getJSONObject(k)
            when (e.getString("t")) {
                "b" -> ed.putBoolean(k, e.getBoolean("v"))
                "i" -> ed.putInt(k, e.getInt("v"))
                "l" -> ed.putLong(k, e.getLong("v"))
                "f" -> ed.putFloat(k, e.getDouble("v").toFloat())
                "s" -> ed.putString(k, e.getString("v"))
                "ss" -> {
                    val a = e.getJSONArray("v"); val st = HashSet<String>()
                    for (i in 0 until a.length()) st.add(a.getString(i))
                    ed.putStringSet(k, st)
                }
            }
        }
        ed.commit()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode in 201..203) { onWidgetResult(requestCode, resultCode); return }
        val uri = data?.data ?: return
        if (resultCode != RESULT_OK) return
        try {
            if (requestCode == 101) {
                val root = JSONObject()
                for (f in files) root.put(f, dump(f))
                contentResolver.openOutputStream(uri)?.use { it.write(root.toString().toByteArray()) }
                toast("Backup saved to the file you picked")
            } else if (requestCode == 102) {
                val txt = contentResolver.openInputStream(uri)?.use { String(it.readBytes()) } ?: return
                val root = JSONObject(txt)
                for (f in files) root.optJSONObject(f)?.let { restore(f, it) }
                recreate()
            }
        } catch (e: Exception) { toast("Couldn't read that backup file") }
    }

    fun wipeAll() {
        for (n in look.natives.toList()) { try { host.deleteAppWidgetId(n.id) } catch (e: Exception) { } }
        getSharedPreferences("appw", 0).edit().clear().commit()
        for (f in files) getSharedPreferences(f, 0).edit().clear().commit()
        recreate()
    }

    // ---------- native Android app widgets ----------
    private var pendingId = -1
    private var pendingInfo: AppWidgetProviderInfo? = null
    private var reconfId = -1

    /** Step 1: allocate a widget id and bind it to the chosen provider (asks the user if Android requires it). */
    fun addAppWidget(info: AppWidgetProviderInfo) {
        if (pendingId != -1) cancelPending()
        val id = host.allocateAppWidgetId()
        pendingId = id; pendingInfo = info
        var bound = false
        try { bound = awm.bindAppWidgetIdIfAllowed(id, info.provider) } catch (e: Exception) { }
        if (bound) { afterBind(); return }
        val i = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
        try { startActivityForResult(i, 201) }
        catch (e: Exception) { cancelPending(); toast("This widget can't be added") }
    }

    /** Step 2: run the widget's own configuration screen if it has one, otherwise place it. */
    private fun afterBind() {
        val info = pendingInfo ?: return
        if (info.configure != null) {
            try {
                host.startAppWidgetConfigureActivityForResult(this, pendingId, 0, 202, null)
            } catch (e: Exception) { cancelPending(); toast("This widget's setup can't be opened") }
        } else placeNative(info)
    }

    /** Step 3: create the widget on the current screen, show it and save it. */
    private fun placeNative(info: AppWidgetProviderInfo) {
        val dm = resources.displayMetrics
        val d = dm.density
        val sw = dm.widthPixels.toFloat(); val sh = dm.heightPixels.toFloat()
        val w = info.minWidth.toFloat().coerceIn(80 * d, sw)
        val h = info.minHeight.toFloat().coerceIn(60 * d, sh * 0.8f)
        val l = ((sw - w) / 2f).coerceAtLeast(0f)
        val t = (sh * 0.3f - h / 2f).coerceAtLeast(60 * d)
        val n = NativeWidget(l, t, l + w, t + h, zv.cur(), pendingId, info.provider.flattenToString())
        n.applyInfo(info)
        pendingId = -1; pendingInfo = null
        look.natives.add(n)
        nativeLayer.add(n, makeNativeView(n))
        look.save()
        advanced.close()
        zv.setEditMode(true)
        zv.selBox = n
        refreshUi()
        zv.invalidate()
    }

    private fun cancelPending() {
        if (pendingId != -1) { try { host.deleteAppWidgetId(pendingId) } catch (e: Exception) { } }
        pendingId = -1; pendingInfo = null
    }

    private fun onWidgetResult(code: Int, result: Int) {
        when (code) {
            201 -> if (result == RESULT_OK) afterBind() else cancelPending()
            202 -> {
                val info = pendingInfo
                if (result == RESULT_OK && info != null) placeNative(info) else cancelPending()
            }
            203 -> { val id = reconfId; reconfId = -1; if (id != -1) rebuildNative(id) }
        }
    }

    /** Builds the real AppWidgetHostView (or a placeholder if the provider app is gone). */
    private fun makeNativeView(n: NativeWidget): View {
        val info = try { awm.getAppWidgetInfo(n.id) } catch (e: Exception) { null }
        if (info == null) {
            return TextView(this).apply {
                text = "Widget unavailable\n(its app was removed or is updating)"
                textSize = 13f; gravity = Gravity.CENTER
                setTextColor(0xFFE6E8EC.toInt()); setBackgroundColor(0x66000000)
            }
        }
        n.applyInfo(info)
        val hv = host.createView(this, n.id, info)
        hv.post { pushSize(n) }
        return hv
    }

    fun rebuildNative(id: Int) {
        val n = look.natives.firstOrNull { it.id == id } ?: return
        nativeLayer.replace(n, makeNativeView(n))
    }

    /** Tells the widget its new size (in dp) so it can pick the right layout. */
    private fun pushSize(n: NativeWidget) {
        val item = nativeLayer.items.firstOrNull { it.n === n } ?: return
        val hv = item.view as? AppWidgetHostView ?: return
        val d = resources.displayMetrics.density
        val w = ((n.r - n.l) / d).toInt(); val h = ((n.b - n.t) / d).toInt()
        try { hv.updateAppWidgetSize(null, w, h, w, h) } catch (e: Exception) { }
    }

    private fun canReconfigure(n: NativeWidget): Boolean {
        if (Build.VERSION.SDK_INT < 28) return false
        val info = try { awm.getAppWidgetInfo(n.id) } catch (e: Exception) { null } ?: return false
        return info.configure != null && (info.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_RECONFIGURABLE) != 0
    }

    private fun configureNative(n: NativeWidget) {
        reconfId = n.id
        try { host.startAppWidgetConfigureActivityForResult(this, n.id, 0, 203, null) }
        catch (e: Exception) { reconfId = -1; toast("Can't open this widget's setup") }
    }

    // ---------- misc ----------
    override fun onRequestPermissionsResult(c: Int, p: Array<out String>, r: IntArray) {
        super.onRequestPermissionsResult(c, p, r)
        applyBackground()
    }

    private fun applyBackground() {
        if (cfg.i("bg_mode", 0) == 1) {
            window.setBackgroundDrawable(ColorDrawable(cfg.color("bg_color", 9))); return
        }
        try {
            val wd: Drawable? = WallpaperManager.getInstance(this).drawable
            if (wd != null) { window.setBackgroundDrawable(wd); return }
        } catch (e: Exception) { }
        window.setBackgroundDrawable(ColorDrawable(Color.parseColor("#1B2733")))
    }

    private fun expandNotifications() {
        try {
            val sb = getSystemService("statusbar")
            sb!!.javaClass.getMethod("expandNotificationsPanel").invoke(sb)
        } catch (e: Exception) { toast("Can't open notifications on this phone") }
    }

    override fun onBackPressed() {
        when {
            picker.visibility == View.VISIBLE -> picker.close()
            editor.visibility == View.VISIBLE -> editor.close()
            popup != null -> hidePopup()
            advanced.isOpen -> advanced.back()
            recorder.visibility == View.VISIBLE -> recorder.visibility = View.GONE
            settings.visibility == View.VISIBLE -> settings.visibility = View.GONE
            drawer.isOpen -> drawer.close()
            zv.edit -> zv.setEditMode(false)
        }
    }
}
