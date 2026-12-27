package com.example.tapzones

import android.animation.ValueAnimator
import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.*
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Build
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.*
import android.view.animation.DecelerateInterpolator
import android.widget.*
import kotlin.math.min

/** Clean dark/OLED minimal palette with crisp hairlines and subtle glass surfaces. */
class Th(val dark: Boolean) {
    val base = if (dark) 0xFF000000.toInt() else 0xFFF5F5F7.toInt()
    val card = if (dark) 0xFF0F0F11.toInt() else 0xFFFFFFFF.toInt()
    val cardAlt = if (dark) 0xFF161619.toInt() else 0xFFF0F0F3.toInt()
    val glass = if (dark) 0xE00E0E10.toInt() else 0xEBFFFFFF.toInt()
    val sel = if (dark) 0xFF1D1D21.toInt() else 0xFFE8E8ED.toInt()
    val line = if (dark) 0x1EFFFFFF else 0x14000000
    val lineStrong = if (dark) 0x33FFFFFF else 0x26000000
    val text = if (dark) 0xFFF4F4F5.toInt() else 0xFF111113.toInt()
    val sub = if (dark) 0xFF8E8E93.toInt() else 0xFF6E6E73.toInt()
    val trackOff = if (dark) 0xFF27272A.toInt() else 0xFFD4D4D8.toInt()
    val danger = if (dark) 0xFFE55353.toInt() else 0xFFD93025.toInt()
    val ripple = if (dark) 0x22FFFFFF else 0x16000000
    val scrim = if (dark) 0xAA000000.toInt() else 0x66000000
}

fun regular(): Typeface = Typeface.create("sans-serif", Typeface.NORMAL)
fun medium(): Typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
fun mono(): Typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)

fun withAlpha(color: Int, alpha: Int): Int =
    Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

fun textOn(c: Int): Int =
    if (0.299 * Color.red(c) + 0.587 * Color.green(c) + 0.114 * Color.blue(c) > 155) 0xFF111113.toInt() else 0xFFF4F4F5.toInt()

/** Real status bar / cutout top inset (API 24+ safe). */
fun sysTop(v: View): Int {
    val wi = v.rootWindowInsets
    if (wi != null) {
        if (Build.VERSION.SDK_INT >= 30) {
            val ins = wi.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
            if (ins.top > 0) return ins.top
        } else {
            @Suppress("DEPRECATION")
            val top = wi.systemWindowInsetTop
            if (top > 0) return top
        }
    }
    val id = v.resources.getIdentifier("status_bar_height", "dimen", "android")
    return if (id > 0) v.resources.getDimensionPixelSize(id) else (24 * v.resources.displayMetrics.density).toInt()
}

/** Real navigation / gesture bar bottom inset (API 24+ safe). */
fun sysBot(v: View): Int {
    val wi = v.rootWindowInsets
    if (wi != null) {
        if (Build.VERSION.SDK_INT >= 30) {
            val ins = wi.getInsets(WindowInsets.Type.systemBars())
            return ins.bottom
        } else {
            @Suppress("DEPRECATION")
            return wi.systemWindowInsetBottom
        }
    }
    val id = v.resources.getIdentifier("navigation_bar_height", "dimen", "android")
    return if (id > 0) v.resources.getDimensionPixelSize(id) else 0
}

fun roundedBg(fill: Int, radDp: Float, d: Float, strokeColor: Int = 0, strokeDp: Float = 1f): GradientDrawable =
    GradientDrawable().apply {
        cornerRadius = radDp * d
        setColor(fill)
        if (strokeColor != 0) setStroke((strokeDp * d).toInt().coerceAtLeast(1), strokeColor)
    }

fun rippleBg(fill: Int, rippleColor: Int, radDp: Float, d: Float, strokeColor: Int = 0, strokeDp: Float = 1f): Drawable {
    val content = roundedBg(fill, radDp, d, strokeColor, strokeDp)
    val mask = roundedBg(Color.WHITE, radDp, d)
    return RippleDrawable(ColorStateList.valueOf(rippleColor), content, mask)
}

