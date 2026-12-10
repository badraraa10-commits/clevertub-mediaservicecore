package com.liskovsoft.youtubeapi.comments.impl

import com.liskovsoft.mediaserviceinterfaces.data.CommentGroup
import com.liskovsoft.mediaserviceinterfaces.data.CommentItem
import com.liskovsoft.youtubeapi.comments.gen.CommentsResult
import com.liskovsoft.youtubeapi.comments.gen.getCommentItem
import com.liskovsoft.youtubeapi.comments.gen.getCommentId
import com.liskovsoft.youtubeapi.comments.gen.getDeleteCommentParams
import com.liskovsoft.youtubeapi.next.v2.gen.getContinuationToken
import com.liskovsoft.youtubeapi.comments.gen.getReplyOptionsByCommentId

internal data class CommentGroupImpl(val commentsResult: CommentsResult): CommentGroup {
    private val itemSectionContinuation by lazy {
        commentsResult.continuationContents?.itemSectionContinuation
    }

    private val commentItemWrappers by lazy {
        itemSectionContinuation?.contents
    }

    private val nextCommentsKeyItem by lazy {
        itemSectionContinuation?.continuations?.getContinuationToken()
    }

    private val commentItems by lazy {
        val replyOptions = commentsResult.getReplyOptionsByCommentId()
        val toolbarEntities = commentsResult.frameworkUpdates?.entityBatchUpdate?.mutations.orEmpty()
            .mapNotNull { mutation ->
                val key = mutation?.entityKey ?: return@mapNotNull null
                val payload = mutation.payload ?: return@mapNotNull null
                key to payload
            }.toMap()
        commentItemWrappers?.mapNotNull { wrapper ->
            wrapper?.let {
                val options = it.getCommentId()?.let(replyOptions::get)
                CommentItemImpl(
                    it,
                    options?.params,
                    options?.action,
                    it.getDeleteCommentParams(toolbarEntities)
                )
            }
        }
    }

    override fun getComments(): List<CommentItem?>? = commentItems

    override fun getNextCommentsKey(): String? = nextCommentsKeyItem
}
