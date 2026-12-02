package com.dima.dimahome

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private val backgroundColor = Color.rgb(15, 19, 27)
    private val cardColor = Color.rgb(27, 34, 46)
    private val accentColor = Color.rgb(91, 190, 137)
    private lateinit var content: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = backgroundColor
        window.navigationBarColor = backgroundColor
        window.decorView.systemUiVisibility = 0
        showHome()
    }

    private fun showHome() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(backgroundColor)
            setPadding(dp(22), dp(24), dp(22), dp(20))
        }

        val scroll = ScrollView(this)
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        content.addView(text("DimaHome", 32, Color.WHITE, true))
        content.addView(text("Управление умным домом", 15, Color.LTGRAY))
        content.addView(space(28))

        content.addView(section("Мой дом"))
        content.addView(card(
            "Подключение к Яндексу",
            "Здесь появится авторизация через Яндекс ID. API-токены не нужно вставлять прямо в код приложения."
        ))
        content.addView(space(18))

        content.addView(section("Сценарии"))
        content.addView(card(
            "Пока нет подключённых сценариев",
            "После авторизации здесь появится список сценариев и кнопки для их запуска."
        ))
        content.addView(space(18))

        content.addView(section("Устройства"))
        content.addView(card(
            "Устройства умного дома",
            "Здесь будут отображаться лампы, розетки, датчики и другие устройства."
        ))
        content.addView(space(24))

        val connect = Button(this).apply {
            text = "Подключить Яндекс ID"
            isAllCaps = false
            setTextColor(Color.WHITE)
            setBackgroundTintList(android.content.res.ColorStateList.valueOf(accentColor))
            setOnClickListener {
                android.widget.Toast.makeText(
                    this@MainActivity,
                    "Авторизацию добавим следующим этапом",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            }
        }
        content.addView(connect, LinearLayout.LayoutParams(-1, dp(52)))
        setContentView(root)
    }

    private fun section(value: String) =
        text(value, 20, Color.WHITE, true).apply {
            setPadding(0, 0, 0, dp(10))
        }

    private fun card(title: String, description: String): View {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(15), dp(16), dp(15))
            setBackgroundColor(cardColor)
            addView(text(title, 16, Color.WHITE, true))
            addView(space(7))
            addView(text(description, 14, Color.LTGRAY))
        }
    }

    private fun text(
        value: String,
        size: Int,
        color: Int,
        bold: Boolean = false
    ) = TextView(this).apply {
        text = value
        textSize = size.toFloat()
        setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
        gravity = Gravity.START
    }

    private fun space(height: Int) = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(1, dp(height))
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
