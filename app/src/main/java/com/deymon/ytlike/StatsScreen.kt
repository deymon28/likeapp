package com.deymon.ytlike

import android.view.Gravity
import android.view.View
import android.widget.LinearLayout

fun Ui.statsScreen(a: MainActivity): View {
    val stats = Stats(History.all(a))
    val total = stats.likes + stats.dislikes
    val days = a.statsDays

    return page().apply {
        put(screenTitle("Статистика", if (total == 0) "Пока нечего считать" else "$total ${plural(total, "действие", "действия", "действий")} за всё время"))

        if (total == 0 && stats.removed == 0) {
            put(card {
                put(emptyState(
                    R.drawable.ic_nav_stats,
                    "Данных пока нет",
                    "Поставь первый лайк — и здесь появятся график, любимые исполнители и серия дней.",
                ))
            })
            return@apply
        }

        // Headline numbers.
        put(card(padding = 20) {
            put(text("Лайков за всё время", 13f, p.muted, Ui.Weight.MEDIUM))
            put(text(stats.likes.toString(), 44f, p.text, Ui.Weight.BOLD), top = 6)
            put(text(
                "${stats.dislikes} ${plural(stats.dislikes, "дизлайк", "дизлайка", "дизлайков")} · " +
                    "${stats.removed} снято · ${stats.failed} ${plural(stats.failed, "ошибка", "ошибки", "ошибок")}",
                14f, p.muted,
            ), top = 8)
        })
        put(LinearLayout(a).apply {
            orientation = LinearLayout.HORIZONTAL
            put(
                miniStat("Серия", "${stats.streak} ${plural(stats.streak, "день", "дня", "дней")}",
                    if (stats.streak > 0) "подряд" else "начни сегодня"),
                w = 0, weight = 1f, end = 6,
            )
            put(
                miniStat("Сегодня", stats.today.toString(), if (stats.today == 0) "пока ничего" else "действий"),
                w = 0, weight = 1f, start = 6,
            )
        }, top = 12)

        put(segmented(listOf("7 дней", "30 дней"), if (days == 30) 1 else 0) {
            a.statsDays = if (it == 1) 30 else 7
            a.render()
        }, top = 20)

        // Activity chart.
        val buckets = stats.days(days)
        val inRange = stats.addedIn(days)
        put(card(padding = 16) {
            put(LinearLayout(a).apply {
                gravity = Gravity.CENTER_VERTICAL
                put(text("Активность", 16f, p.text, Ui.Weight.BOLD), w = 0, weight = 1f)
                put(legendDot(p.accent, "лайки"), w = Ui.WRAP, end = 12)
                put(legendDot(p.muted, "дизлайки"), w = Ui.WRAP)
            })
            put(text("$inRange ${plural(inRange, "действие", "действия", "действий")} за $days ${plural(days, "день", "дня", "дней")}",
                13f, p.muted), top = 4, bottom = 12)
            put(BarChartView(a, buckets, p))
        }, top = 12)

        // Favourite artists.
        val artists = stats.topArtists(days)
        put(sectionLabel("Любимые исполнители"))
        put(card(padding = 16) {
            if (artists.isEmpty()) {
                put(text("За этот период лайков с известным исполнителем нет.", 14f, p.muted))
            } else {
                val peak = artists.first().count
                artists.forEachIndexed { index, item ->
                    put(barRow(item.artist, item.count, peak, p.accent), top = if (index == 0) 0 else 14)
                }
            }
        })

        // Where likes come from.
        val sources = stats.sources(days)
        put(sectionLabel("Откуда лайки"))
        put(card(padding = 16) {
            if (sources.isEmpty()) {
                put(text("За этот период действий не было.", 14f, p.muted))
            } else {
                val peak = sources.first().second
                sources.forEachIndexed { index, (source, count) ->
                    put(barRow(source.label, count, peak, p.muted), top = if (index == 0) 0 else 14)
                }
            }
        })
    }
}

private fun Ui.miniStat(label: String, value: String, hint: String): View = card(padding = 16) {
    put(text(label, 13f, p.muted, Ui.Weight.MEDIUM))
    put(text(value, 22f, p.text, Ui.Weight.BOLD), top = 6)
    put(text(hint, 13f, p.muted), top = 2)
}

private fun Ui.legendDot(color: Int, label: String): View = LinearLayout(context).apply {
    gravity = Gravity.CENTER_VERTICAL
    put(View(context).apply { background = rounded(color, 100f) }, w = dp(8), h = dp(8), end = 6)
    put(text(label, 12f, p.muted), w = Ui.WRAP)
}

/** Label and count on one line, a proportional bar under it. */
private fun Ui.barRow(label: String, count: Int, peak: Int, color: Int): View = LinearLayout(context).apply {
    orientation = LinearLayout.VERTICAL
    put(LinearLayout(context).apply {
        gravity = Gravity.CENTER_VERTICAL
        put(text(label, 15f, p.text, Ui.Weight.MEDIUM, maxLines = 1), w = 0, weight = 1f, end = 12)
        put(text(count.toString(), 15f, p.muted, Ui.Weight.MEDIUM), w = Ui.WRAP)
    })
    put(ProgressView(context, count / peak.toFloat(), color, p.chip), top = 8)
}
