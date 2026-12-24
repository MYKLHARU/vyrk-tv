package com.vyrk.core.catalog

import com.vyrk.core.addon.MetaItem
import com.vyrk.core.addon.MetaPreview
import java.net.URI

/** Use only explicit trailers, never the movie's stream or an arbitrary web page. */
data class BannerSource(val value: String, val youtube: Boolean) {
    companion object {
        private val id = Regex("[A-Za-z0-9_-]{11}")
        private val video = Regex("""(?i).+\.(mp4|m4v|webm|m3u8|mpd)$""")
        private val youtubeHosts = setOf("youtube.com", "www.youtube.com", "m.youtube.com",
            "youtube-nocookie.com", "www.youtube-nocookie.com")

        fun parse(raw: String): BannerSource? {
            val input = raw.trim()
            if (id.matches(input)) return BannerSource(input, true)
            val uri = runCatching { URI(input) }.getOrNull() ?: return null
            val host = uri.host?.lowercase() ?: return null
            if (uri.scheme?.lowercase() !in listOf("http", "https") || uri.userInfo != null) return null
            val path = uri.path.orEmpty()
            val code = when (host) {
                "youtu.be" -> path.trim('/')
                in youtubeHosts -> when {
                    path == "/watch" -> uri.rawQuery?.split('&')?.firstOrNull { it.startsWith("v=") }?.drop(2)
                    path.startsWith("/embed/") || path.startsWith("/shorts/") -> path.trim('/').substringAfter('/')
                    else -> null
                }
                else -> return if (video.matches(path)) BannerSource(input, false) else null
            }
            return code?.takeIf { id.matches(it) }?.let { BannerSource(it, true) }
        }

        fun forTitle(meta: MetaPreview?, details: MetaItem?): List<BannerSource> {
            if (meta == null) return emptyList()
            val sources = (details?.trailers.orEmpty() + meta.trailers)
                .filter { it.type.equals("trailer", true) }.map { it.source } +
                (details?.trailerStreams.orEmpty() + meta.trailerStreams).mapNotNull { it.ytId }
            return sources.mapNotNull(::parse).distinct().sortedBy { it.youtube }.take(3)
        }
    }
}
