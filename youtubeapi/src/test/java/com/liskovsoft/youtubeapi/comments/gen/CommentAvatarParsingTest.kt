package com.liskovsoft.youtubeapi.comments.gen

import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Test

class CommentAvatarParsingTest {
    @Test
    fun readsAuthorAvatarThumbnailUrlFromCommentViewModel() {
        val wrapper = CommentItemWrapper(
            commentThreadRenderer = null,
            commentRenderer = null,
            commentViewModel = JsonParser().parse(
                """{"author":{"avatarThumbnailUrl":"https://yt3.ggpht.com/avatar"}}"""
            )
        )

        assertEquals("https://yt4.ggpht.com/avatar", wrapper.getAuthorPhotoUrl())
    }

    @Test
    fun readsAvatarUrlFromNestedThumbnailList() {
        val wrapper = CommentItemWrapper(
            commentThreadRenderer = null,
            commentRenderer = null,
            commentViewModel = JsonParser().parse(
                """{"author":{"avatar":{"thumbnails":[{"url":"//yt3.ggpht.com/avatar"}]}}}"""
            )
        )

        assertEquals("https://yt4.ggpht.com/avatar", wrapper.getAuthorPhotoUrl())
    }
}
