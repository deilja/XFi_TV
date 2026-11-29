package online.deilja.xfitv

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(10, 15, 28)
        window.navigationBarColor = Color.rgb(10, 15, 28)

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(56, 32, 56, 32)
            setBackgroundColor(Color.rgb(10, 15, 28))
        }
        page.addView(TextView(this).apply {
            text = "XFi TV"
            textSize = 38f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        })
        page.addView(TextView(this).apply {
            text = "Локальный сетевой помощник для Android TV"
            textSize = 18f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 28)
        })
        status = TextView(this).apply {
            text = "Состояние: движок DPI ещё не подключён"
            textSize = 20f
            setTextColor(Color.rgb(255, 190, 90))
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 24)
        }
        page.addView(status)
        page.addView(tvButton("Проверить сеть") {
            status.text = "Сеть доступна для проверки. DPI-движок пока не активен."
        })
        page.addView(tvButton("Настройки") {
            status.text = "Профили и стратегии появятся после интеграции движка."
        })
        page.addView(tvButton("О проекте") {
            status.text = "XFi TV 1.0.0 · Android 11+ · ARM64 · без Root"
        })
        setContentView(page)
    }

    private fun tvButton(label: String, action: () -> Unit): Button =
        Button(this).apply {
            text = label
            textSize = 18f
            isFocusable = true
            isFocusableInTouchMode = true
            setOnClickListener { action() }
            layoutParams = LinearLayout.LayoutParams(420, 72).apply {
                gravity = Gravity.CENTER
                setMargins(0, 8, 0, 8)
            }
        }
}
