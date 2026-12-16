package com.silverboost.app

import android.app.Activity
import android.app.ActivityManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.BatteryManager
import android.os.Bundle
import android.os.PowerManager
import android.os.StatFs
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import java.util.Locale

class MainActivity : Activity() {
    private val bg = Color.rgb(9, 11, 19)
    private val panel = Color.rgb(20, 24, 39)
    private val accent = Color.rgb(139, 124, 255)
    private val muted = Color.rgb(163, 170, 190)
    private var selectedPackage: String? = null
    private lateinit var gameSpinner: Spinner
    private lateinit var statusText: TextView
    private lateinit var metricsText: TextView
    private lateinit var prepText: TextView
    private var games: List<Pair<String, String>> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        refreshMetrics()
        findGames()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(20))
            setBackgroundColor(bg)
        }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, dp(16))
        }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val logo = TextView(this).apply {
            text = "✦"
            textSize = 26f
            setTextColor(accent)
            gravity = Gravity.CENTER
            background = rounded(accent, 14)
        }
        header.addView(logo, LinearLayout.LayoutParams(dp(48), dp(48)))
        val titleBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), 0, 0, 0)
        }
        titleBox.addView(label("SILVERBOOST", 20f, Color.WHITE, true))
        titleBox.addView(label("GAMING COMPANION  •  v1.0", 10f, muted, false))
        header.addView(titleBox)
        content.addView(header)
        content.addView(space(22))

        content.addView(label("ТВОЙ ИГРОВОЙ ПРОФИЛЬ", 11f, accent, true))
        content.addView(space(8))
        val deviceCard = card()
        deviceCard.addView(label("Samsung Galaxy A16", 19f, Color.WHITE, true))
        deviceCard.addView(label("MediaTek Helio G99  •  8 GB RAM", 13f, muted, false))
        deviceCard.addView(label("Цель: более стабильная работа Silver Palace", 12f, muted, false))
        content.addView(deviceCard)
        content.addView(space(16))

        content.addView(label("ВЫБЕРИ ИГРУ", 11f, accent, true))
        gameSpinner = Spinner(this)
        content.addView(gameSpinner, LinearLayout.LayoutParams(-1, dp(52)))
        content.addView(space(8))
        val launch = button("ЗАПУСТИТЬ SILVER PALACE")
        launch.setOnClickListener { launchSelectedGame() }
        content.addView(launch)
        content.addView(space(16))

        content.addView(label("СОСТОЯНИЕ УСТРОЙСТВА", 11f, accent, true))
        content.addView(space(8))
        val metricsCard = card()
        metricsText = label("Собираем показатели…", 14f, Color.WHITE, false)
        metricsCard.addView(metricsText)
        val refresh = smallButton("ОБНОВИТЬ ПОКАЗАТЕЛИ")
        refresh.setOnClickListener { refreshMetrics() }
        metricsCard.addView(space(10))
        metricsCard.addView(refresh)
        content.addView(metricsCard)
        content.addView(space(16))

        content.addView(label("ПОДГОТОВКА К ИГРЕ", 11f, accent, true))
        content.addView(space(8))
        val prepCard = card()
        prepText = label(
            "✓ Проверь, что телефон не перегрет\n✓ Отключи запись экрана, если она не нужна\n✓ Закрой тяжёлые приложения вручную\n✓ Уменьши графику и тени в настройках игры\n✓ Не играй во время зарядки, если телефон нагревается",
            13f, Color.WHITE, false
        )
        prepText.setLineSpacing(dp(5).toFloat(), 1f)
        prepCard.addView(prepText)
        content.addView(prepCard)
        content.addView(space(16))

        content.addView(label("БЫСТРЫЕ НАСТРОЙКИ", 11f, accent, true))
        content.addView(space(8))
        val settingsCard = card()
        settingsCard.addView(button("ОТКРЫТЬ НАСТРОЙКИ ТЕЛЕФОНА").apply {
            setOnClickListener { startActivity(Intent(Settings.ACTION_SETTINGS)) }
        })
        settingsCard.addView(space(8))
        settingsCard.addView(button("НАСТРОЙКИ SILVER PALACE").apply {
            setOnClickListener { openGameSettings() }
        })
        content.addView(settingsCard)
        content.addView(space(14))

        statusText = label(
            "Важно: Android не разрешает обычному приложению принудительно очищать RAM, завершать другие приложения или разгонять CPU/GPU. SilverBoost показывает доступные показатели и помогает подготовить телефон безопасными способами.",
            11f, muted, false
        )
        content.addView(statusText)

        setContentView(root)
    }

    private fun findGames() {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        @Suppress("DEPRECATION")
        val matches = packageManager.queryIntentActivities(intent, 0)
        games = matches.mapNotNull {
            val name = it.loadLabel(packageManager)?.toString() ?: return@mapNotNull null
            val pkg = it.activityInfo.packageName
            name to pkg
        }.distinctBy { it.second }.sortedBy { it.first.lowercase(Locale.getDefault()) }

        val preferred = games.filter { it.first.contains("Silver Palace", true) || it.second.contains("silver", true) }
        val display = if (preferred.isNotEmpty()) preferred else games
        val labels = if (display.isEmpty()) listOf("Игры с ярлыком не найдены") else display.map { it.first }
        gameSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, labels)
        gameSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectedPackage = display.getOrNull(position)?.second
                if (preferred.isEmpty() && display.isNotEmpty()) {
                    statusText.text = "Silver Palace не найдена автоматически. Выбери её в списке приложений, если она установлена."
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) { selectedPackage = null }
        }
    }

    private fun launchSelectedGame() {
        val pkg = selectedPackage
        if (pkg == null) {
            Toast.makeText(this, "Сначала выбери установленную игру", Toast.LENGTH_LONG).show()
            return
        }
        val launchIntent = packageManager.getLaunchIntentForPackage(pkg)
        if (launchIntent == null) {
            Toast.makeText(this, "Не удалось найти ярлык запуска этой игры", Toast.LENGTH_LONG).show()
            return
        }
        try {
            startActivity(launchIntent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, "Не удалось запустить игру", Toast.LENGTH_LONG).show()
        }
    }

    private fun openGameSettings() {
        val pkg = selectedPackage
        if (pkg == null) {
            Toast.makeText(this, "Сначала выбери игру", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg")))
        } catch (_: Exception) {
            Toast.makeText(this, "Настройки приложения недоступны", Toast.LENGTH_SHORT).show()
        }
    }

    private fun refreshMetrics() {
        val am = getSystemService(ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        val totalRam = mi.totalMem / (1024.0 * 1024.0 * 1024.0)
        val availRam = mi.availMem / (1024.0 * 1024.0 * 1024.0)
        val stat = StatFs(filesDir.absolutePath)
        val freeGb = stat.availableBytes / (1024.0 * 1024.0 * 1024.0)
        val battery = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val tempTenths = battery?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
        val temp = if (tempTenths >= 0) String.format(Locale.getDefault(), "%.1f°C", tempTenths / 10f) else "нет данных"
        val power = getSystemService(POWER_SERVICE) as PowerManager
        val thermal = if (android.os.Build.VERSION.SDK_INT >= 29) {
            when (power.currentThermalStatus) {
                PowerManager.THERMAL_STATUS_NONE -> "Норма"
                PowerManager.THERMAL_STATUS_LIGHT -> "Небольшой нагрев"
                PowerManager.THERMAL_STATUS_MODERATE -> "Умеренный нагрев"
                PowerManager.THERMAL_STATUS_SEVERE -> "Сильный нагрев"
                PowerManager.THERMAL_STATUS_CRITICAL -> "Критический нагрев"
                PowerManager.THERMAL_STATUS_EMERGENCY -> "Аварийный нагрев"
                else -> "Неизвестно"
            }
        } else "Недоступно на этой версии Android"
        metricsText.text = String.format(
            Locale.getDefault(),
            "Доступно RAM: %.1f ГБ из %.1f ГБ\\nСвободное место: %.1f ГБ\\nТемпература батареи: %s\\nТепловое состояние Android: %s\\n\\nFPS и загрузку GPU других приложений Android не предоставляет обычным приложениям.",
            availRam, totalRam, freeGb, temp, thermal
        )
    }

    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(15), dp(16), dp(15))
        background = rounded(panel, 18)
    }

    private fun label(text: String, size: Float, color: Int, bold: Boolean): TextView =
        TextView(this).apply {
            this.text = text
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }

    private fun button(text: String): TextView = TextView(this).apply {
        this.text = text
        textSize = 12f
        setTextColor(Color.WHITE)
        gravity = Gravity.CENTER
        typeface = Typeface.DEFAULT_BOLD
        setPadding(dp(12), dp(15), dp(12), dp(15))
        background = rounded(accent, 14)
        isClickable = true
        isFocusable = true
    }

    private fun smallButton(text: String): TextView = TextView(this).apply {
        this.text = text
        textSize = 11f
        setTextColor(Color.WHITE)
        gravity = Gravity.CENTER
        setPadding(dp(10), dp(11), dp(10), dp(11))
        background = rounded(Color.rgb(53, 58, 83), 12)
        isClickable = true
        isFocusable = true
    }

    private fun rounded(color: Int, radius: Int): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }

    private fun space(height: Int): View = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(1, dp(height))
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
