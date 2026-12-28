package com.example.util

import android.net.Uri

object YouTubeUtils {
    private val VIDEO_ID_REGEX = Regex("^[a-zA-Z0-9_-]{11}$")
    private val URL_EXTRACT_REGEX = Regex(
        """https?://(?:www\.|m\.)?(?:youtube\.com/(?:watch\?[^\s]*v=|embed/|shorts/|live/|v/)|youtu\.be/)[a-zA-Z0-9_-]{11}[^\s]*""",
        RegexOption.IGNORE_CASE
    )

    fun extractVideoId(rawUrl: String?): String? {
        if (rawUrl.isNullOrBlank()) return null
        val trimmed = rawUrl.trim()
        val candidate = extractFirstYouTubeUrl(trimmed) ?: trimmed
        val uri = runCatching { Uri.parse(candidate) }.getOrNull() ?: return null
        val host = uri.host?.lowercase()?.removePrefix("www.")?.removePrefix("m.") ?: return null

        val id = when {
            host == "youtu.be" -> uri.pathSegments.firstOrNull()
            host == "youtube.com" || host == "youtube-nocookie.com" -> {
                val segments = uri.pathSegments
                when {
                    uri.path == "/watch" -> uri.getQueryParameter("v")
                    segments.size >= 2 && segments[0] in listOf("embed", "shorts", "live", "v") -> segments[1]
                    else -> uri.getQueryParameter("v")
                }
            }
            else -> null
        }

        return id?.takeIf { VIDEO_ID_REGEX.matches(it) }
    }

    fun extractFirstYouTubeUrl(text: String?): String? {
        if (text.isNullOrBlank()) return null
        return URL_EXTRACT_REGEX.find(text)?.value
    }

    fun isValidYouTubeUrl(url: String?): Boolean = extractVideoId(url) != null

    fun normalizeWatchUrl(rawUrl: String): String? {
        val id = extractVideoId(rawUrl) ?: return null
        return "https://www.youtube.com/watch?v=$id"
    }

    fun buildEmbedUrl(videoId: String): String? {
        if (!VIDEO_ID_REGEX.matches(videoId)) return null
        return "https://www.youtube-nocookie.com/embed/$videoId?rel=0&modestbranding=1&playsinline=1"
    }

    fun buildThumbnailUrl(rawUrl: String?): String? {
        val id = extractVideoId(rawUrl) ?: return null
        return "https://img.youtube.com/vi/$id/hqdefault.jpg"
    }
}