fun View.flat(th: Th, rad: Int = 14, selected: Boolean = false, accent: Int = 0) {
    val d = resources.displayMetrics.density
    val stroke = if (accent != 0) accent else th.line
    val sw = if (accent != 0) 1.25f else 1f
    background = roundedBg(if (selected) th.sel else th.card, rad.toFloat(), d, stroke, sw)
}

fun View.glass(th: Th, rad: Int = 18, strokeColor: Int = th.line) {
    val d = resources.displayMetrics.density
    background = roundedBg(th.glass, rad.toFloat(), d, strokeColor, 1f)
}

fun View.pressable(th: Th, rad: Int = 14, fill: Int = th.card, strokeColor: Int = th.line, strokeDp: Float = 1f) {
    val d = resources.displayMetrics.density
    background = rippleBg(fill, th.ripple, rad.toFloat(), d, strokeColor, strokeDp)
}

fun View.rowRipple(th: Th, rad: Int = 0) {
    val d = resources.displayMetrics.density
    background = rippleBg(Color.TRANSPARENT, th.ripple, rad.toFloat(), d)
}

fun hairline(ctx: Context, th: Th, startMarginDp: Int = 0, endMarginDp: Int = 0): View {
    val d = ctx.resources.displayMetrics.density
    return View(ctx).apply {
        setBackgroundColor(th.line)
        layoutParams = LinearLayout.LayoutParams(-1, (0.75f * d).toInt().coerceAtLeast(1)).apply {
            leftMargin = (startMarginDp * d).toInt()
            rightMargin = (endMarginDp * d).toInt()
        }
    }
}

/** Crisp OLED-minimal pill toggle switch with smooth animated thumb. */
class ToggleSwitch(ctx: Context, initial: Boolean, private val accent: Int, private val th: Th) : View(ctx) {
    private val d = resources.displayMetrics.density
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rf = RectF()
    private var checked = initial
    private var pos = if (initial) 1f else 0f
    private var anim: ValueAnimator? = null

    init {
        isClickable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    override fun onMeasure(wSpec: Int, hSpec: Int) {
        setMeasuredDimension((46 * d).toInt(), (26 * d).toInt())
    }

    fun setChecked(on: Boolean, animate: Boolean = true) {
        if (checked == on && anim == null) return
        checked = on
        anim?.cancel()
        val target = if (on) 1f else 0f
        if (!animate) { pos = target; invalidate(); return }
        anim = ValueAnimator.ofFloat(pos, target).apply {
            duration = 160L
            interpolator = DecelerateInterpolator(1.6f)
            addUpdateListener { pos = it.animatedValue as Float; invalidate() }
            start()
        }
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        val r = h / 2f
        val off = th.trackOff
        val cr = (Color.red(off) + (Color.red(accent) - Color.red(off)) * pos).toInt()
        val cg = (Color.green(off) + (Color.green(accent) - Color.green(off)) * pos).toInt()
        val cb = (Color.blue(off) + (Color.blue(accent) - Color.blue(off)) * pos).toInt()
        p.style = Paint.Style.FILL
        p.color = Color.rgb(cr, cg, cb)
        rf.set(0f, 0f, w, h)
        c.drawRoundRect(rf, r, r, p)
        if (pos < 0.99f) {
            p.style = Paint.Style.STROKE
            p.strokeWidth = 1f * d
            p.color = withAlpha(th.lineStrong, ((1f - pos) * Color.alpha(th.lineStrong)).toInt())
            rf.inset(0.5f * d, 0.5f * d)
            c.drawRoundRect(rf, r, r, p)
        }
        val pad = 3f * d
        val thumbR = (h - pad * 2f) / 2f
        val cx = pad + thumbR + (w - (pad + thumbR) * 2f) * pos
        p.style = Paint.Style.FILL
        p.color = if (pos > 0.5f) textOn(accent) else (if (th.dark) 0xFFD4D4D8.toInt() else Color.WHITE)
        c.drawCircle(cx, h / 2f, thumbR, p)
    }
}

/** Small inline magnifying glass icon drawn cleanly on Canvas (no bitmap or emoji). */
class SearchIconView(ctx: Context, private val color: Int) : View(ctx) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND
    }
    override fun onDraw(c: Canvas) {
        val d = resources.displayMetrics.density
        val s = min(width, height).toFloat()
        p.color = color
        p.strokeWidth = 1.8f * d
        val r = s * 0.28f
        val cx = width / 2f - s * 0.08f
        val cy = height / 2f - s * 0.08f
        c.drawCircle(cx, cy, r, p)
        c.drawLine(cx + r * 0.72f, cy + r * 0.72f, width / 2f + s * 0.3f, height / 2f + s * 0.3f, p)
    }
}

