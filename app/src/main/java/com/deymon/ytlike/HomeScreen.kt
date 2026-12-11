package com.deymon.ytlike

import android.Manifest
import android.content.pm.PackageManager
import android.media.session.PlaybackState
import android.os.Build
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import java.net.URLEncoder

private class SetupStep(
    val title: String,
    val hint: String,
    val done: Boolean,
    val action: String,
    val onAction: () -> Unit,
)

private fun notificationsGranted(a: MainActivity) =
    Build.VERSION.SDK_INT < 33 ||
        a.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

private fun setupSteps(a: MainActivity): List<SetupStep> = buildList {
    add(SetupStep(
        "Доступ к уведомлениям",
        "Через него приложение видит плеер YouTube Music",
        Like.hasAccess(a),
        "Выдать",
    ) { a.openListenerSettings() })
    if (Build.VERSION.SDK_INT >= 33) {
        add(SetupStep(
            "Показ уведомлений",
            "Кнопка лайка в шторке и на экране блокировки",
            notificationsGranted(a),
            "Разрешить",
        ) { a.requestNotificationPermission() })
    }
    add(SetupStep(
        "Кнопка громкости",
        "Долгое нажатие «громкость −» ставит лайк",
        VolumeKeyService.isEnabled(a),
        "Включить",
    ) { a.openAccessibilitySettings() })
}

/** Changes whenever the Home screen would look different because the player changed. */
fun Ui.homeSignature(a: MainActivity): String {
    val access = Like.hasAccess(a)
    val controller = if (access) Like.target(a) else null
    val state = controller?.playbackState?.state
    return "$access|${controller?.packageName}|${controller?.let { Like.title(it) }}|" +
        "${controller?.let { Like.artist(it) }}|$state|${History.count(a)}|${setupSteps(a).count { it.done }}"
}

fun Ui.homeScreen(a: MainActivity): View {
    val steps = setupSteps(a)
    val ready = steps.first().done && (Build.VERSION.SDK_INT < 33 || steps[1].done)
    val entries = History.all(a)
    val stats = Stats(entries)

    return page().apply {
        put(screenTitle(
            "YT Like",
            "Лайк в одно касание",
            trailing = if (ready) pill("● Работает", p.success, p.successSoft)
            else pill("● Нужна настройка", p.warning, p.warningSoft),
        ))

        put(nowPlayingCard(a))

        // Numbers at a glance; a tap opens the statistics.
        put(LinearLayout(a).apply {
            orientation = LinearLayout.HORIZONTAL
            put(statTile(a, stats.today.toString(), "сегодня"), w = 0, weight = 1f, end = 6)
            put(statTile(a, stats.last7Days.toString(), "за неделю"), w = 0, weight = 1f, start = 6, end = 6)
            put(statTile(a, (stats.likes + stats.dislikes).toString(), "всего"), w = 0, weight = 1f, start = 6)
        }, top = 12)

        put(setupCard(a, steps), top = 12)

        put(sectionLabel("Недавние действия"))
        put(card {
            if (entries.isEmpty()) {
                put(text("Пока пусто. Нажми 👍 — действие появится здесь.", 14f, p.muted).apply {
                    setPadding(dp(16), dp(16), dp(16), dp(16))
                })
            } else {
                entries.take(3).forEachIndexed { index, entry ->
                    if (index > 0) put(divider(66))
                    put(historyRow(entry))
                }
                put(divider(0))
                put(row(title = "Вся история", trailing = chevron(), onClick = { a.openTab(Tab.HISTORY) }))
            }
        })

        put(sectionLabel("Быстрый доступ"))
        put(card {
            put(row(R.drawable.ic_tile, "Плитка «Лайк»", "Добавить в шторку быстрых настроек",
                chevron()) { a.requestTile(LikeTileService::class.java, a.getString(R.string.tile_label), R.drawable.ic_thumb_up) })
            put(divider(66))
            put(row(R.drawable.ic_tile, "Плитка «Дизлайк»", "Для тех, кто слушает требовательно",
                chevron()) { a.requestTile(DislikeTileService::class.java, a.getString(R.string.tile_dislike_label), R.drawable.ic_thumb_down) })
            put(divider(66))
            put(row(R.drawable.ic_phone_lock, "Показ на экране блокировки",
                "Если видно только «YT Like», выбери показ содержимого", chevron()) { a.openChannelSettings() })
            put(divider(66))
            put(row(R.drawable.ic_bolt, "Автозапуск (Xiaomi / HyperOS)",
                "Чтобы система не выключала приложение", chevron()) { a.openAutostart() })
        })

        put(text("YT Like ${a.versionName()}", 12f, p.muted).apply { gravity = Gravity.CENTER }, top = 24)
    }
}

