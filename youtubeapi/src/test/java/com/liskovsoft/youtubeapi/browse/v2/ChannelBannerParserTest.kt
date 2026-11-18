package com.liskovsoft.youtubeapi.browse.v2

import com.google.gson.Gson
import com.liskovsoft.sharedutils.TestHelpers
import com.liskovsoft.youtubeapi.browse.v2.gen.BrowseResult
import com.liskovsoft.youtubeapi.browse.v2.gen.getChannelBannerUrl
import org.junit.Assert.assertNotNull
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
}
