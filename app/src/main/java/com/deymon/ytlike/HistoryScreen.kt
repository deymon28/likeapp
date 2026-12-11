package com.deymon.ytlike

import android.view.Gravity
import android.view.View
import android.widget.HorizontalScrollView
import android.widget.LinearLayout

private const val MAX_SHOWN = 300

/** One line of the history: what happened, to which track, how, and when. */
fun Ui.historyRow(entry: Entry): View {
    val title = entry.track.ifBlank { if (entry.ok) "Без названия" else "Не удалось" }
    val (icon, fg, bg) = when {
        !entry.ok -> Triple(R.drawable.ic_warning, p.warning, p.warningSoft)
        entry.undo -> Triple(R.drawable.ic_undo, p.muted, p.chip)
        entry.thumbUp -> Triple(R.drawable.ic_thumb_up, p.accentText, p.accentSoft)
        else -> Triple(R.drawable.ic_thumb_down, p.muted, p.chip)
    }
    val subtitle = when {
        !entry.ok -> entry.note
        else -> buildString {
            if (entry.undo) append(if (entry.thumbUp) "Лайк снят" else "Дизлайк снят").append(" · ")
            if (entry.artist.isNotBlank()) append(entry.artist).append(" · ")
            append(entry.source.label)
        }
    }
    return row(
        icon, title, subtitle,
        trailing = text(time(entry.time), 13f, p.muted),
        iconFg = fg, iconBg = bg,
    )
}

fun Ui.historyScreen(a: MainActivity): View {
    val all = History.all(a)
    val filters = listOf<Pair<String, (Entry) -> Boolean>>(
        "Все" to { true },
        "Лайки" to { it.ok && it.thumbUp },
        "Дизлайки" to { it.ok && !it.thumbUp },
        "Ошибки" to { !it.ok },
    )
    val filter = a.historyFilter.coerceIn(filters.indices)
    val shown = all.filter(filters[filter].second)

    return page().apply {
        val actions = LinearLayout(a).apply {
            orientation = LinearLayout.HORIZONTAL
            if (all.isNotEmpty()) {
                put(iconButton(R.drawable.ic_share, "Поделиться историей") {
                    a.share("История YT Like", History.export(a, shown))
                }, w = dp(44), h = dp(44), end = 8)
                put(iconButton(R.drawable.ic_delete, "Очистить историю") {
                    a.confirm("Очистить историю?", "Будут удалены все записи (${all.size}). Это нельзя отменить.", "Очистить") {
                        History.clear(a)
                        a.render()
                    }
                }, w = dp(44), h = dp(44))
            }
        }
        put(screenTitle(
            "История",
            if (all.isEmpty()) "Здесь появятся твои лайки" else "${all.size} ${plural(all.size, "действие", "действия", "действий")}",
            trailing = actions,
        ))

        if (!AppSettings.historyEnabled(a)) {
            put(card(padding = 16) {
                put(text("Запись истории выключена", 16f, p.text, Ui.Weight.BOLD))
                put(text("Новые лайки не сохраняются. Старые записи остаются.", 14f, p.muted), top = 4)
                put(button("Включить запись", ButtonStyle.TONAL, height = 44) {
                    AppSettings.setHistoryEnabled(a, true)
                    a.render()
                }, w = Ui.WRAP, top = 12)
            }, bottom = 12)
        }

        if (all.isNotEmpty()) {
            put(HorizontalScrollView(a).apply {
                isHorizontalScrollBarEnabled = false
                clipToPadding = false
                addView(LinearLayout(a).apply {
                    orientation = LinearLayout.HORIZONTAL
                    filters.forEachIndexed { index, (label, predicate) ->
                        val count = all.count(predicate)
                        val title = if (index == 3 && count == 0) label else "$label · $count"
                        put(chip(title, index == filter) {
                            a.historyFilter = index
                            a.render()
                        }, w = Ui.WRAP, h = dp(36), end = 8)
                    }
                })
            }, bottom = 4)
        }

        when {
            all.isEmpty() -> put(card {
                put(emptyState(
                    R.drawable.ic_nav_history,
                    "История пуста",
                    "Каждый лайк и дизлайк — из плитки, уведомления, кнопки громкости или приложения — запишется сюда.",
                ))
            })
            shown.isEmpty() -> put(card {
                put(emptyState(R.drawable.ic_nav_history, "Ничего не найдено", "В этом фильтре пока нет записей."))
            }, top = 8)
            else -> {
                val visible = shown.take(MAX_SHOWN)
                visible.groupBy { Stats.startOfDay(it.time) }.forEach { (day, entries) ->
                    put(sectionLabel(dayTitle(day)))
                    put(card {
                        entries.forEachIndexed { index, entry ->
                            if (index > 0) put(divider(66))
                            put(historyRow(entry))
                        }
                    })
                }
                if (shown.size > visible.size) {
                    put(text("Показаны последние $MAX_SHOWN. Остальные видны в экспорте.", 13f, p.muted)
                        .apply { gravity = Gravity.CENTER }, top = 16)
                }
            }
        }
    }
}
