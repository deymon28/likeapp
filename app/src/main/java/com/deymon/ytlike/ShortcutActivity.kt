package com.deymon.ytlike

import android.app.Activity
import android.os.Bundle

/** Target of the launcher shortcuts (long press on the app icon): acts and closes without showing anything. */
class ShortcutActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val result = if (intent.action == ACTION_DISLIKE) {
            Like.dislike(this, Source.SHORTCUT)
        } else {
            Like.like(this, Source.SHORTCUT)
        }
        Feedback.show(this, result)
        MediaListenerService.refresh()
        finish()
    }

    companion object {
        const val ACTION_LIKE = "com.deymon.ytlike.SHORTCUT_LIKE"
        const val ACTION_DISLIKE = "com.deymon.ytlike.SHORTCUT_DISLIKE"
    }
}