/** Small crisp thumbnail previewing a saved draw-gesture shape. */
class GestureThumbView(ctx: Context, private val pts: FloatArray?, private val color: Int, private val th: Th) : View(ctx) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }
    private val bg = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()

    override fun onDraw(c: Canvas) {
        val d = resources.displayMetrics.density
        val w = width.toFloat(); val h = height.toFloat()
        bg.style = Paint.Style.FILL; bg.color = th.cardAlt
        c.drawRoundRect(0f, 0f, w, h, 10 * d, 10 * d, bg)
        bg.style = Paint.Style.STROKE; bg.strokeWidth = 1f * d; bg.color = th.line
        c.drawRoundRect(0.5f * d, 0.5f * d, w - 0.5f * d, h - 0.5f * d, 10 * d, 10 * d, bg)
        val a = pts ?: return
        val n = a.size / 2
        if (n < 2) return
        val sc = min(w, h) * 0.66f
        val cx = w / 2f; val cy = h / 2f
        path.reset()
        for (i in 0 until n) {
            val x = cx + a[2 * i] * sc
            val y = cy + a[2 * i + 1] * sc
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        p.color = color
        p.strokeWidth = 2.2f * d
        c.drawPath(path, p)
        // subtle starting dot so gesture direction is readable at a glance
        val sx = cx + a[0] * sc; val sy = cy + a[1] * sc
        bg.style = Paint.Style.FILL; bg.color = color
        c.drawCircle(sx, sy, 2.2f * d, bg)
    }
}

/** Tiny right-pointing disclosure chevron for navigation rows. */
class ChevronView(ctx: Context, private val color: Int) : View(ctx) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }
    override fun onDraw(c: Canvas) {
        val d = resources.displayMetrics.density
        val cx = width / 2f; val cy = height / 2f
        val dx = 3.5f * d; val dy = 6f * d
        p.color = color; p.strokeWidth = 1.7f * d
        c.drawLine(cx - dx * 0.5f, cy - dy, cx + dx, cy, p)
        c.drawLine(cx + dx, cy, cx - dx * 0.5f, cy + dy, p)
    }
}

