package com.deymon.ytlike

import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView

fun Ui.settingsScreen(a: MainActivity): View = page().apply {
    put(screenTitle("Настройки", "Всё под себя"))

    // ----- Volume key -----
    put(sectionLabel("Кнопка «громкость −»"))
    put(card {
        val enabled = VolumeKeyService.isEnabled(a)
        put(row(
            R.drawable.ic_vibration,
            "Спецвозможность",
            if (enabled) "Включена" else "Выключена — без неё кнопка не работает",
            trailing = if (enabled) pill("● Вкл", p.success, p.successSoft) else pill("Включить", p.accentText, p.accentSoft),
            onClick = { a.openAccessibilitySettings() },
        ))
        put(divider(0))
        put(LinearLayout(a).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(16))
            put(text("Долгое нажатие делает", 15f, p.text, Ui.Weight.MEDIUM), bottom = 10)
            val options = listOf(
                VolumeKeyService.ACTION_LIKE to "👍 Лайк",
                VolumeKeyService.ACTION_DISLIKE to "👎 Дизлайк",
                VolumeKeyService.ACTION_OFF to "Выкл",
            )
            val current = Like.prefs(a).getString(VolumeKeyService.KEY_VOLUME_ACTION, VolumeKeyService.ACTION_LIKE)
            put(segmented(options.map { it.second }, options.indexOfFirst { it.first == current }.coerceAtLeast(0)) {
                Like.prefs(a).edit().putString(VolumeKeyService.KEY_VOLUME_ACTION, options[it].first).apply()
            })
        })
        put(divider(0))
        put(LinearLayout(a).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            val ms = AppSettings.longPressMs(a)
            val label = text("Время нажатия: $ms мс", 15f, p.text, Ui.Weight.MEDIUM)
            put(label)
            put(text("Короче — быстрее срабатывает, но легче нажать случайно.", 13f, p.muted), top = 4)
            put(slider(
                AppSettings.LONG_PRESS_MIN, AppSettings.LONG_PRESS_MAX, AppSettings.LONG_PRESS_STEP, ms,
                onChange = { label.text = "Время нажатия: $it мс" },
                onDone = { AppSettings.setLongPressMs(a, it) },
            ), top = 8)
        })
    })

    // ----- Notification and tiles -----
    put(sectionLabel("Уведомление"))
    put(card {
        put(switchRow(
            R.drawable.ic_phone_lock,
            "Кнопка в шторке и на экране блокировки",
            "Видна, пока играет или стоит на паузе YouTube Music",
            AppSettings.showNotification(a),
        ) {
            AppSettings.setShowNotification(a, it)
            MediaListenerService.refresh()
        })
        put(divider(66))
        put(switchRow(
            R.drawable.ic_thumb_down,
            "Добавить кнопку дизлайка",
            "Вторая кнопка рядом с лайком",
            AppSettings.notificationDislike(a),
        ) {
            AppSettings.setNotificationDislike(a, it)
            MediaListenerService.refresh()
        })
        put(divider(66))
        put(row(R.drawable.ic_info, "Показ на экране блокировки",
            "Системная настройка канала уведомлений", chevron()) { a.openChannelSettings() })
    })

    // ----- Feedback -----
    put(sectionLabel("Отклик"))
    put(card {
        put(switchRow(R.drawable.ic_vibration, "Вибрация", "Короткая — готово, две — снято, длинная — ошибка",
            AppSettings.vibrate(a)) { AppSettings.setVibrate(a, it) })
        put(divider(66))
        put(switchRow(R.drawable.ic_info, "Всплывающее сообщение", "Название трека после нажатия",
            AppSettings.toast(a)) { AppSettings.setToast(a, it) })
        put(divider(0))
        put(LinearLayout(a).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(16))
            put(text("Проверить вибрацию", 15f, p.text, Ui.Weight.MEDIUM), bottom = 10)
            put(LinearLayout(a).apply {
                orientation = LinearLayout.HORIZONTAL
                listOf(
                    "Готово" to Feedback.Pattern.DONE,
                    "Снято" to Feedback.Pattern.REMOVED,
                    "Ошибка" to Feedback.Pattern.FAILED,
                ).forEachIndexed { index, (label, pattern) ->
                    put(button(label, ButtonStyle.NEUTRAL, height = 44) { Feedback.buzz(a, pattern) },
                        w = 0, weight = 1f, start = if (index == 0) 0 else 8)
                }
            })
        })
    })

    // ----- History -----
    put(sectionLabel("История"))
    put(card {
        put(switchRow(R.drawable.ic_nav_history, "Записывать действия",
            "Хранится только на телефоне", AppSettings.historyEnabled(a)) {
            AppSettings.setHistoryEnabled(a, it)
        })
        put(divider(0))
        put(LinearLayout(a).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(16))
            put(text("Сколько хранить", 15f, p.text, Ui.Weight.MEDIUM), bottom = 10)
            val limits = AppSettings.HISTORY_LIMITS
            val labels = limits.map { if (it == 0) "Всё" else it.toString() }
            put(segmented(labels, limits.indexOf(AppSettings.historyLimit(a)).let { if (it < 0) 1 else it }) {
                AppSettings.setHistoryLimit(a, limits[it])
                History.enforceLimit(a)
            })
        })
        put(divider(0))
        val count = History.count(a)
        put(row(
            R.drawable.ic_delete,
            "Очистить историю",
            "$count ${plural(count, "запись", "записи", "записей")}",
            iconFg = p.warning, iconBg = p.warningSoft,
            onClick = {
                if (count == 0) a.toast("История и так пуста")
                else a.confirm("Очистить историю?", "Будут удалены все записи ($count). Это нельзя отменить.", "Очистить") {
                    History.clear(a)
                    a.render()
                }
            },
        ))
    })

    // ----- Appearance -----
    put(sectionLabel("Оформление"))
    put(card(padding = 16) {
        put(text("Тема", 15f, p.text, Ui.Weight.MEDIUM), bottom = 10)
        val themes = listOf(
            AppSettings.THEME_SYSTEM to "Как в системе",
            AppSettings.THEME_LIGHT to "Светлая",
            AppSettings.THEME_DARK to "Тёмная",
        )
        put(segmented(themes.map { it.second }, themes.indexOfFirst { it.first == AppSettings.theme(a) }.coerceAtLeast(0)) {
            AppSettings.setTheme(a, themes[it].first)
            a.recreate()
        })
    })

    // ----- Advanced -----
    put(sectionLabel("Для опытных"))
    put(card {
        put(row(R.drawable.ic_tune, "Выбор кнопки лайка и диагностика",
            "Если лайк не срабатывает", chevron()) { a.openAdvanced() })
        put(divider(66))
        put(row(R.drawable.ic_bolt, "Автозапуск (Xiaomi / HyperOS)", null, chevron()) { a.openAutostart() })
        put(divider(66))
        put(row(R.drawable.ic_info, "Настройки приложения", "Контроль активности, разрешения", chevron()) { a.openAppDetails() })
    })

    put(text("YT Like ${a.versionName()}", 12f, p.muted).apply { gravity = Gravity.CENTER }, top = 24)
}

