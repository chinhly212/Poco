package com.contentautomation

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import com.contentautomation.captionstudio.BrownfieldActivity

class CaptionStudioActivity : BrownfieldActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val sourceUri = intent.getStringExtra(EXTRA_SOURCE_URI)
        if (sourceUri.isNullOrBlank()) {
            finish()
            return
        }

        val routeUri = Uri.Builder()
            .scheme("captionstudio")
            .authority("import")
            .appendQueryParameter("host", "1")
            .appendQueryParameter("uri", sourceUri)
            .appendQueryParameter(
                "name",
                intent.getStringExtra(EXTRA_DISPLAY_NAME) ?: "video.mp4"
            )
            .appendQueryParameter(
                "mimeType",
                intent.getStringExtra(EXTRA_MIME_TYPE) ?: "video/*"
            )
            .apply {
                val size = intent.getLongExtra(EXTRA_SIZE_BYTES, -1L)
                if (size > 0L) appendQueryParameter("size", size.toString())
            }
            .build()

        // React Native Linking reads the current Activity's ACTION_VIEW intent.
        // Expo Router resolves /import, which creates and persists the SQLite
        // project before navigating to the original Editor route.
        setIntent(Intent(Intent.ACTION_VIEW, routeUri))
        showReactNativeFragment()
    }

    companion object {
        const val EXTRA_SOURCE_URI = "com.contentautomation.captionstudio.SOURCE_URI"
        const val EXTRA_DISPLAY_NAME = "com.contentautomation.captionstudio.DISPLAY_NAME"
        const val EXTRA_MIME_TYPE = "com.contentautomation.captionstudio.MIME_TYPE"
        const val EXTRA_SIZE_BYTES = "com.contentautomation.captionstudio.SIZE_BYTES"
    }
}
