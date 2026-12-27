package com.example.tapzones

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.graphics.*
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.text.Editable
import android.text.InputFilter
import android.text.InputType
import android.text.TextWatcher
import android.view.*
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class PickerState(var h: Float, var s: Float, var v: Float) {
    fun color(): Int = Color.HSVToColor(floatArrayOf(h, s, v))
    fun set(c: Int) {
        val a = FloatArray(3)
        Color.colorToHSV(c, a)
        h = a[0]; s = a[1]; v = a[2]
    }
}

private fun hexOf(c: Int): String = String.format("#%06X", c and 0xFFFFFF)

class HueSatView(ctx: Context, private val st: PickerState, private val onChange: () -> Unit) : View(ctx) {
    private val d = resources.displayMetrics.density
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private val hues = IntArray(7) { Color.HSVToColor(floatArrayOf(it * 60f, 1f, 1f)) }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat(); val r = 14 * d
        rect.set(0f, 0f, w, h)
        p.style = Paint.Style.FILL
        p.shader = LinearGradient(0f, 0f, w, 0f, hues, null, Shader.TileMode.CLAMP)
        c.drawRoundRect(rect, r, r, p)
        p.shader = LinearGradient(0f, 0f, 0f, h, 0x00FFFFFF, 0xFFFFFFFF.toInt(), Shader.TileMode.CLAMP)
        c.drawRoundRect(rect, r, r, p)
        p.shader = null
        p.color = Color.argb(((1f - st.v) * 255).toInt(), 0, 0, 0)
        c.drawRoundRect(rect, r, r, p)
        val cx = st.h / 360f * w; val cy = (1f - st.s) * h
        p.color = st.color(); c.drawCircle(cx, cy, 9 * d, p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 2.5f * d; p.color = Color.WHITE; c.drawCircle(cx, cy, 10.5f * d, p)
        p.strokeWidth = 1f * d; p.color = 0x66000000; c.drawCircle(cx, cy, 12.2f * d, p)
        p.style = Paint.Style.FILL
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked == MotionEvent.ACTION_DOWN || e.actionMasked == MotionEvent.ACTION_MOVE) {
            parent.requestDisallowInterceptTouchEvent(true)
            st.h = (e.x / width * 360f).coerceIn(0f, 360f)
            st.s = (1f - e.y / height).coerceIn(0f, 1f)
            onChange(); invalidate()
        }
        return true
    }
}

class ValueSliderView(ctx: Context, private val st: PickerState, private val onChange: () -> Unit) : View(ctx) {
    private val d = resources.displayMetrics.density
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()

    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat(); val r = 14 * d
        rect.set(0f, 0f, w, h)
        p.style = Paint.Style.FILL
        p.shader = LinearGradient(0f, 0f, 0f, h, Color.HSVToColor(floatArrayOf(st.h, st.s, 1f)), Color.BLACK, Shader.TileMode.CLAMP)
        c.drawRoundRect(rect, r, r, p)
        p.shader = null
        val cy = ((1f - st.v) * h).coerceIn(9 * d, h - 9 * d)
        rect.set(1.5f * d, cy - 8 * d, w - 1.5f * d, cy + 8 * d)
        p.color = Color.WHITE; c.drawRoundRect(rect, 8 * d, 8 * d, p)
        rect.inset(2.5f * d, 2.5f * d)
        p.color = st.color(); c.drawRoundRect(rect, 5.5f * d, 5.5f * d, p)
        rect.set(1.5f * d, cy - 8 * d, w - 1.5f * d, cy + 8 * d)
        p.style = Paint.Style.STROKE; p.strokeWidth = 1f * d; p.color = 0x55000000
        c.drawRoundRect(rect, 8 * d, 8 * d, p)
        p.style = Paint.Style.FILL
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked == MotionEvent.ACTION_DOWN || e.actionMasked == MotionEvent.ACTION_MOVE) {
            parent.requestDisallowInterceptTouchEvent(true)
            st.v = (1f - e.y / height).coerceIn(0f, 1f)
            onChange(); invalidate()
        }
        return true
    }
}

