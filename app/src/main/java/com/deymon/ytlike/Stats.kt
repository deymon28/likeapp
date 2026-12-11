package com.deymon.ytlike

import java.util.Calendar

/** One calendar day of activity. */
data class DayBucket(val dayStart: Long, val likes: Int, val dislikes: Int) {
    val total get() = likes + dislikes
}

data class ArtistCount(val artist: String, val count: Int)

/** Numbers behind the statistics screen, computed from the history. */
class Stats(entries: List<Entry>, now: Long = System.currentTimeMillis()) {
    val likes = entries.count { it.added && it.thumbUp }
    val dislikes = entries.count { it.added && !it.thumbUp }
    val removed = entries.count { it.ok && it.undo }
    val failed = entries.count { !it.ok }

    private val added = entries.filter { it.added }
    private val todayStart = startOfDay(now)

    val today = added.count { it.time >= todayStart }
    val last7Days = added.count { it.time >= daysAgo(todayStart, 6) }

    /** Consecutive days with at least one like/dislike, counting back from today (or yesterday). */
    val streak: Int = run {
        val days = added.map { startOfDay(it.time) }.toSet()
        var day = todayStart
        if (day !in days) day = daysAgo(day, 1)
        var count = 0
        while (day in days) {
            count++
            day = daysAgo(day, 1)
        }
        count
    }

    /** Oldest first, ending today. */
    fun days(count: Int): List<DayBucket> {
        val buckets = (count - 1 downTo 0).map { daysAgo(todayStart, it) }
        return buckets.map { start ->
            val end = daysAgo(start, -1)
            val inDay = added.filter { it.time in start until end }
            DayBucket(start, inDay.count { it.thumbUp }, inDay.count { !it.thumbUp })
        }
    }

    fun topArtists(sinceDays: Int, limit: Int = 5): List<ArtistCount> =
        inRange(sinceDays).filter { it.thumbUp && it.artist.isNotBlank() }
            .groupingBy { it.artist }.eachCount()
            .map { ArtistCount(it.key, it.value) }
            .sortedWith(compareByDescending<ArtistCount> { it.count }.thenBy { it.artist })
            .take(limit)

    fun sources(sinceDays: Int): List<Pair<Source, Int>> =
        inRange(sinceDays).groupingBy { it.source }.eachCount()
            .map { it.key to it.value }
            .sortedByDescending { it.second }

    fun addedIn(sinceDays: Int) = inRange(sinceDays).size

    private fun inRange(sinceDays: Int): List<Entry> {
        val from = daysAgo(todayStart, sinceDays - 1)
        return added.filter { it.time >= from }
    }

    companion object {
        fun startOfDay(time: Long): Long = Calendar.getInstance().apply {
            timeInMillis = time
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        /** [days] before the given day start; negative goes forward. Calendar math keeps DST days right. */
        fun daysAgo(dayStart: Long, days: Int): Long = Calendar.getInstance().apply {
            timeInMillis = dayStart
            add(Calendar.DAY_OF_YEAR, -days)
        }.timeInMillis
    }
}
