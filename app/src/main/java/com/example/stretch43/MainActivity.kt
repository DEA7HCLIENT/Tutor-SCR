package com.example.stretch43

import android.app.Activity
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.Gravity
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import rikka.shizuku.Shizuku

class MainActivity : Activity(), Shizuku.OnRequestPermissionResultListener {

    private lateinit var stretchStatus: TextView
    private lateinit var ratioSpinner: Spinner
    private lateinit var stretchButton: Button
    private lateinit var rateStatus: TextView
    private lateinit var rateButton: Button
    private lateinit var shizukuButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        stretchStatus = TextView(this).apply { textSize = 18f; gravity = Gravity.CENTER }

        ratioSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@MainActivity,
                android.R.layout.simple_spinner_dropdown_item,
                StretchController.RATIOS.map { it.label }
            )
            onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
                override fun onItemSelected(p: android.widget.AdapterView<*>?, v: android.view.View?, pos: Int, id: Long) {
                    StretchController.setSelectedIndex(this@MainActivity, pos)
                }
                override fun onNothingSelected(p: android.widget.AdapterView<*>?) {}
            }
        }

        stretchButton = Button(this).apply { setOnClickListener { onStretchToggle() } }

        rateStatus = TextView(this).apply { textSize = 18f; gravity = Gravity.CENTER }
        rateButton = Button(this).apply { setOnClickListener { onRateToggle() } }

        shizukuButton = Button(this).apply {
            setOnClickListener { onShizukuClick() }
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(64, 64, 64, 64)
            addView(shizukuButton)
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

    private fun toast(text: String) {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show()
    }
}
