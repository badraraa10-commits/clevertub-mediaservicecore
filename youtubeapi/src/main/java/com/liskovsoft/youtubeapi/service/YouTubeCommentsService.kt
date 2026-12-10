package com.liskovsoft.youtubeapi.service

import com.liskovsoft.mediaserviceinterfaces.CommentsService
import com.liskovsoft.mediaserviceinterfaces.data.CommentGroup
import com.liskovsoft.mediaserviceinterfaces.data.CommentItem
import com.liskovsoft.sharedutils.rx.RxHelper
import com.liskovsoft.youtubeapi.comments.CommentsServiceInt
import io.reactivex.Observable

internal object YouTubeCommentsService: CommentsService {
    private fun getComments(key: String?): CommentGroup? {
        return key?.let { CommentsServiceInt.getComments(key) }
    }

    private fun toggleLike(key: String?) {
        key?.let { CommentsServiceInt.toggleLike(key) }
    }

    private fun toggleDislike(key: String?) {
        key?.let { CommentsServiceInt.toggleDislike(key) }
    }

    override fun getCommentsObserve(key: String?): Observable<CommentGroup> {
        return RxHelper.fromCallable { getComments(key) }
    }

    override fun toggleLikeObserve(key: String?): Observable<Void> {
        return RxHelper.fromRunnable { toggleLike(key) }
    }

    override fun toggleDislikeObserve(key: String?): Observable<Void> {
        return RxHelper.fromRunnable { toggleDislike(key) }
    }

    override fun createCommentObserve(videoId: String?, text: String?): Observable<CommentItem> {
        return RxHelper.fromCallable {
            val safeVideoId = videoId?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("Could not identify the video for this comment.")
            val safeText = text?.takeIf { it.isNotBlank() }
                ?: throw IllegalArgumentException("Comment text can't be empty.")
            CommentsServiceInt.createComment(safeVideoId, safeText)
        }
    }

    override fun replyObserve(videoId: String?, commentItem: CommentItem?, text: String?): Observable<CommentItem> {
        return RxHelper.fromCallable {
            val safeVideoId = videoId?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("Could not identify the video for this reply.")
            val safeCommentItem = commentItem
                ?: throw IllegalStateException("Could not identify the comment to reply to.")
            val safeText = text?.trim()?.takeIf { it.isNotEmpty() }
                ?: throw IllegalArgumentException("Reply text can't be empty.")
            CommentsServiceInt.reply(safeVideoId, safeCommentItem, safeText)
        }
    }

    override fun deleteCommentObserve(deleteCommentParams: String?): Observable<Void> {
        return RxHelper.fromRunnable {
            val safeParams = deleteCommentParams?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("YouTube did not provide a remove action for this comment.")
            CommentsServiceInt.deleteComment(safeParams)
        }
    }
}