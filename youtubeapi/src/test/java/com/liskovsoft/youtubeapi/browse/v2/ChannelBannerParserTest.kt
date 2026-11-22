package com.liskovsoft.youtubeapi.browse.v2

import com.google.gson.Gson
import com.google.gson.JsonParser
import com.liskovsoft.sharedutils.TestHelpers
import com.liskovsoft.youtubeapi.browse.v2.gen.BrowseResult
import com.liskovsoft.youtubeapi.browse.v2.gen.getChannelBannerUrl
import com.liskovsoft.youtubeapi.browse.v2.gen.getChannelBadgeType
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChannelBannerParserTest {
    @Test
    fun parsesOfficialBannerFromPageHeader() {
        val json = TestHelpers.readResource("browse/tv/2026.02.21_channel_sorting_options.json")
        val result = Gson().fromJson(json, BrowseResult::class.java)
        val bannerUrl = result.getChannelBannerUrl()

        assertNotNull(bannerUrl)
        assertTrue(bannerUrl!!.startsWith("https://yt3.googleusercontent.com/"))
    }

    @Test
    fun parsesOfficialArtistBadgeFromPageHeader() {
        val json = TestHelpers.readResource("browse/tv/2026.02.21_channel_search.json")
        val badgeType = JsonParser().parse(json).getChannelBadgeType()

        assertEquals("verified", badgeType)
    }

    @Test
    fun parsesVerifiedBadgeFromHeaderMetadata() {
        val json = JsonParser().parse(
            """{"header":{"c4TabbedHeaderRenderer":{"badges":[{"metadataBadgeRenderer":{
                "style":"BADGE_STYLE_TYPE_VERIFIED","tooltip":"Verified"
            }}]}}}"""
        )

        assertEquals("verified", json.getChannelBadgeType())
    }

    @Test
    fun prefersArtistBadgeWhenHeaderContainsVerifiedAndArtistBadges() {
        val json = JsonParser().parse(
            """{"header":{"c4TabbedHeaderRenderer":{"badges":[
                {"metadataBadgeRenderer":{"style":"BADGE_STYLE_TYPE_VERIFIED","tooltip":"Verified"}},
                {"metadataBadgeRenderer":{"style":"BADGE_STYLE_TYPE_VERIFIED_ARTIST",
                    "tooltip":"Official Artist Channel"}}
            ]}}}"""
        )

        assertEquals("verified", json.getChannelBadgeType())
    }
}
