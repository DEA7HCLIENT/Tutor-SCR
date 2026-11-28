package com.example.stretch43

import android.content.Context

object StretchController {

    private const val PREFS = "stretch"
    private const val KEY = "stretched"

    fun isStretched(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY, false)

    fun setStretched(context: Context, value: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY, value).apply()
    }

    /** Включает растяг до 3:4 (портрет) от физического размера экрана. */
    fun enable(): Boolean {
        val (w, h) = physicalSize() ?: return false
        val width = minOf(w, h)
        val height = width * 4 / 3
        return su("wm size ${width}x${height}")?.first == 0
    }

    /** Возвращает обычный размер экрана. */
    fun disable(): Boolean = su("wm size reset")?.first == 0

    private fun physicalSize(): Pair<Int, Int>? {
        val out = su("wm size")?.second ?: return null
        val m = Regex("Physical size: (\\d+)x(\\d+)").find(out) ?: return null
        return m.groupValues[1].toInt() to m.groupValues[2].toInt()
    }

    /** Выполняет команду от root. Возвращает код выхода и stdout. */
    private fun su(command: String): Pair<Int, String>? = try {
        val process = Runtime.getRuntime().exec(arrayOf("su", "-c", command))
        val out = process.inputStream.bufferedReader().readText()
        process.waitFor() to out
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}
