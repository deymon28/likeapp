package com.deymon.ytlike

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.media.session.MediaController
import android.media.session.PlaybackState
import android.os.Build
import android.view.View
import android.widget.RemoteViews

/** Silent ongoing notification with a big "like" button, visible on the lock screen. */
object LikeNotification {
    const val CHANNEL_ID = "like_button"
    private const val NOTIFICATION_ID = 1

    private val INACTIVE_STATES = setOf(
        PlaybackState.STATE_NONE,
        PlaybackState.STATE_STOPPED,
        PlaybackState.STATE_ERROR,
    )

    fun ensureChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        manager(context).createNotificationChannel(channel)
    }

    fun cancel(context: Context) {
        manager(context).cancel(NOTIFICATION_ID)
    }

    fun update(context: Context, controller: MediaController?) {
        val state = controller?.playbackState?.state
        val enabled = AppSettings.showNotification(context)
        if (controller == null || state == null || state in INACTIVE_STATES || !enabled) {
            cancel(context)
            return
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val title = Like.title(controller).ifEmpty { "YouTube Music" }
        val artist = Like.artist(controller)
        // YT Music's own label for the button; it may reflect whether the track is already liked.
        val label = "👍 " + (Like.findCustomAction(context, controller)?.name?.toString()
            ?.takeIf { it.isNotBlank() } ?: "Нравится")
        val likeIntent = LikeReceiver.pendingIntent(context)
        val dislikeIntent = if (AppSettings.notificationDislike(context)) {
            LikeReceiver.pendingIntent(context, dislike = true)
        } else null

        val contentIntent = context.packageManager.getLaunchIntentForPackage(controller.packageName)
            ?.let { PendingIntent.getActivity(context, 0, it, PendingIntent.FLAG_IMMUTABLE) }

        // HyperOS hides notification content on a locked screen and shows the public version
        // instead (by default just the app name), so the public version carries the button too.
        val publicVersion = builder(context, title, artist, label, likeIntent, dislikeIntent, contentIntent).build()
        val notification = builder(context, title, artist, label, likeIntent, dislikeIntent, contentIntent)
            .setPublicVersion(publicVersion)
            .build()

        manager(context).notify(NOTIFICATION_ID, notification)
    }

    private fun builder(
        context: Context,
        title: String,
        artist: String,
        label: String,
        likeIntent: PendingIntent,
        dislikeIntent: PendingIntent?,
        contentIntent: PendingIntent?,
    ): Notification.Builder {
        val views = RemoteViews(context.packageName, R.layout.notification_like).apply {
            setTextViewText(R.id.title, title)
            setTextViewText(R.id.artist, artist)
            setTextViewText(R.id.like_button, label)
            setOnClickPendingIntent(R.id.like_button, likeIntent)
            if (dislikeIntent != null) {
                setViewVisibility(R.id.dislike_button, View.VISIBLE)
                setOnClickPendingIntent(R.id.dislike_button, dislikeIntent)
            }
        }

        val builder = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_thumb_up)
            .setContentTitle(title)
            .setContentText(artist)
            .setCustomContentView(views)
            .setStyle(Notification.DecoratedCustomViewStyle())
            // Plain action too: shown when expanded and forwarded to watches that support actions.
            .addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(context, R.drawable.ic_thumb_up), label, likeIntent
                ).build()
            )
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setCategory(Notification.CATEGORY_STATUS)
            .setContentIntent(contentIntent)

        if (dislikeIntent != null) {
            builder.addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(context, R.drawable.ic_thumb_down), "👎", dislikeIntent
                ).build()
            )
        }
        return builder
    }

    private fun manager(context: Context) = context.getSystemService(NotificationManager::class.java)!!
}
