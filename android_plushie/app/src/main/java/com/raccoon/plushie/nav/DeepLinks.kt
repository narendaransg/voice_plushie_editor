package com.raccoon.plushie.nav

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.raccoon.plushie.MainActivity

/**
 * Deep links into the app: a notification or poster names the section to open
 * (an AppSection name such as "HOME", "SANCTUARY", "RE_VAULT") and, optionally,
 * a feature to point out once there.
 */
object DeepLinks {
    const val EXTRA_TARGET_SECTION = "target_section"
    const val EXTRA_HIGHLIGHT_FEATURE = "highlight_feature"

    fun openIntent(context: Context, section: String, highlight: String? = null): Intent =
        Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(EXTRA_TARGET_SECTION, section)
            if (highlight != null) putExtra(EXTRA_HIGHLIGHT_FEATURE, highlight)
        }

    /** Each destination keeps its own requestCode so extras never overwrite each other. */
    fun pending(context: Context, requestCode: Int, section: String, highlight: String? = null): PendingIntent =
        PendingIntent.getActivity(
            context,
            requestCode,
            openIntent(context, section, highlight),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
}