/** Unified, restrained OLED dialogs replacing unstyled stock AlertDialogs. */
object UiDialogs {
    private fun shell(a: Activity, th: Th, title: String?, message: String? = null): Pair<Dialog, LinearLayout> {
        val d = a.resources.displayMetrics.density
        val dlg = Dialog(a)
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val root = LinearLayout(a).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((20 * d).toInt(), (20 * d).toInt(), (20 * d).toInt(), (16 * d).toInt())
            background = roundedBg(th.card, 22f, d, th.lineStrong, 1f)
        }
        if (!title.isNullOrEmpty()) {
            root.addView(TextView(a).apply {
                text = title; textSize = 17f; setTextColor(th.text)
                typeface = medium()
                setPadding(0, 0, 0, (if (message != null) 6 else 10).let { (it * d).toInt() })
            })
        }
        if (!message.isNullOrEmpty()) {
            root.addView(TextView(a).apply {
                text = message; textSize = 14f; setTextColor(th.sub)
                setLineSpacing(2f * d, 1f)
                setPadding(0, 0, 0, (14 * d).toInt())
            })
        }
        dlg.setContentView(root)
        dlg.window?.apply {
            setBackgroundDrawable(ColorDrawable(0))
            setDimAmount(if (th.dark) 0.72f else 0.42f)
            setLayout((a.resources.displayMetrics.widthPixels * 0.90f).toInt(), ViewGroup.LayoutParams.WRAP_CONTENT)
            setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }
        return dlg to root
    }

    private fun actionBtn(a: Activity, th: Th, label: String, color: Int, filledBg: Int = 0, onClick: () -> Unit): TextView {
        val d = a.resources.displayMetrics.density
        return TextView(a).apply {
            text = label; textSize = 14f; setTextColor(color); typeface = medium()
            gravity = Gravity.CENTER
            setPadding((18 * d).toInt(), (11 * d).toInt(), (18 * d).toInt(), (11 * d).toInt())
            background = if (filledBg != 0) rippleBg(filledBg, th.ripple, 12f, d)
                else rippleBg(Color.TRANSPARENT, th.ripple, 12f, d)
            setOnClickListener { onClick() }
        }
    }

    fun confirm(a: Activity, cfg: Cfg, title: String, message: String, okText: String = "Confirm",
                destructive: Boolean = false, onOk: () -> Unit) {
        val th = Th(cfg.b("dark", true))
        val accent = cfg.color("accent", 1)
        val (dlg, root) = shell(a, th, title, message)
        val btns = LinearLayout(a).apply { gravity = Gravity.END; setPadding(0, (6 * a.resources.displayMetrics.density).toInt(), 0, 0) }
        val gap = (8 * a.resources.displayMetrics.density).toInt()
        btns.addView(actionBtn(a, th, "Cancel", th.sub) { dlg.dismiss() })
        val bg = if (destructive) th.danger else accent
        btns.addView(actionBtn(a, th, okText, textOn(bg), bg) { dlg.dismiss(); onOk() },
            LinearLayout.LayoutParams(-2, -2).apply { leftMargin = gap })
        root.addView(btns)
        dlg.show()
    }

    fun menu(a: Activity, cfg: Cfg, title: String, items: List<String>, onPick: (Int) -> Unit) {
        val th = Th(cfg.b("dark", true))
        val d = a.resources.displayMetrics.density
        val (dlg, root) = shell(a, th, title)
        val sv = ScrollView(a)
        val list = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }
        items.forEachIndexed { i, label ->
            val row = TextView(a).apply {
                text = label; textSize = 15f; setTextColor(th.text)
                setPadding((10 * d).toInt(), (14 * d).toInt(), (10 * d).toInt(), (14 * d).toInt())
                rowRipple(th, 12)
                setOnClickListener { dlg.dismiss(); onPick(i) }
            }
            list.addView(row)
            if (i < items.size - 1) list.addView(hairline(a, th, 10, 10))
        }
        sv.addView(list)
        val maxH = (a.resources.displayMetrics.heightPixels * 0.56f).toInt()
        root.addView(sv, LinearLayout.LayoutParams(-1, if (items.size > 7) maxH else -2))
        dlg.show()
    }

    fun pick(a: Activity, cfg: Cfg, title: String, items: List<String>, selected: Int, onPick: (Int) -> Unit) {
        val th = Th(cfg.b("dark", true))
        val accent = cfg.color("accent", 1)
        val d = a.resources.displayMetrics.density
        val (dlg, root) = shell(a, th, title)
        val sv = ScrollView(a)
        val list = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }
        items.forEachIndexed { i, label ->
            val sel = i == selected
            val row = LinearLayout(a).apply {
                gravity = Gravity.CENTER_VERTICAL
                setPadding((12 * d).toInt(), (13 * d).toInt(), (12 * d).toInt(), (13 * d).toInt())
                background = rippleBg(if (sel) th.sel else Color.TRANSPARENT, th.ripple, 12f, d)
                setOnClickListener { dlg.dismiss(); onPick(i) }
            }
            row.addView(TextView(a).apply {
                text = label; textSize = 15f
                setTextColor(if (sel) th.text else th.text)
                if (sel) typeface = medium()
            }, LinearLayout.LayoutParams(0, -2, 1f))
            val dot = View(a).apply {
                val sz = (18 * d).toInt()
                layoutParams = LinearLayout.LayoutParams(sz, sz)
                background = if (sel) GradientDrawable().apply {
                    shape = GradientDrawable.OVAL; setColor(accent)
                    setStroke((4 * d).toInt(), th.sel)
                } else GradientDrawable().apply {
                    shape = GradientDrawable.OVAL; setColor(Color.TRANSPARENT)
                    setStroke((1.5f * d).toInt().coerceAtLeast(1), th.lineStrong)
                }
            }
            row.addView(dot)
            list.addView(row)
        }
        sv.addView(list)
        val maxH = (a.resources.displayMetrics.heightPixels * 0.56f).toInt()
        root.addView(sv, LinearLayout.LayoutParams(-1, if (items.size > 7) maxH else -2))
        dlg.show()
    }

    fun prompt(a: Activity, cfg: Cfg, title: String, initial: String = "", hint: String = "",
               okText: String = "Save", password: Boolean = false, numeric: Boolean = false,
               neutralText: String? = null, onNeutral: (() -> Unit)? = null, onOk: (String) -> Unit) {
        val th = Th(cfg.b("dark", true))
        val accent = cfg.color("accent", 1)
        val d = a.resources.displayMetrics.density
        val (dlg, root) = shell(a, th, title)
        val et = EditText(a).apply {
            setText(initial); this.hint = hint; isSingleLine = true
            setTextColor(th.text); setHintTextColor(th.sub)
            textSize = 15f
            setPadding((14 * d).toInt(), (12 * d).toInt(), (14 * d).toInt(), (12 * d).toInt())
            background = roundedBg(th.cardAlt, 12f, d, th.line, 1f)
            inputType = when {
                numeric && password -> InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
                numeric -> InputType.TYPE_CLASS_NUMBER
                password -> InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                else -> InputType.TYPE_CLASS_TEXT
            }
            setSelection(text.length)
        }
        root.addView(et, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = (14 * d).toInt() })
        val btns = LinearLayout(a).apply { gravity = Gravity.CENTER_VERTICAL }
        if (neutralText != null && onNeutral != null) {
            btns.addView(actionBtn(a, th, neutralText, th.danger) { dlg.dismiss(); onNeutral() })
        }
        btns.addView(View(a), LinearLayout.LayoutParams(0, 1, 1f))
        btns.addView(actionBtn(a, th, "Cancel", th.sub) { dlg.dismiss() })
        btns.addView(actionBtn(a, th, okText, textOn(accent), accent) {
            val v = et.text.toString(); dlg.dismiss(); onOk(v)
        }, LinearLayout.LayoutParams(-2, -2).apply { leftMargin = (8 * d).toInt() })
        root.addView(btns)
        dlg.show()
        et.post { et.requestFocus() }
    }

    fun newPin(a: Activity, cfg: Cfg, onDone: (String) -> Unit) {
        val th = Th(cfg.b("dark", true))
        val accent = cfg.color("accent", 1)
        val d = a.resources.displayMetrics.density
        val (dlg, root) = shell(a, th, "Set PIN", "Choose 4 to 6 digits to lock settings or edit mode.")
        val type = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
        val e1 = EditText(a).apply {
            inputType = type; hint = "New PIN"; isSingleLine = true
            setTextColor(th.text); setHintTextColor(th.sub)
            setPadding((14 * d).toInt(), (12 * d).toInt(), (14 * d).toInt(), (12 * d).toInt())
            background = roundedBg(th.cardAlt, 12f, d, th.line, 1f)
        }
        val e2 = EditText(a).apply {
            inputType = type; hint = "Confirm PIN"; isSingleLine = true
            setTextColor(th.text); setHintTextColor(th.sub)
            setPadding((14 * d).toInt(), (12 * d).toInt(), (14 * d).toInt(), (12 * d).toInt())
            background = roundedBg(th.cardAlt, 12f, d, th.line, 1f)
        }
        root.addView(e1, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = (8 * d).toInt() })
        root.addView(e2, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = (14 * d).toInt() })
        val btns = LinearLayout(a).apply { gravity = Gravity.END }
        btns.addView(actionBtn(a, th, "Cancel", th.sub) { dlg.dismiss() })
        btns.addView(actionBtn(a, th, "Save", textOn(accent), accent) {
            val s1 = e1.text.toString(); val s2 = e2.text.toString()
            if (s1.length in 4..6 && s1 == s2) { dlg.dismiss(); onDone(s1) }
            else Toast.makeText(a, "PINs must match (4–6 digits)", Toast.LENGTH_SHORT).show()
        }, LinearLayout.LayoutParams(-2, -2).apply { leftMargin = (8 * d).toInt() })
        root.addView(btns)
        dlg.show()
    }

    fun appList(a: Activity, cfg: Cfg, title: String, apps: List<App>, allowNone: Boolean,
                onCancel: () -> Unit, onPick: (App?) -> Unit) {
        val th = Th(cfg.b("dark", true))
        val d = a.resources.displayMetrics.density
        var shown = apps
        val (dlg, root) = shell(a, th, title)

        val searchBox = LinearLayout(a).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding((12 * d).toInt(), (2 * d).toInt(), (12 * d).toInt(), (2 * d).toInt())
            background = roundedBg(th.cardAlt, 12f, d, th.line, 1f)
        }
        searchBox.addView(SearchIconView(a, th.sub), LinearLayout.LayoutParams((18 * d).toInt(), (18 * d).toInt()))
        val et = EditText(a).apply {
            hint = "Search apps"; isSingleLine = true; textSize = 14.5f
            setTextColor(th.text); setHintTextColor(th.sub)
            background = null
            setPadding((10 * d).toInt(), (10 * d).toInt(), (6 * d).toInt(), (10 * d).toInt())
        }
        searchBox.addView(et, LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(searchBox, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = (10 * d).toInt() })

        val lv = ListView(a).apply {
            divider = ColorDrawable(th.line)
            dividerHeight = (0.75f * d).toInt().coerceAtLeast(1)
            selector = ColorDrawable(th.ripple)
        }
        val adapter = object : BaseAdapter() {
            override fun getCount() = shown.size
            override fun getItem(p: Int) = shown[p]
            override fun getItemId(p: Int) = p.toLong()
            override fun getView(p: Int, cv: View?, parent: ViewGroup?): View {
                val row = LinearLayout(a).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding((6 * d).toInt(), (9 * d).toInt(), (6 * d).toInt(), (9 * d).toInt())
                }
                row.addView(ImageView(a).apply { setImageDrawable(shown[p].icon) },
                    LinearLayout.LayoutParams((36 * d).toInt(), (36 * d).toInt()))
                row.addView(TextView(a).apply {
                    text = shown[p].label; textSize = 15f; setTextColor(th.text)
                    setPadding((14 * d).toInt(), 0, 0, 0)
                })
                return row
            }
        }
        lv.adapter = adapter
        root.addView(lv, LinearLayout.LayoutParams(-1, (a.resources.displayMetrics.heightPixels * 0.45f).toInt()))

        val btns = LinearLayout(a).apply { gravity = Gravity.CENTER_VERTICAL; setPadding(0, (10 * d).toInt(), 0, 0) }
        if (allowNone) {
            btns.addView(actionBtn(a, th, "None", th.sub) { dlg.dismiss(); onPick(null) })
        }
        btns.addView(View(a), LinearLayout.LayoutParams(0, 1, 1f))
        btns.addView(actionBtn(a, th, "Cancel", th.text) { dlg.dismiss(); onCancel() })
        root.addView(btns)

        dlg.setOnCancelListener { onCancel() }
        lv.setOnItemClickListener { _, _, p, _ -> dlg.dismiss(); onPick(shown[p]) }
        et.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, af: Int) {}
            override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val q = s.toString().trim().lowercase()
                shown = if (q.isEmpty()) apps else apps.filter { it.lower.contains(q) }
                    .sortedBy { if (it.lower.startsWith(q)) 0 else 1 }
                adapter.notifyDataSetChanged()
            }
        })
        dlg.show()
    }
}
