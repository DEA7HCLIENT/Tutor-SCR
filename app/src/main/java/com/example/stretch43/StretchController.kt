package com.example.stretch43

import android.content.Context

object StretchController {

    data class Ratio(val label: String, val a: Int, val b: Int)

    val RATIOS = listOf(
        Ratio("4:3", 4, 3),
        Ratio("16:9", 16, 9),
        Ratio("16:10", 16, 10),
        Ratio("21:9", 21, 9)
    )

    private const val PREFS = "stretch"
    private const val KEY_ON = "stretched"
    private const val KEY_RATIO = "ratio_index"

    fun isStretched(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ON, false)

    fun setStretched(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean(KEY_ON, value).apply()
    }

    fun selectedIndex(context: Context): Int =
        prefs(context).getInt(KEY_RATIO, 0)

    fun setSelectedIndex(context: Context, index: Int) {
        prefs(context).edit().putInt(KEY_RATIO, index).apply()
    }

    /**
     * Ставит выбранное соотношение. Размер задаётся в естественной (портретной)
     * ориентации, поэтому команду можно повторять после каждого поворота:
     * физический размер не меняется, и результат пересчитывается заново.
     */
    fun enable(context: Context): Boolean {
        val ratio = RATIOS[selectedIndex(context)]
        val (short, long) = physicalSize() ?: return false

        var width = short
        var height = short * ratio.b / ratio.a
        if (height > long) {
            height = long
            width = long * ratio.a / ratio.b
        }

        val result = ShizukuShell.run("wm size ${width}x${height}")
        return result?.first == 0
    }

    /** Возвращает обычный размер экрана. */
    fun disable(): Boolean {
        val result = ShizukuShell.run("wm size reset")
        return result?.first == 0
    }

    /**
     * Текущая ориентация экрана: 0, 1, 2 или 3 (поворот по 90°).
     * Возвращает null, если узнать не удалось.
     */
    fun currentRotation(): Int? {
        val out = ShizukuShell.run("dumpsys input | grep -m1 SurfaceOrientation")?.second
            ?: return null
        return Regex("SurfaceOrientation: (\\d)").find(out)?.groupValues?.get(1)?.toInt()
    }

    /** Возвращает (короткая сторона, длинная сторона) физического экрана. */
    private fun physicalSize(): Pair<Int, Int>? {
        val out = ShizukuShell.run("wm size")?.second ?: return null
        val m = Regex("Physical size: (\\d+)x(\\d+)").find(out) ?: return null
        val w = m.groupValues[1].toInt()
        val h = m.groupValues[2].toInt()
        return minOf(w, h) to maxOf(w, h)
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
