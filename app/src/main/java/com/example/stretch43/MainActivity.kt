package com.example.stretch43

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private lateinit var button: Button
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        status = TextView(this).apply {
            textSize = 18f
            gravity = Gravity.CENTER
        }
        button = Button(this).apply {
            setOnClickListener { onToggle() }
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(64, 64, 64, 64)
            addView(status)
            addView(button)
        }
        setContentView(layout)
        refresh()
    }

    private fun refresh() {
        val on = StretchController.isStretched(this)
        status.text = if (on) "Растяг 4:3 включён" else "Растяг 4:3 выключен"
        button.text = if (on) "Выключить" else "Включить"
    }

    private fun onToggle() {
        val turnOn = !StretchController.isStretched(this)
        button.isEnabled = false
        Thread {
            val ok = if (turnOn) StretchController.enable() else StretchController.disable()
            runOnUiThread {
                button.isEnabled = true
                if (ok) {
                    StretchController.setStretched(this, turnOn)
                    refresh()
                } else {
                    Toast.makeText(this, "Нет root-доступа или ошибка команды", Toast.LENGTH_LONG).show()
                }
            }
        }.start()
    }
}
