package com.example.securediary.data.security

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ClipboardHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private val clipboardManager: ClipboardManager? =
        context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager

    private val scope = CoroutineScope(Dispatchers.Main + Job())
    private var autoClearJob: Job? = null

    /**
     * Copies text to clipboard with sensitive data flags (EXTRA_IS_SENSITIVE on Android 13+)
     * and automatically schedules a buffer clear after [AUTO_CLEAR_DELAY_MILLIS].
     */
    fun copySensitiveText(label: String, text: String) {
        val clipData = ClipData.newPlainText(label, text)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            clipData.description.extras = PersistableBundle().apply {
                putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
            }
        }

        clipboardManager?.setPrimaryClip(clipData)

        // Schedule auto-clear
        autoClearJob?.cancel()
        autoClearJob = scope.launch {
            delay(AUTO_CLEAR_DELAY_MILLIS)
            clearClipboard()
        }
    }

    /**
     * Immediately clears clipboard if it contains sensitive diary content.
     */
    fun clearClipboard() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                clipboardManager?.clearPrimaryClip()
            } else {
                clipboardManager?.setPrimaryClip(ClipData.newPlainText("", ""))
            }
        } catch (_: Exception) {
            // Ignore system clipboard errors
        }
    }

    companion object {
        const val AUTO_CLEAR_DELAY_MILLIS = 60_000L // 60 seconds
    }
}
