package com.liskovsoft.youtubeapi.common.models.items;

import org.junit.Test;

import java.util.Arrays;

import static org.junit.Assert.assertEquals;

public class VideoItemBadgeTest {
    @Test
    public void verifiedArtistBadgeTakesPrecedenceOverVerifiedBadge() {
        assertEquals("verified", VideoItem.findAuthorBadgeType(
                Arrays.asList("BADGE_STYLE_TYPE_VERIFIED", "BADGE_STYLE_TYPE_VERIFIED_ARTIST"),
                null,
                null));
    }

    @Test
    public void verifiedChannelKeepsVerifiedBadge() {
        assertEquals("verified", VideoItem.findAuthorBadgeType(
                Arrays.asList("BADGE_STYLE_TYPE_VERIFIED"), null, null));
    }
}
