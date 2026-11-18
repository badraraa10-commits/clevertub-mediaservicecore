package com.liskovsoft.youtubeapi.common.models.gen

import org.junit.Assert.assertEquals
import org.junit.Test

class AuthorBadgeParserTest {
    @Test
    fun readsOfficialArtistBadgeFromVideoBadges() {
        val item = VideoItem(
            thumbnail = null,
            title = null,
            headline = null,
            shortBylineText = null,
            longBylineText = null,
            shortViewCountText = null,
            viewCountText = null,
            videoInfo = null,
            publishedTimeText = null,
            videoId = null,
            menu = null,
            badges = listOf(
                VideoItem.BadgeItem(
                    liveBadge = null,
                    upcomingEventBadge = null,
                    metadataBadgeRenderer = VideoItem.BadgeItem.MetadataBadgeRenderer(
                        label = null,
                        style = "BADGE_STYLE_TYPE_VERIFIED_ARTIST"
                    )
                )
            ),
            upcomingEventData = null,
            richThumbnail = null,
            thumbnailOverlays = null,
            navigationEndpoint = null,
            lengthText = null,
            ownerBadges = null
        )

        assertEquals("music", item.getAuthorBadgeType())
    }

    @Test
    fun readsVerifiedBadgeFromGridChannelOwnerBadges() {
        val item = ItemWrapper(
            gridChannelRenderer = ChannelItem(
                thumbnail = null,
                title = null,
                displayName = null,
                channelId = null,
                videoCountText = null,
                subscriberCountText = null,
                ownerBadges = listOf(
                    OwnerBadgeItem(
                        OwnerBadgeMetadataRenderer(
                            style = "BADGE_STYLE_TYPE_VERIFIED",
                            tooltip = null,
                            label = null
                        )
                    )
                )
            )
        )

        assertEquals("verified", item.getAuthorBadgeType())
    }
}