/** The old setup screen: which player button counts as "like", plus a dump of every media session. */
fun Ui.advancedScreen(a: MainActivity): View = page().apply {
    put(LinearLayout(a).apply {
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(0), dp(8), dp(0), dp(4))
        put(iconButton(R.drawable.ic_back, "Назад") { a.closeAdvanced() }, w = dp(44), h = dp(44), end = 12)
        put(text("Кнопка лайка", 22f, p.text, Ui.Weight.BOLD), w = 0, weight = 1f)
    })
    put(text(
        "Приложение ставит лайк через кнопку плеера. Обычно она находится сама; " +
            "если нет — выбери нужную вручную.", 14f, p.muted
    ).apply { setPadding(dp(4), dp(8), dp(4), dp(8)) })

    val access = Like.hasAccess(a)
    val controller = if (access) Like.target(a) else null
    if (controller == null) {
        put(card { put(emptyState(
            R.drawable.ic_music_note,
            if (access) "Ничего не играет" else "Нет доступа к уведомлениям",
            if (access) "Включи трек в YouTube Music и вернись сюда." else "Выдай доступ на главном экране.",
        )) })
        return@apply
    }

    val prefs = Like.prefs(a)
    put(text("${Like.title(controller)} — ${Like.artist(controller)}", 14f, p.muted, maxLines = 2)
        .apply { setPadding(dp(4), 0, dp(4), 0) })

    put(sectionLabel("Действия плеера"))
    val auto = Like.findCustomAction(a, controller)
    val actions = Like.customActions(controller)
    put(card {
        if (actions.isEmpty()) put(text("Нет", 14f, p.muted).apply { setPadding(dp(16), dp(16), dp(16), dp(16)) })
        actions.forEachIndexed { index, action ->
            if (index > 0) put(divider(16))
            val chosen = prefs.getString(Like.KEY_CUSTOM_ACTION, null) == action.action
            val badge = when {
                chosen -> pill("выбрано", p.onAccent, p.accent)
                action.action == auto?.action -> pill("авто", p.success, p.successSoft)
                else -> null
            }
            put(row(
                title = action.name, subtitle = action.action, trailing = badge,
                onClick = {
                    prefs.edit().putString(Like.KEY_CUSTOM_ACTION, action.action)
                        .remove(Like.KEY_NOTIFICATION_ACTION).apply()
                    MediaListenerService.refresh()
                    a.render()
                },
            ))
        }
    })

    put(sectionLabel("Кнопки уведомления плеера"))
    val notificationActions = Like.notificationActions(controller.packageName)
    put(card {
        if (notificationActions.isEmpty()) put(text("Нет", 14f, p.muted).apply { setPadding(dp(16), dp(16), dp(16), dp(16)) })
        notificationActions.forEachIndexed { index, action ->
            if (index > 0) put(divider(16))
            val title = action.title?.toString().orEmpty()
            val chosen = prefs.getString(Like.KEY_NOTIFICATION_ACTION, null) == title
            put(row(
                title = title, trailing = if (chosen) pill("выбрано", p.onAccent, p.accent) else null,
                onClick = {
                    prefs.edit().putString(Like.KEY_NOTIFICATION_ACTION, title)
                        .remove(Like.KEY_CUSTOM_ACTION).apply()
                    MediaListenerService.refresh()
                    a.render()
                },
            ))
        }
    })

    put(button("Сбросить выбор (автоопределение)", ButtonStyle.NEUTRAL) {
        prefs.edit().remove(Like.KEY_CUSTOM_ACTION).remove(Like.KEY_NOTIFICATION_ACTION).apply()
        MediaListenerService.refresh()
        a.render()
    }, top = 16)

    put(sectionLabel("Диагностика"))
    put(card(padding = 16) {
        put(text(Like.describe(a), 12f, p.muted).apply {
            setTextIsSelectable(true)
            typeface = android.graphics.Typeface.MONOSPACE
        })
    })
}