private fun Ui.statTile(a: MainActivity, value: String, label: String): View = card(padding = 14) {
    isClickable = true
    setOnClickListener { a.openTab(Tab.STATS) }
    put(text(value, 24f, p.text, Ui.Weight.BOLD))
    put(text(label, 13f, p.muted), top = 4)
}

private fun Ui.nowPlayingCard(a: MainActivity): View {
    val access = Like.hasAccess(a)
    val controller = if (access) Like.target(a) else null
    return card(padding = 20) {
        when {
            !access -> {
                put(text("Нужен доступ к уведомлениям", 18f, p.text, Ui.Weight.BOLD))
                put(text("Так приложение видит плеер YouTube Music. Данные никуда не отправляются.", 14f, p.muted), top = 6)
                put(button("Выдать доступ") { a.openListenerSettings() }, top = 16)
            }
            controller == null -> {
                put(LinearLayout(a).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    put(badge(R.drawable.ic_music_note, p.muted, p.chip, 48), w = dp(48), h = dp(48), end = 14)
                    val column = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }
                    column.put(text("Ничего не играет", 18f, p.text, Ui.Weight.BOLD))
                    column.put(text("Включи трек в YouTube Music", 14f, p.muted), top = 3)
                    put(column, w = 0, weight = 1f)
                })
                put(button("Открыть YouTube Music", ButtonStyle.NEUTRAL, R.drawable.ic_music_note) {
                    a.openYouTubeMusic()
                }, top = 16)
            }
            else -> {
                val playing = controller.playbackState?.state == PlaybackState.STATE_PLAYING
                put(if (playing) pill("▶ Играет", p.success, p.successSoft) else pill("❚❚ На паузе", p.muted, p.chip),
                    w = Ui.WRAP)
                val title = Like.title(controller).ifBlank { "Без названия" }
                val artist = Like.artist(controller)
                put(text(title, 22f, p.text, Ui.Weight.BOLD, maxLines = 2), top = 14)
                if (artist.isNotBlank()) put(text(artist, 15f, p.muted, maxLines = 1), top = 4)
                put(LinearLayout(a).apply {
                    orientation = LinearLayout.HORIZONTAL
                    put(button("Лайк", ButtonStyle.PRIMARY, R.drawable.ic_thumb_up, 52) {
                        press(a, Like.like(a, Source.APP))
                    }, w = 0, weight = 1f, end = 8)
                    put(button("Дизлайк", ButtonStyle.NEUTRAL, R.drawable.ic_thumb_down, 52) {
                        press(a, Like.dislike(a, Source.APP))
                    }, w = 0, weight = 1f, end = 8)
                    put(iconButton(R.drawable.ic_share, "Поделиться треком") {
                        a.share("Поделиться треком", shareText(title, artist))
                    }, w = dp(52), h = dp(52))
                }, top = 20)
            }
        }
    }
}

private fun press(a: MainActivity, result: Like.Result) {
    Feedback.show(a, result)
    MediaListenerService.refresh()
    a.window.decorView.postDelayed({ a.render() }, 600)
}

private fun shareText(title: String, artist: String): String {
    val name = if (artist.isBlank()) title else "$title — $artist"
    val query = URLEncoder.encode(name, "UTF-8")
    return "🎵 $name\nhttps://music.youtube.com/search?q=$query"
}

private fun Ui.setupCard(a: MainActivity, steps: List<SetupStep>): View {
    val done = steps.count { it.done }
    val complete = done == steps.size
    return card {
        if (complete && !a.setupExpanded) {
            put(row(R.drawable.ic_check, "Всё настроено", "$done из ${steps.size} шагов",
                chevron(), p.success, p.successSoft) { a.setupExpanded = true; a.render() })
            return@card
        }
        put(LinearLayout(a).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(14))
            put(LinearLayout(a).apply {
                gravity = Gravity.CENTER_VERTICAL
                put(text("Настройка", 17f, p.text, Ui.Weight.BOLD), w = 0, weight = 1f)
                put(text("$done из ${steps.size}", 13f, p.muted, Ui.Weight.MEDIUM), w = Ui.WRAP)
            })
            put(progress(done / steps.size.toFloat()), top = 12)
        })
        steps.forEach { step ->
            put(divider(0))
            if (step.done) {
                put(row(R.drawable.ic_check, step.title, step.hint, iconFg = p.success, iconBg = p.successSoft))
            } else {
                put(row(
                    R.drawable.ic_warning, step.title, step.hint,
                    trailing = pill(step.action, p.accentText, p.accentSoft),
                    iconFg = p.warning, iconBg = p.warningSoft,
                    onClick = step.onAction,
                ))
            }
        }
        if (complete) {
            put(divider(0))
            put(row(title = "Свернуть", trailing = chevron(), onClick = { a.setupExpanded = false; a.render() }))
        }
    }
}
