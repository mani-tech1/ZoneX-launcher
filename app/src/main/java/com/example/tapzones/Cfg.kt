package com.example.tapzones

import android.content.Context
import java.security.MessageDigest
import java.security.SecureRandom

/** Restrained monochrome + calm accent palette. Backwards-compatible with saved 0-9 indices. */
val PALETTE = intArrayOf(
    0xFFF4F4F5.toInt(), // 0: crisp off-white
    0xFF5B8DEF.toInt(), // 1: calm signal blue (default accent)
    0xFF6BB58A.toInt(), // 2: muted sage
    0xFFE5B567.toInt(), // 3: soft amber
    0xFFE07A5F.toInt(), // 4: warm coral
    0xFFD45D6A.toInt(), // 5: rose
    0xFF9B87F5.toInt(), // 6: soft violet
    0xFF4FB3BF.toInt(), // 7: slate teal
    0xFF8E8E93.toInt(), // 8: neutral zinc
    0xFF0A0A0C.toInt()  // 9: OLED charcoal black
)

/** Old settings stored a palette index (0-9); the picker stores a full ARGB colour. Both work. */
fun resolveColor(v: Int): Int = if (v in PALETTE.indices) PALETTE[v] else v

class Cfg(ctx: Context) {
    private val p = ctx.getSharedPreferences("cfg", 0)
    fun b(k: String, d: Boolean) = p.getBoolean(k, d)
    fun i(k: String, d: Int) = p.getInt(k, d)
    fun s(k: String, d: String): String = p.getString(k, d) ?: d
    fun set(k: String, v: Boolean) { p.edit().putBoolean(k, v).apply() }
    fun set(k: String, v: Int) { p.edit().putInt(k, v).apply() }
    fun setS(k: String, v: String) { p.edit().putString(k, v).apply() }
    fun raw(k: String): Any? = p.all[k]
    fun putAny(k: String, v: Any) {
        when (v) { is Boolean -> set(k, v); is Int -> set(k, v); is String -> setS(k, v) }
    }
    fun color(k: String, d: Int): Int = resolveColor(i(k, d))
    fun hidden(): Set<String> = p.getStringSet("hidden", emptySet()) ?: emptySet()
    fun setHidden(s: Set<String>) { p.edit().putStringSet("hidden", HashSet(s)).apply() }

    fun resetAll() {
        val h = p.getString("pin_h", null); val sl = p.getString("pin_s", null); val hid = hidden()
        val e = p.edit().clear()
        if (h != null) { e.putString("pin_h", h); e.putString("pin_s", sl) }
        e.putStringSet("hidden", HashSet(hid))
        e.apply()
    }

    fun hasPin() = p.getString("pin_h", null) != null
    private fun hash(salt: String, pin: String) =
        MessageDigest.getInstance("SHA-256").digest((salt + pin).toByteArray()).joinToString("") { "%02x".format(it) }
    fun setPin(pin: String?) {
        if (pin == null) { p.edit().remove("pin_h").remove("pin_s").apply(); return }
        val b = ByteArray(8); SecureRandom().nextBytes(b)
        val salt = b.joinToString("") { "%02x".format(it) }
        p.edit().putString("pin_s", salt).putString("pin_h", hash(salt, pin)).apply()
    }
    fun checkPin(pin: String): Boolean {
        val h = p.getString("pin_h", null) ?: return true
        return hash(p.getString("pin_s", "") ?: "", pin) == h
    }
}
