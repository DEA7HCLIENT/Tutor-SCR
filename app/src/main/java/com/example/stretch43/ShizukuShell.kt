package com.example.stretch43

import rikka.shizuku.Shizuku

object ShizukuShell {

    const val REQUEST_CODE = 1001

    fun isAvailable(): Boolean =
        try {
            Shizuku.pingBinder()
        } catch (e: Exception) {
            false
        }

    fun hasPermission(): Boolean =
        try {
            Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED
        } catch (e: Exception) {
            false
        }

    fun requestPermission() {
        Shizuku.requestPermission(REQUEST_CODE)
    }

    /** Выполняет команду с правами shell через Shizuku. Возвращает код выхода и stdout. */
    fun run(command: String): Pair<Int, String>? = try {
        val method = Shizuku::class.java.getDeclaredMethod(
            "newProcess",
            Array<String>::class.java,
            Array<String>::class.java,
            String::class.java
        )
        method.isAccessible = true
        val process = method.invoke(
            null,
            arrayOf("sh", "-c", command),
            null,
            null
        ) as Process
        val out = process.inputStream.bufferedReader().readText()
        process.waitFor() to out
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}
