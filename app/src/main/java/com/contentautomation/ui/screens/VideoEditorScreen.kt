package com.contentautomation.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import com.contentautomation.ui.LunoText as Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.contentautomation.CaptionStudioActivity
import com.contentautomation.ui.MainViewModel

@Suppress("UNUSED_PARAMETER")
@Composable
fun VideoEditorScreen(vm: MainViewModel, onBack: () -> Unit) {
    val context = LocalContext.current

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) {
            onBack()
            return@rememberLauncherForActivityResult
        }

        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )

            var displayName = "video.mp4"
            var sizeBytes = -1L
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIndex >= 0) {
                        displayName = cursor.getString(nameIndex)?.takeIf { it.isNotBlank() } ?: displayName
                    }
                    val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                        sizeBytes = cursor.getLong(sizeIndex)
                    }
                }
            }

            val mimeType = context.contentResolver.getType(uri) ?: "video/*"
            context.startActivity(
                Intent(context, CaptionStudioActivity::class.java).apply {
                    putExtra(CaptionStudioActivity.EXTRA_SOURCE_URI, uri.toString())
                    putExtra(CaptionStudioActivity.EXTRA_DISPLAY_NAME, displayName)
                    putExtra(CaptionStudioActivity.EXTRA_MIME_TYPE, mimeType)
                    putExtra(CaptionStudioActivity.EXTRA_SIZE_BYTES, sizeBytes)
                }
            )
        }.onFailure { error ->
            Toast.makeText(
                context,
                error.message ?: "Không thể mở video đã chọn.",
                Toast.LENGTH_LONG
            ).show()
        }

        onBack()
    }

    LaunchedEffect(Unit) {
        videoPicker.launch(arrayOf("video/*"))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF2F2F7)),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator(color = Color(0xFF625B71))
        Text("Đang mở trình chỉnh sửa Caption Studio…")
    }
}
