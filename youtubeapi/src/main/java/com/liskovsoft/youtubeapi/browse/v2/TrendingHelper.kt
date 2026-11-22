package com.liskovsoft.youtubeapi.browse.v2

import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup
import com.liskovsoft.mediaserviceinterfaces.data.MediaItem
import com.liskovsoft.youtubeapi.service.data.YouTubeMediaGroup
import java.util.Locale

internal object TrendingHelper {
    private val popularCountries = listOf("US", "IN", "BR", "ID", "MX", "JP", "KR", "GB", "DE", "FR")

    fun normalizeAccountCountry(countryCode: String?): String =
        countryCode?.trim()?.uppercase(Locale.ROOT)?.takeIf { it.matches(Regex("[A-Z]{2}")) } ?: "US"

    fun getCountryCodes(accountCountry: String): List<String> =
        (listOf(accountCountry) + popularCountries.filterNot { it == accountCountry }).take(10)

    fun getCountryTitle(countryCode: String, isAccountCountry: Boolean, displayLocale: Locale): String {
        val countryName = Locale("", countryCode).getDisplayCountry(displayLocale).ifBlank { countryCode }
        return if (isAccountCountry) {
            "Videos in trending from $countryName"
        } else {
            "Trending ${if (countryCode == "US") "USA" else countryName}"
        }
    }

    fun createCountryGroup(groups: List<MediaGroup?>?, title: String): MediaGroup? {
        val videos = groups.orEmpty()
            .asSequence()
            .filterNotNull()
            .flatMap { it.mediaItems.orEmpty().asSequence() }
            .filterNotNull()
            .filter { it.type == MediaItem.TYPE_VIDEO && !it.videoId.isNullOrBlank() }
            .distinctBy { it.videoId }
            .take(10)
            .toList()

        if (videos.isEmpty()) {
            return null
        }

        return YouTubeMediaGroup(MediaGroup.TYPE_TRENDING).apply {
            setTitle(title)
            setMediaItems(videos)
        }
    }
}
