package com.example.stretch43

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import java.util.concurrent.Executors

class AppWatcherService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private val exec = Executors.newSingleThreadExecutor()
    private var lastPkg: String? = null
    private var inGame = false
    private var lastRotation: Int? = null

    private val tick = object : Runnable {
        override fun run() {
            exec.execute { check() }
            handler.postDelayed(this, 1500)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val channelId = "watcher"
        val notification: Notification
        if (Build.VERSION.SDK_INT >= 26) {
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(
                NotificationChannel(channelId, "Авто-режим", NotificationManager.IMPORTANCE_LOW)
            )
            notification = Notification.Builder(this, channelId)
                .setContentTitle("Растяг 4:3: слежу за игрой")
                .setSmallIcon(android.R.drawable.ic_menu_crop)
                .build()
        } else {
            @Suppress("DEPRECATION")
            notification = Notification.Builder(this)
                .setContentTitle("Растяг 4:3: слежу за игрой")
                .setSmallIcon(android.R.drawable.ic_menu_crop)
                .build()
        }

        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(1, notification)
        }

        handler.removeCallbacks(tick)
        handler.post(tick)
        return START_STICKY
    }

    private fun check() {
        val pkg = foregroundPackage()
        val nowInGame = pkg != null && pkg in GAME_PACKAGES

        if (nowInGame != inGame) {
            inGame = nowInGame
            if (nowInGame) enterGame() else exitGame()
            return
        }

        // Пока игра открыта, следим за поворотом и пересчитываем размер
        if (inGame && prefs().getBoolean("game_stretch", false)) {
            val rot = StretchController.currentRotation()
            if (rot != null && rot != lastRotation) {
                lastRotation = rot
                StretchController.enable(this)
            }
        }
    }

    private fun enterGame() {
        RefreshRateController.enable(this, 120)
        lastRotation = null
        if (prefs().getBoolean("game_stretch", false)) {
            StretchController.enable(this)
            StretchController.setStretched(this, true)
        }
    }

    private fun exitGame() {
        if (RefreshRateController.isOn(this)) {
            RefreshRateController.disable(this)
        }
        if (StretchController.isStretched(this)) {
            StretchController.disable()
            StretchController.setStretched(this, false)
        }
        lastRotation = null
    }

    /** Возвращает пакет приложения, которое последним вышло на передний план. */
    private fun foregroundPackage(): String? {
        val usm = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val now = System.currentTimeMillis()
        val events = usm.queryEvents(now - 60 * 60 * 1000L, now)
        val e = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(e)
            if (e.eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
                e.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
            ) {
                lastPkg = e.packageName
            }
        }
        return lastPkg
    }

    private fun prefs() = getSharedPreferences("watcher", Context.MODE_PRIVATE)

    override fun onDestroy() {
        handler.removeCallbacks(tick)
        exec.execute { if (inGame) exitGame() }
        exec.shutdown()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        val GAME_PACKAGES = setOf(
            "com.tencent.ig",
            "com.pubg.krmobile",
            "com.pubg.imobile",
            "com.tencent.iglite",
            "com.tencent.igfit"
        )

        fun start(context: Context) {
            context.startForegroundService(Intent(context, AppWatcherService::class.java))
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, AppWatcherService::class.java))
        }
    }
}
