package com.deymon.ytlike

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Handles the buttons of the "like" notification. */
class LikeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val result = if (intent.action == ACTION_DISLIKE) {
            Like.dislike(context, Source.NOTIFICATION)
        } else {
            Like.like(context, Source.NOTIFICATION)
        }
        Feedback.show(context, result)
        MediaListenerService.refresh()
    }

    companion object {
        const val ACTION_LIKE = "com.deymon.ytlike.LIKE"
        const val ACTION_DISLIKE = "com.deymon.ytlike.DISLIKE"

        fun pendingIntent(context: Context, dislike: Boolean = false): PendingIntent = PendingIntent.getBroadcast(
            context,
            if (dislike) 1 else 0,
            Intent(context, LikeReceiver::class.java).setAction(if (dislike) ACTION_DISLIKE else ACTION_LIKE),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }
}
