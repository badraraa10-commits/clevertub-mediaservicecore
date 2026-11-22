package com.liskovsoft.youtubeapi.browse.v2

import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup
import com.liskovsoft.mediaserviceinterfaces.data.MediaItem
import com.liskovsoft.youtubeapi.service.data.YouTubeMediaGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.lang.reflect.Proxy
import java.util.Locale

class TrendingHelperTest {
    @Test
    fun countryRowsStartWithAccountCountryThenUniquePopularCountries() {
        assertEquals("RO", TrendingHelper.normalizeAccountCountry(" ro "))
        assertEquals("US", TrendingHelper.normalizeAccountCountry(null))
        assertEquals(
            listOf("RO", "US", "IN", "BR", "ID", "MX", "JP", "KR", "GB", "DE"),
            TrendingHelper.getCountryCodes("RO")
        )
        assertEquals(
            listOf("US", "IN", "BR", "ID", "MX", "JP", "KR", "GB", "DE", "FR"),
            TrendingHelper.getCountryCodes("US")
        )
    }

    @Test
    fun countryGroupKeepsVideoOrderDeduplicatesAndLimitsToTen() {
        val firstGroup = mediaGroup(
            (1..8).map(::videoItem) + videoItem(4) + mediaItem(MediaItem.TYPE_CHANNEL, 99)
        )
        val secondGroup = mediaGroup((9..12).map(::videoItem))

        val result = TrendingHelper.createCountryGroup(listOf(firstGroup, secondGroup), "Trending")

        assertNotNull(result)
        assertEquals(
            (1..10).map { "video-$it" },
            result!!.mediaItems.orEmpty().map { it.videoId }
        )
        assertEquals(MediaGroup.TYPE_TRENDING, result.type)
        assertEquals("Trending", result.title)
    }

    @Test
    fun accountAndUnitedStatesRowsUseRequestedTitles() {
        assertEquals(
            "Videos in trending from Romania",
            TrendingHelper.getCountryTitle("RO", true, Locale.ENGLISH)
        )
        assertEquals(
            "Trending USA",
            TrendingHelper.getCountryTitle("US", false, Locale.ENGLISH)
        )
    }

    private fun mediaGroup(items: List<MediaItem>): MediaGroup =
        YouTubeMediaGroup(MediaGroup.TYPE_TRENDING).apply { setMediaItems(items) }

    private fun videoItem(id: Int): MediaItem = mediaItem(MediaItem.TYPE_VIDEO, id)

    private fun mediaItem(type: Int, id: Int): MediaItem =
        Proxy.newProxyInstance(
            MediaItem::class.java.classLoader,
            arrayOf(MediaItem::class.java)
        ) { _, method, _ ->
            when (method.name) {
                "getType" -> type
                "getId" -> id
                "getVideoId" -> if (type == MediaItem.TYPE_VIDEO) "video-$id" else null
                else -> when (method.returnType) {
                    java.lang.Boolean.TYPE -> false
                    java.lang.Integer.TYPE -> 0
                    java.lang.Long.TYPE -> 0L
                    else -> null
                }
            }
        } as MediaItem
}