class PreviewView(ctx: Context, private val st: PickerState, private val old: Int, private val th: Th) : View(ctx) {
    private val d = resources.displayMetrics.density
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER; typeface = medium()
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        val path = Path()
        val rr = 14 * d
        path.addRoundRect(RectF(0f, 0f, w, h), rr, rr, Path.Direction.CW)
        c.save(); c.clipPath(path)
        p.style = Paint.Style.FILL
        p.color = old; c.drawRect(0f, 0f, w / 2, h, p)
        val cur = st.color()
        p.color = cur; c.drawRect(w / 2, 0f, w, h, p)
        c.restore()
        p.style = Paint.Style.STROKE; p.strokeWidth = 1f * d; p.color = th.lineStrong
        c.drawRoundRect(0.5f * d, 0.5f * d, w - 0.5f * d, h - 0.5f * d, rr, rr, p)
        tp.color = textOn(old); tp.textSize = 11.5f * d
        c.drawText("Previous", w / 4, h / 2 + 4 * d, tp)
        tp.color = textOn(cur); tp.textSize = 14f * d; tp.fontFeatureSettings = "tnum"
        c.drawText(hexOf(cur), w * 0.75f, h / 2 + 5 * d, tp)
    }
}

/** OLED-minimal colour picker with calm curated swatches, hex field, and recent colours. */
class ColorPicker(private val a: Activity, private val cfg: Cfg) {
    private val d = a.resources.displayMetrics.density
    private fun dp(v: Int) = (v * d).toInt()

    private val neutrals = listOf(0xFFF4F4F5, 0xFFD4D4D8, 0xFFA1A1AA, 0xFF71717A, 0xFF3F3F46, 0xFF18181B, 0xFF000000).map { it.toInt() }
    private val accents = listOf(0xFF5B8DEF, 0xFF4FB3BF, 0xFF6BB58A, 0xFFE5B567, 0xFFE07A5F, 0xFFD45D6A, 0xFF9B87F5).map { it.toInt() }

    private fun recent(): List<Int> = cfg.s("recent_colors", "").split(",").mapNotNull { it.toIntOrNull() }
    private fun pushRecent(c: Int) {
        val l = (listOf(c) + recent().filter { it != c }).take(7)
        cfg.setS("recent_colors", l.joinToString(","))
    }

    private fun close(x: Int, y: Int) =
        Math.abs(Color.red(x) - Color.red(y)) + Math.abs(Color.green(x) - Color.green(y)) + Math.abs(Color.blue(x) - Color.blue(y)) <= 6

    fun show(initial: Int, title: String = "Color", onPick: (Int) -> Unit) {
        val th = Th(cfg.b("dark", true))
        val accent = cfg.color("accent", 1)
        val old = initial or 0xFF000000.toInt()
        val st = PickerState(0f, 0f, 1f)
        st.set(old)

        lateinit var pv: PreviewView
        lateinit var hs: HueSatView
        lateinit var vs: ValueSliderView
        lateinit var hex: EditText
        val swatches = ArrayList<Pair<View, Int>>()
        var updatingHex = false

        fun styleSwatches() {
            val cur = st.color()
            for ((v, col) in swatches) {
                val on = close(col, cur)
                v.background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(col)
                    setStroke(if (on) dp(2) else dp(1), if (on) th.text else th.lineStrong)
                }
            }
        }

        fun sync(fromHex: Boolean) {
            pv.invalidate(); hs.invalidate(); vs.invalidate()
            if (!fromHex) {
                updatingHex = true
                hex.setText(hexOf(st.color()))
                updatingHex = false
            }
            styleSwatches()
        }

        fun label(t: String) = TextView(a).apply {
            text = t.uppercase(); textSize = 11f; setTextColor(th.sub)
            typeface = medium(); letterSpacing = 0.08f
            setPadding(dp(2), dp(14), 0, dp(8))
        }

        fun swatchRow(colors: List<Int>): LinearLayout {
            val row = LinearLayout(a).apply { gravity = Gravity.CENTER_VERTICAL }
            colors.forEachIndexed { i, col ->
                val v = View(a)
                v.setOnClickListener { st.set(col); sync(false) }
                swatches.add(v to col)
                row.addView(v, LinearLayout.LayoutParams(dp(34), dp(34)))
                if (i < colors.size - 1) row.addView(View(a), LinearLayout.LayoutParams(0, 1, 1f))
            }
            return row
        }

