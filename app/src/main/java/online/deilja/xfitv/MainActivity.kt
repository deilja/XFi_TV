package online.deilja.xfitv

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.net.VpnService
import android.os.Build
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var root: LinearLayout
    private lateinit var content: LinearLayout

    private val background = Color.rgb(9, 14, 27)
    private val surface = Color.rgb(19, 28, 47)
    private val surfaceRaised = Color.rgb(27, 39, 62)
    private val accent = Color.rgb(85, 155, 255)
    private val muted = Color.rgb(164, 178, 201)
    private val warning = Color.rgb(255, 190, 96)
    private val white = Color.WHITE

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = background
        window.navigationBarColor = background
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LOW_PROFILE
        showHome()
    }

    private fun basePage(title: String, subtitle: String): LinearLayout {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(42), dp(24), dp(42), dp(22))
            setBackgroundColor(background)
            isFocusable = true
            isFocusableInTouchMode = true
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(TextView(this).apply {
            text = "XFi"
            textSize = 30f
            setTypeface(null, Typeface.BOLD)
            setTextColor(white)
        })
        header.addView(TextView(this).apply {
            text = "  TV"
            textSize = 30f
            setTypeface(null, Typeface.NORMAL)
            setTextColor(accent)
        })
        val spacer = View(this)
        header.addView(spacer, LinearLayout.LayoutParams(0, 1, 1f))
        header.addView(TextView(this).apply {
            text = "ТЕЛЕВИЗОР  •  64 БИТА"
            textSize = 12f
            setTextColor(muted)
        })
        root.addView(header, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(42)
        ))

        root.addView(TextView(this).apply {
            text = title
            textSize = 27f
            setTypeface(null, Typeface.BOLD)
            setTextColor(white)
            setPadding(0, dp(22), 0, dp(4))
        })
        root.addView(TextView(this).apply {
            text = subtitle
            textSize = 15f
            setTextColor(muted)
        })

        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
            addView(content)
        }
        root.addView(scroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        root.addView(TextView(this).apply {
            text = "XFi TV  •  Локальная обработка трафика  •  Без прав суперпользователя"
            textSize = 11f
            setTextColor(Color.rgb(105, 121, 148))
            gravity = Gravity.CENTER
            setPadding(0, dp(10), 0, 0)
        })
        setContentView(root)
        return content
    }

    private fun showHome() {
        basePage("Добро пожаловать", "Управление локальными сетевыми функциями телевизора")
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
        }

        val hero = panel().apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(22), dp(24), dp(22))
        }
        hero.addView(label("ТЕКУЩЕЕ СОСТОЯНИЕ", 12f, accent, true))
        hero.addView(label("Движок не подключён", 25f, white, true).apply {
            setPadding(0, dp(14), 0, dp(8))
        })
        hero.addView(label(
            "Приложение пока работает в режиме интерфейса. Интернет и настройки сети не изменяются.",
            15f, muted, false
        ))
        hero.addView(label("Следующий этап", 14f, white, true).apply {
            setPadding(0, dp(24), 0, dp(6))
        })
        hero.addView(label(
            "Подключение сетевого туннеля и совместимого модуля обхода DPI с проверкой реальной передачи данных.",
            14f, muted, false
        ))
        val heroParams = LinearLayout.LayoutParams(0, dp(300), 1.25f)
        heroParams.setMargins(0, 0, dp(18), 0)
        row.addView(hero, heroParams)

        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        actions.addView(actionCard("01", "Диагностика", "Проверка готовности компонентов") {
            showDiagnostics()
        })
        actions.addView(actionCard("02", "Профили", "Выбор режима работы") {
            showProfiles()
        })
        actions.addView(actionCard("03", "Настройки", "Параметры приложения") {
            showSettings()
        })
        actions.addView(actionCard("04", "О проекте", "Версия и техническая информация") {
            showAbout()
        })
        row.addView(actions, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        content.addView(row)
        content.addView(label(
            "Важно: кнопка запуска обхода появится только после реализации и проверки полного сетевого тракта.",
            13f, warning, false
        ).apply { setPadding(0, dp(16), 0, 0) })
        root.post { actions.getChildAt(0)?.requestFocus() }
    }

    private fun showDiagnostics() {
        basePage("Диагностика", "Состояние компонентов XFi TV")
        addInfoCard("Интерфейс", "Готов", "Экран и управление пультом доступны.", accent)

        val androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
        addInfoCard("Версия Android", androidVersion, "Версия системы, обнаруженная на этом телевизоре.", accent)

        val abi = Build.SUPPORTED_ABIS.firstOrNull() ?: "Не определена"
        val arm64Ready = Build.SUPPORTED_ABIS.contains("arm64-v8a")
        addInfoCard(
            "Архитектура устройства",
            if (arm64Ready) "ARM64 поддерживается" else "ARM64 не обнаружена",
            "Основная архитектура: $abi. Сборка проекта рассчитана на arm64-v8a.",
            if (arm64Ready) accent else warning
        )

        val vpnPermissionRequired = VpnService.prepare(this) != null
        addInfoCard(
            "Разрешение VPN",
            if (vpnPermissionRequired) "Не выдано" else "Уже выдано",
            if (vpnPermissionRequired)
                "Системное разрешение ещё не предоставлено. Запрос пока не запускается: сетевой тракт не готов."
            else
                "Разрешение ранее предоставлено. Само по себе оно не означает, что туннель запущен.",
            if (vpnPermissionRequired) warning else accent
        )

        addInfoCard("Сетевой туннель (VPN / TUN)", "Не реализовано", "Туннель пока не создаётся. Трафик устройства не перехватывается.", warning)
        addInfoCard("DPI-движок", "Не подключён", "Модуль обработки пакетов непосредственно на устройстве ещё предстоит разработать.", warning)
        addInfoCard("Проверка обхода", "Недоступна", "Результат нельзя достоверно проверить до интеграции движка и транспортного слоя.", muted)
        addBackButton()
    }

    private fun showProfiles() {
        basePage("Профили работы", "Профили будут доступны после интеграции сетевого движка")
        addInfoCard("Автоматический", "В разработке", "Автоматический подбор стратегии по результатам диагностики.", muted)
        addInfoCard("YouTube и видеосервисы", "В разработке", "Отдельный режим для видеотрафика, включая современные протоколы передачи данных.", muted)
        addInfoCard("Мессенджеры", "В разработке", "Профиль для Telegram, Discord и других поддерживаемых приложений.", muted)
        addBackButton()
    }

    private fun showSettings() {
        basePage("Настройки", "Параметры интерфейса и будущего сетевого модуля")
        addInfoCard("Запуск вместе с ТВ", "Пока недоступно", "Автозапуск будет добавлен после завершения фонового сервиса.", muted)
        addInfoCard("Уведомления", "Пока недоступно", "Системное уведомление будет показывать фактическое состояние сервиса.", muted)
        addInfoCard("Защита соединения", "Обязательная проверка", "Перед запуском сетевого туннеля приложение должно проверить готовность всех компонентов, иначе доступ к интернету может пропасть.", warning)
        addBackButton()
    }

    private fun showAbout() {
        basePage("О проекте", "Самостоятельное приложение для Android TV")
        addInfoCard("XFi TV", "Версия 1.0.0", "Android 11 и новее • 64-битные устройства • без прав суперпользователя", accent)
        addInfoCard("Назначение", "Локальный сетевой помощник", "Цель проекта — исследовать и реализовать обработку DPI на устройстве без VPN-сервера.", muted)
        addInfoCard("Статус разработки", "Прототип интерфейса", "Рабочий обход DPI пока не реализован. Не используйте приложение как готовое средство обхода блокировок.", warning)
        addBackButton()
    }

    private fun addInfoCard(title: String, status: String, description: String, statusColor: Int) {
        val card = panel().apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(14), dp(18), dp(14))
        }
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        top.addView(label(title, 17f, white, true), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        top.addView(label(status, 13f, statusColor, true))
        card.addView(top)
        card.addView(label(description, 13f, muted, false).apply { setPadding(0, dp(6), 0, 0) })
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.setMargins(0, dp(9), 0, 0)
        content.addView(card, lp)
    }

    private fun addBackButton() {
        val back = actionCard("←", "На главную", "Вернуться к основному экрану") { showHome() }
        val lp = LinearLayout.LayoutParams(dp(360), dp(78))
        lp.setMargins(0, dp(18), 0, 0)
        content.addView(back, lp)
        root.post { back.requestFocus() }
    }

    private fun actionCard(number: String, title: String, description: String, action: () -> Unit): LinearLayout {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(12), dp(18), dp(12))
            background = rounded(surfaceRaised, 16)
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            setOnClickListener { action() }
            setOnFocusChangeListener { view, focused ->
                view.background = rounded(if (focused) Color.rgb(39, 75, 125) else surfaceRaised, 16,
                    if (focused) accent else Color.TRANSPARENT, if (focused) 2 else 0)
                view.scaleX = if (focused) 1.025f else 1f
                view.scaleY = if (focused) 1.025f else 1f
            }
            contentDescription = "$title. $description"
        }
        val heading = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        heading.addView(TextView(this).apply {
            text = number
            textSize = 12f
            setTextColor(accent)
            setTypeface(null, Typeface.BOLD)
        })
        heading.addView(TextView(this).apply {
            text = "   $title"
            textSize = 18f
            setTextColor(white)
            setTypeface(null, Typeface.BOLD)
        })
        card.addView(heading)
        card.addView(TextView(this).apply {
            text = description
            textSize = 12f
            setTextColor(muted)
            setPadding(0, dp(5), 0, 0)
        })
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(78))
        lp.setMargins(0, 0, 0, dp(9))
        card.layoutParams = lp
        return card
    }

    private fun panel(): LinearLayout = LinearLayout(this).apply {
        background = rounded(surface, 20)
    }

    private fun label(textValue: String, size: Float, color: Int, bold: Boolean): TextView =
        TextView(this).apply {
            text = textValue
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(null, Typeface.BOLD)
        }

    private fun rounded(color: Int, radius: Int, stroke: Int = Color.TRANSPARENT, strokeWidth: Int = 0) =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            if (strokeWidth > 0) setStroke(dp(strokeWidth), stroke)
        }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onBackPressed() {
        showHome()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            showHome()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }
}
