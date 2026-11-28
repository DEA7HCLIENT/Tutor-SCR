package com.example.stretch43

import android.content.Context

object RefreshRateController {

    private const val PREFS = "refresh"
    private const val KEY_ON = "on"
    private const val KEY_MIN = "orig_min"
    private const val KEY_PEAK = "orig_peak"

    fun isOn(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ON, false)

    fun enable(context: Context, hz: Int): Boolean {
        val p = prefs(context)
        if (!isOn(context)) {
            val min = readSetting("min_refresh_rate") ?: "60.0"
            val peak = readSetting("peak_refresh_rate") ?: "60.0"
            p.edit().putString(KEY_MIN, min).putString(KEY_PEAK, peak).apply()
        }
        val ok = writeRate("$hz.0", "$hz.0")
        if (ok) p.edit().putBoolean(KEY_ON, true).apply()
        return ok
    }

    fun disable(context: Context): Boolean {
        val p = prefs(context)
        val min = p.getString(KEY_MIN, "60.0") ?: "60.0"
        val peak = p.getString(KEY_PEAK, "60.0") ?: "60.0"
        val ok = writeRate(min, peak)
        if (ok) p.edit().putBoolean(KEY_ON, false).apply()
        return ok
    }

    private fun writeRate(min: String, peak: String): Boolean {
        val a = ShizukuShell.run("settings put secure min_refresh_rate $min")?.first == 0
        val b = ShizukuShell.run("settings put secure peak_refresh_rate $peak")?.first == 0
        return a && b
    }

    private fun readSetting(key: String): String? {
        val out = ShizukuShell.run("settings get secure $key")?.second?.trim() ?: return null
        return if (out.isEmpty() || out == "null") null else out
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