        val dlg = Dialog(a)
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val root = LinearLayout(a).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(16))
            background = roundedBg(th.card, 22f, d, th.lineStrong, 1f)
        }
        root.addView(TextView(a).apply {
            text = title; textSize = 17f; setTextColor(th.text); typeface = medium()
        })

        pv = PreviewView(a, st, old, th)
        root.addView(pv, LinearLayout.LayoutParams(-1, dp(52)).apply { topMargin = dp(12) })

        hs = HueSatView(a, st) { sync(false) }
        vs = ValueSliderView(a, st) { sync(false) }
        val pickRow = LinearLayout(a)
        pickRow.addView(hs, LinearLayout.LayoutParams(0, -1, 1f))
        pickRow.addView(vs, LinearLayout.LayoutParams(dp(34), -1).apply { leftMargin = dp(12) })
        root.addView(pickRow, LinearLayout.LayoutParams(-1, dp(196)).apply { topMargin = dp(12) })

        val hexRow = LinearLayout(a).apply { gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(12), 0, 0) }
        hexRow.addView(TextView(a).apply {
            text = "HEX"; textSize = 11.5f; setTextColor(th.sub); typeface = medium()
            letterSpacing = 0.08f
            setPadding(dp(2), 0, dp(10), 0)
        })
        hex = EditText(a).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            isSingleLine = true
            textSize = 14f
            fontFeatureSettings = "tnum"
            filters = arrayOf(InputFilter.LengthFilter(7))
            setTextColor(th.text)
            setPadding(dp(14), dp(10), dp(14), dp(10))
            background = roundedBg(th.cardAlt, 12f, d, th.line, 1f)
        }
        hex.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, x: Int, y: Int, z: Int) {}
            override fun onTextChanged(s: CharSequence?, x: Int, y: Int, z: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (updatingHex) return
                val t = s.toString().trim().removePrefix("#")
                if (t.length == 6 && t.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) {
                    st.set(Color.parseColor("#$t")); sync(true)
                }
            }
        })
        hexRow.addView(hex, LinearLayout.LayoutParams(0, -2, 1f))
        hexRow.addView(TextView(a).apply {
            text = "Reset"; textSize = 13f; setTextColor(th.sub); typeface = medium()
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(10), dp(6), dp(10))
            background = rippleBg(Color.TRANSPARENT, th.ripple, 10f, d)
            setOnClickListener { st.set(old); sync(false) }
        })
        root.addView(hexRow)

        root.addView(label("Palette"))
        root.addView(swatchRow(accents))
        root.addView(label("Neutrals"))
        root.addView(swatchRow(neutrals))
        val rec = recent()
        if (rec.isNotEmpty()) {
            root.addView(label("Recent"))
            root.addView(swatchRow(rec))
        }

        val btns = LinearLayout(a).apply { gravity = Gravity.END; setPadding(0, dp(18), 0, 0) }
        btns.addView(TextView(a).apply {
            text = "Cancel"; textSize = 14f; setTextColor(th.sub); typeface = medium()
            gravity = Gravity.CENTER
            setPadding(dp(18), dp(11), dp(18), dp(11))
            background = rippleBg(Color.TRANSPARENT, th.ripple, 12f, d)
            setOnClickListener { dlg.dismiss() }
        })
        btns.addView(TextView(a).apply {
            text = "Apply"; textSize = 14f; setTextColor(textOn(accent)); typeface = medium()
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(11), dp(24), dp(11))
            background = rippleBg(accent, th.ripple, 12f, d)
            setOnClickListener {
                val col = st.color()
                pushRecent(col)
                dlg.dismiss()
                onPick(col)
            }
        }, LinearLayout.LayoutParams(-2, -2).apply { leftMargin = dp(8) })
        root.addView(btns)

        val sv = ScrollView(a).apply { isVerticalScrollBarEnabled = false }
        sv.addView(root)
        dlg.setContentView(sv)
        dlg.window?.apply {
            setBackgroundDrawable(ColorDrawable(0))
            setDimAmount(if (th.dark) 0.72f else 0.42f)
            setLayout((a.resources.displayMetrics.widthPixels * 0.92f).toInt(), ViewGroup.LayoutParams.WRAP_CONTENT)
            setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }
        sync(false)
        dlg.show()
    }
}
