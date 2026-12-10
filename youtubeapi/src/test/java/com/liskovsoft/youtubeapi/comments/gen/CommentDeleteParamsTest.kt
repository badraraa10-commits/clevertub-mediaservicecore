package com.liskovsoft.youtubeapi.comments.gen

import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Test

class CommentDeleteParamsTest {
    @Test
    fun readsDeleteParamsFromCommentViewModel() {
        val wrapper = CommentItemWrapper(
            commentThreadRenderer = null,
            commentRenderer = null,
            commentViewModel = JsonParser().parse(
                """{"commentId":"comment-1","menu":{"deleteCommentEndpoint":{"deleteCommentParams":"delete-token"}}}"""
            )
        )

        assertEquals("delete-token", wrapper.getDeleteCommentParams())
    }

    @Test
    fun readsDeleteParamsFromCommentRendererMenu() {
        val wrapper = CommentItemWrapper(
            commentThreadRenderer = null,
            commentRenderer = CommentRenderer(
                commentId = "comment-1",
                authorText = null,
                authorThumbnail = null,
                publishedTimeText = null,
                contentText = null,
                detailViewEndpoint = null,
                isLiked = null,
                voteCount = null,
                repliesCount = null,
                actionButtons = null,
                menu = JsonParser().parse(
                    """{"items":[{"menuServiceItemRenderer":{"serviceEndpoint":{"deleteCommentEndpoint":{"deleteCommentParams":"delete-token"}}}}]}"""
                )
            )
        )

        assertEquals("delete-token", wrapper.getDeleteCommentParams())
    }

    @Test
    fun readsPerformActionFromDeleteMenuItem() {
        val wrapper = CommentItemWrapper(
            commentThreadRenderer = null,
            commentRenderer = CommentRenderer(
                commentId = "comment-1",
                authorText = null,
                authorThumbnail = null,
                publishedTimeText = null,
                contentText = null,
                detailViewEndpoint = null,
                isLiked = null,
                voteCount = null,
                repliesCount = null,
                actionButtons = null,
                menu = JsonParser().parse(
                    """{"items":[{"menuServiceItemRenderer":{"text":{"runs":[{"text":"Delete"}]},"serviceEndpoint":{"performCommentActionEndpoint":{"action":"delete-action"}}}}]}"""
                )
            )
        )

        assertEquals("delete-action", wrapper.getDeleteCommentParams())
    }

    @Test
    fun ignoresNonDeleteMenuActions() {
        val wrapper = CommentItemWrapper(
            commentThreadRenderer = null,
            commentRenderer = CommentRenderer(
                commentId = "comment-1",
                authorText = null,
                authorThumbnail = null,
                publishedTimeText = null,
                contentText = null,
                detailViewEndpoint = null,
                isLiked = null,
                voteCount = null,
                repliesCount = null,
                actionButtons = null,
                menu = JsonParser().parse(
                    """{"items":[{"menuServiceItemRenderer":{"text":{"simpleText":"Report"},"serviceEndpoint":{"performCommentActionEndpoint":{"action":"report-action"}}}}]}"""
                )
            )
        )

        assertEquals(null, wrapper.getDeleteCommentParams())
    }

    @Test
    fun readsDeleteActionFromToolbarEntity() {
        val wrapper = CommentItemWrapper(
            commentThreadRenderer = null,
            commentRenderer = null,
            commentViewModel = JsonParser().parse(
                """{"commentId":"comment-1","toolbarSurfaceKey":"toolbar-1","menu":{"items":[{"menuServiceItemRenderer":{"text":{"simpleText":"Remove comment"}}}]}}"""
            )
        )
        val toolbarEntities = mapOf(
            "toolbar-1" to JsonParser().parse(
                """{"performCommentActionEndpoint":{"action":"toolbar-delete-action"}}"""
            )
        )

        assertEquals("toolbar-delete-action", wrapper.getDeleteCommentParams(toolbarEntities))
    }

    @Test
    fun matchesCommentAuthorToSignedInChannelHandle() {
        assertEquals(true, isCurrentAccountComment("@BadRaraa-x6z", "BadRaraa-x6z", "Bad Raraa"))
        assertEquals(false, isCurrentAccountComment("@someone-else", "BadRaraa-x6z", "Bad Raraa"))
    }
}
