package com.dima.dimahome

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.*
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val bg = Color.rgb(15, 19, 27)
    private val cardBg = Color.rgb(27, 34, 46)
    private val accent = Color.rgb(91, 190, 137)
    private val muted = Color.rgb(174, 185, 199)
    private val executor = Executors.newSingleThreadExecutor()
    // Токен остаётся только в памяти приложения: не сохраняем его в GitHub или файлы.
    private var accessToken: String? = null
    private lateinit var content: LinearLayout
    private lateinit var status: TextView
    private lateinit var scenariosBox: LinearLayout
    private lateinit var devicesBox: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        buildScreen()
    }

    override fun onDestroy() {
        accessToken = null
        executor.shutdownNow()
        super.onDestroy()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(dp(20), dp(22), dp(20), dp(16))
        }
        val scroll = ScrollView(this)
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        content.addView(label("DimaHome", 32, Color.WHITE, true))
        content.addView(label("Управление умным домом", 15, muted))
        content.addView(gap(20))

        status = label("Не подключено к Яндексу", 14, muted)
        content.addView(card("Подключение", status))
        content.addView(gap(10))

        val connect = button("Ввести OAuth-токен")
        connect.setOnClickListener { showTokenDialog() }
        content.addView(connect, fullWidth())

        val refresh = button("Обновить устройства и сценарии")
        refresh.tag = "refresh"
        refresh.setOnClickListener { loadHome() }
        content.addView(refresh, fullWidth().apply { topMargin = dp(8) })

        val disconnect = button("Отключить")
        disconnect.setOnClickListener {
            accessToken = null
            status.text = "Не подключено к Яндексу"
            showEmpty()
            toast("Токен удалён из памяти приложения")
        }
        content.addView(disconnect, fullWidth().apply { topMargin = dp(8) })

        content.addView(gap(22))
        content.addView(label("Сценарии", 21, Color.WHITE, true))
        scenariosBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(scenariosBox)

        content.addView(gap(20))
        content.addView(label("Устройства", 21, Color.WHITE, true))
        devicesBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(devicesBox)

        setContentView(root)
        showEmpty()
    }

    private fun showTokenDialog() {
        val input = EditText(this).apply {
            hint = "OAuth Access Token"
            setSingleLine(true)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setTextColor(Color.WHITE)
            setHintTextColor(muted)
        }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(input, fullWidth())
            addView(label("Токен не сохраняется на устройстве. После перезапуска приложения его нужно будет ввести снова.", 12, muted))
        }
        android.app.AlertDialog.Builder(this)
            .setTitle("Подключение Яндекса")
            .setView(box)
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Подключить") { _, _ ->
                val value = input.text.toString().trim()
                if (value.isEmpty()) toast("Введи токен")
                else {
                    accessToken = value
                    loadHome()
                }
            }
            .show()
    }

    private fun loadHome() {
        val token = accessToken
        if (token.isNullOrBlank()) {
            showTokenDialog()
            return
        }
        status.text = "Подключаемся…"
        content.findViewWithTag<Button>("refresh")?.isEnabled = false
        executor.execute {
            try {
                val result = api("GET", "https://api.iot.yandex.net/v1.0/user/info", token)
                runOnUiThread {
                    status.text = "Подключено к Яндексу"
                    showData(result)
                    content.findViewWithTag<Button>("refresh")?.isEnabled = true
                }
            } catch (e: Exception) {
                runOnUiThread {
                    status.text = "Ошибка подключения"
                    content.findViewWithTag<Button>("refresh")?.isEnabled = true
                    toast(e.message ?: "Не удалось подключиться")
                }
            }
        }
    }

    private fun showData(data: JSONObject) {
        scenariosBox.removeAllViews()
        devicesBox.removeAllViews()

        val scenarios = data.optJSONArray("scenarios")
        if (scenarios == null || scenarios.length() == 0) {
            scenariosBox.addView(card("Сценариев нет", "Яндекс не вернул сценарии для этого аккаунта."))
        } else {
            for (i in 0 until scenarios.length()) {
                val item = scenarios.optJSONObject(i) ?: continue
                val id = item.optString("id")
                val name = item.optString("name").ifBlank { "Сценарий" }
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(14), dp(12), dp(14), dp(12))
                    setBackgroundColor(cardBg)
                    addView(label(name, 16, Color.WHITE, true))
                    addView(gap(8))
                    val run = button("Запустить")
                    run.isEnabled = id.isNotBlank()
                    run.setOnClickListener { launchScenario(id, name, run) }
                    addView(run, fullWidth())
                }
                scenariosBox.addView(row, fullWidth())
                scenariosBox.addView(gap(8))
            }
        }

        // В ответе Яндекса room у устройства содержит ID комнаты, а не её название.
        val roomNames = HashMap<String, String>()
        val rooms = data.optJSONArray("rooms")
        if (rooms != null) {
            for (i in 0 until rooms.length()) {
                val room = rooms.optJSONObject(i) ?: continue
                val roomId = room.optString("id")
                val roomName = room.optString("name")
                if (roomId.isNotBlank() && roomName.isNotBlank()) {
                    roomNames[roomId] = roomName
                }
            }
        }

        val devices = data.optJSONArray("devices")
        val deviceCount = devices?.length() ?: 0
        devicesBox.addView(label("Найдено устройств: $deviceCount", 13, muted))
        devicesBox.addView(gap(7))

        if (deviceCount == 0) {
            devicesBox.addView(card(
                "Яндекс не вернул устройства",
                "Сценарии загрузились, но массив devices в ответе API пустой. Нажми «Обновить устройства и сценарии». Если ничего не изменится, пришли экран этого раздела — добавим просмотр технического ответа API."
            ))
        } else {
            for (i in 0 until deviceCount) {
                val item = devices?.optJSONObject(i) ?: continue
                val name = item.optString("name").ifBlank { "Устройство без названия" }
                val type = item.optString("type")
                val roomId = item.optString("room")
                val roomName = roomNames[roomId].orEmpty()
                val typeLabel = when (type) {
                    "devices.types.smart_speaker.yandex.station" -> "🔊 Яндекс Станция"
                    "devices.types.light" -> "💡 Освещение"
                    "devices.types.socket" -> "🔌 Розетка"
                    "devices.types.sensor" -> "📡 Датчик"
                    "devices.types.thermostat" -> "🌡️ Термостат"
                    "devices.types.thermostat.ac" -> "❄️ Кондиционер"
                    "devices.types.media_device" -> "📺 Медиоустройство"
                    "devices.types.cooking" -> "🍳 Кухонное устройство"
                    "devices.types.vacuum_cleaner" -> "🧹 Пылесос"
                    else -> if (type.isBlank()) "Тип не указан" else type.removePrefix("devices.types.")
                }
                val details = buildString {
                    append(typeLabel)
                    if (roomName.isNotBlank()) append(" • $roomName")
                    else if (roomId.isNotBlank() && roomId != "null") append(" • Комната: $roomId")
                }
                devicesBox.addView(card(name, details))
                devicesBox.addView(gap(7))
            }
        }
    }

    private fun launchScenario(id: String, name: String, runButton: Button) {
        val token = accessToken ?: return
        runButton.isEnabled = false
        runButton.text = "Запускаем…"
        executor.execute {
            try {
                api("POST", "https://api.iot.yandex.net/v1.0/scenarios/$id/actions", token, "{}")
                runOnUiThread {
                    runButton.text = "Запущен"
                    runButton.isEnabled = true
                    toast("Команда запуска сценария «$name» отправлена")
                }
            } catch (e: Exception) {
                runOnUiThread {
                    runButton.text = "Запустить"
                    runButton.isEnabled = true
                    toast(e.message ?: "Ошибка запуска сценария")
                }
            }
        }
    }

    private fun api(method: String, address: String, token: String, body: String? = null): JSONObject {
        val connection = (URL(address).openConnection() as HttpURLConnection)
        try {
            connection.requestMethod = method
            connection.connectTimeout = 15000
            connection.readTimeout = 15000
            connection.setRequestProperty("Authorization", "Bearer $token")
            connection.setRequestProperty("Accept", "application/json")
            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code от Яндекса. Проверь токен и разрешения iot:view / iot:control.")
            }
            return if (response.isBlank()) JSONObject() else JSONObject(response)
        } finally {
            connection.disconnect()
        }
    }

    private fun showEmpty() {
        scenariosBox.removeAllViews()
        devicesBox.removeAllViews()
        scenariosBox.addView(card("Сценарии появятся здесь", "После подключения здесь будут сценарии и кнопки запуска."))
        devicesBox.addView(card("Устройства появятся здесь", "Здесь будут лампы, розетки, датчики и другие устройства."))
    }

    private fun card(title: String, description: String): View {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(13), dp(14), dp(13))
            setBackgroundColor(cardBg)
            addView(label(title, 16, Color.WHITE, true))
            addView(gap(6))
            addView(label(description, 13, muted))
        }
        return box
    }

    private fun card(title: String, description: View): View {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(13), dp(14), dp(13))
            setBackgroundColor(cardBg)
            addView(label(title, 16, Color.WHITE, true))
            addView(gap(6))
            addView(description)
        }
    }

    private fun button(value: String) = Button(this).apply {
        text = value
        isAllCaps = false
        setTextColor(Color.WHITE)
        setBackgroundTintList(android.content.res.ColorStateList.valueOf(accent))
    }

    private fun label(value: String, size: Int, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = value
            textSize = size.toFloat()
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.START
        }

    private fun gap(height: Int) = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(1, dp(height))
    }

    private fun fullWidth() = LinearLayout.LayoutParams(-1, dp(50))
    private fun toast(value: String) = Toast.makeText(this, value, Toast.LENGTH_LONG).show()
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}