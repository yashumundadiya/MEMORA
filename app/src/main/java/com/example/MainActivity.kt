package com.example

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.MemoryType
import com.example.ui.navigation.MemoraApp
import com.example.ui.theme.MemoraTheme
import com.example.ui.viewmodel.MemoraViewModel
import com.example.ui.viewmodel.PendingSharePayload
import com.example.util.YouTubeUtils

class MainActivity : FragmentActivity() {

    private val viewModel: MemoraViewModel by viewModels { MemoraViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingShareIntent(intent)

        setContent {
            val settings by viewModel.userSettings.collectAsStateWithLifecycle()
            MemoraTheme(themeMode = settings.themeMode) {
                MemoraApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingShareIntent(intent)
    }

    private fun handleIncomingShareIntent(intent: Intent?) {
        if (intent == null) return
        val action = intent.action ?: return
        val mime = intent.type ?: return

        when (action) {
            Intent.ACTION_SEND -> {
                when {
                    mime == "text/plain" -> {
                        val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
                        val sharedSubject = intent.getStringExtra(Intent.EXTRA_SUBJECT).orEmpty()
                        val ytUrl = YouTubeUtils.extractFirstYouTubeUrl(sharedText)
                        if (ytUrl != null) {
                            viewModel.setPendingSharePayload(
                                PendingSharePayload(
                                    type = MemoryType.YOUTUBE,
                                    youtubeUrl = ytUrl,
                                    title = sharedSubject.ifBlank { "Shared YouTube Memory" },
                                    description = sharedText.replace(ytUrl, "").trim()
                                )
                            )
                        } else if (sharedText.isNotBlank()) {
                            viewModel.setPendingSharePayload(
                                PendingSharePayload(
                                    type = MemoryType.NOTE,
                                    title = sharedSubject.ifBlank { "Shared Note" },
                                    description = sharedText
                                )
                            )
                        }
                    }
                    mime.startsWith("image/") -> {
                        val uri = extractStreamUri(intent)
                        if (uri != null) {
                            viewModel.setPendingSharePayload(
                                PendingSharePayload(
                                    type = MemoryType.PHOTO,
                                    mediaUri = uri.toString(),
                                    title = "Shared Photo"
                                )
                            )
                        }
                    }
                    mime.startsWith("video/") -> {
                        val uri = extractStreamUri(intent)
                        if (uri != null) {
                            viewModel.setPendingSharePayload(
                                PendingSharePayload(
                                    type = MemoryType.VIDEO,
                                    mediaUri = uri.toString(),
                                    title = "Shared Video"
                                )
                            )
                        }
                    }
                }
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                val uris = extractStreamUriList(intent)
                if (uris.isNotEmpty()) {
                    val type = if (mime.startsWith("video/")) MemoryType.VIDEO else MemoryType.PHOTO
                    viewModel.saveQuickMediaMemories(uris, type)
                }
            }
        }
    }

    private fun extractStreamUri(intent: Intent): Uri? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Intent.EXTRA_STREAM)
        }
    }

    private fun extractStreamUriList(intent: Intent): List<Uri> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM).orEmpty()
        }
    }
}
