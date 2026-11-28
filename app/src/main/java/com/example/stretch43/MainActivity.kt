package com.example.stretch43

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import android.widget.AdapterView
import android.view.View
import rikka.shizuku.Shizuku

class MainActivity : Activity(), Shizuku.OnRequestPermissionResultListener {

    private lateinit var shizukuButton: Button
    private lateinit var usageButton: Button
    private lateinit var watcherStatus: TextView
    private lateinit var watcherButton: Button
    private lateinit var gameStretchBox: CheckBox
    private lateinit var ratioSpinner: Spinner
    private lateinit var stretchStatus: TextView
    private lateinit var stretchButton: Button
    private lateinit var rateStatus: TextView
    private lateinit var rateButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        shizukuButton = Button(this).apply { setOnClickListener { onShizukuClick() } }

        usageButton = Button(this).apply {
            text = "Выдать доступ к статистике"
            setOnClickListener { onUsageClick() }
        }

        watcherStatus = TextView(this).apply { textSize = 18f; gravity = Gravity.CENTER }
        watcherButton = Button(this).apply { setOnClickListener { onWatcherToggle() } }

        gameStretchBox = CheckBox(this).apply {
            text = "Растяг 4:3 тоже в игре"
            isChecked = prefs().getBoolean("game_stretch", false)
            setOnCheckedChangeListener { _, checked ->
                prefs().edit().putBoolean("game_stretch", checked).apply()
            }
        }

        stretchStatus = TextView(this).apply { textSize = 18f; gravity = Gravity.CENTER }

        ratioSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@MainActivity,
                android.R.layout.simple_spinner_dropdown_item,
                StretchController.RATIOS.map { it.label }
            )
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                    StretchController.setSelectedIndex(this@MainActivity, pos)
                    refresh()
                }
                override fun onNothingSelected(p: AdapterView<*>?) {}
            }
        }

        stretchButton = Button(this).apply { setOnClickListener { onStretchToggle() } }

        rateStatus = TextView(this).apply { textSize = 18f; gravity = Gravity.CENTER }
        rateButton = Button(this).apply { setOnClickListener { onRateToggle() } }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(64, 64, 64, 64)
            addView(shizukuButton)
            addView(usageButton)
            addView(watcherStatus)
            addView(watcherButton)
            addView(gameStretchBox)
            addView(stretchStatus)
            addView(ratioSpinner)
            addView(stretchButton)
            addView(rateStatus)
            addView(rateButton)
        }
        setContentView(layout)

        Shizuku.addRequestPermissionResultListener(this)
        ratioSpinner.setSelection(StretchController.selectedIndex(this))
        refresh()
    }

    override fun onDestroy() {
        Shizuku.removeRequestPermissionResultListener(this)
        super.onDestroy()
    }

    override fun onRequestPermissionResult(requestCode: Int, grantResult: Int) {
        if (requestCode == ShizukuShell.REQUEST_CODE) refresh()
    }

    private fun refresh() {
        val shizukuReady = ShizukuShell.isAvailable() && ShizukuShell.hasPermission()
        shizukuButton.text = when {
            !ShizukuShell.isAvailable() -> "Запустите Shizuku"
            !ShizukuShell.hasPermission() -> "Выдать доступ Shizuku"
            else -> "Shizuku подключён"
        }
        shizukuButton.isEnabled = !shizukuReady

        val watching = isWatcherRunning()
        watcherStatus.text = if (watching) "Авто-режим включён: слежу за PUBG" else "Авто-режим выключен"
        watcherButton.text = if (watching) "Выключить авто-режим" else "Включить авто-режим"
        watcherButton.isEnabled = shizukuReady

        val ratio = StretchController.RATIOS[StretchController.selectedIndex(this)].label
        val stretchOn = StretchController.isStretched(this)
        stretchStatus.text = if (stretchOn) "Растяг $ratio включён" else "Растяг $ratio выключен"
        stretchButton.text = if (stretchOn) "Выключить растяг" else "Включить растяг"
        stretchButton.isEnabled = shizukuReady

        val rateOn = RefreshRateController.isOn(this)
        rateStatus.text = if (rateOn) "120 Гц включено" else "120 Гц выключено"
        rateButton.text = if (rateOn) "Выключить 120 Гц" else "Включить 120 Гц"
        rateButton.isEnabled = shizukuReady
    }

    private fun isWatcherRunning(): Boolean =
        prefs().getBoolean("watcher_on", false)

    private fun onUsageClick() {
        if (!ShizukuShell.hasPermission()) {
            toast("Сначала выдайте доступ Shizuku")
            return
        }
        Thread {
            val ok = ShizukuShell.run(
                "appops set com.example.stretch43 GET_USAGE_STATS allow"
            )?.first == 0
            runOnUiThread {
                toast(if (ok) "Доступ к статистике выдан" else "Не удалось выдать доступ")
            }
        }.start()
    }

    private fun onWatcherToggle() {
        val turnOn = !isWatcherRunning()
        prefs().edit().putBoolean("watcher_on", turnOn).apply()
        if (turnOn) {
            AppWatcherService.start(this)
        } else {
            AppWatcherService.stop(this)
        }
        refresh()
    }

    private fun onShizukuClick() {
        when {
            !ShizukuShell.isAvailable() -> toast("Откройте Shizuku и запустите сервис")
            !ShizukuShell.hasPermission() -> ShizukuShell.requestPermission()
        }
    }

    private fun onStretchToggle() {
        val turnOn = !StretchController.isStretched(this)
        stretchButton.isEnabled = false
        Thread {
            val ok = if (turnOn) StretchController.enable(this) else StretchController.disable()
            runOnUiThread {
                stretchButton.isEnabled = true
                if (ok) {
                    StretchController.setStretched(this, turnOn)
                    refresh()
                } else {
                    toast("Не удалось изменить экран")
                }
            }
        }.start()
    }

    private fun onRateToggle() {
        val turnOn = !RefreshRateController.isOn(this)
        rateButton.isEnabled = false
        Thread {
            val ok = if (turnOn) RefreshRateController.enable(this, 120) else RefreshRateController.disable(this)
            runOnUiThread {
                rateButton.isEnabled = true
                if (ok) refresh() else toast("Не удалось изменить частоту")
            }
        }.start()
    }

    private fun prefs() = getSharedPreferences("watcher", MODE_PRIVATE)

    private fun toast(text: String) {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show()
    }
}
