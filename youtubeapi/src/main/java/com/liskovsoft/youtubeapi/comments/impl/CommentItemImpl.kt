package com.liskovsoft.youtubeapi.comments.impl

import com.liskovsoft.mediaserviceinterfaces.data.CommentItem
import com.liskovsoft.sharedutils.helpers.Helpers
import com.liskovsoft.youtubeapi.comments.gen.CommentItemWrapper
import com.liskovsoft.youtubeapi.comments.gen.getCommentId
import com.liskovsoft.youtubeapi.comments.gen.getAuthorPhotoUrl
import com.liskovsoft.youtubeapi.comments.gen.getContinuationKey
import com.liskovsoft.youtubeapi.comments.gen.getContinuationLabel
import com.liskovsoft.youtubeapi.comments.gen.isCurrentAccountComment
import com.liskovsoft.youtubeapi.common.models.gen.getOptimalResThumbnailUrl
import com.liskovsoft.youtubeapi.common.models.gen.getText
import com.liskovsoft.youtubeapi.service.YouTubeSignInService
import com.liskovsoft.googlecommon.service.oauth.YouTubeAccount

internal data class CommentItemImpl(
    val commentItemWrapper: CommentItemWrapper,
    private val replyParams: String?,
    private val replyAction: String?,
    private val deleteCommentParams: String? = null,
    private val ownComment: Boolean = deleteCommentParams != null
): CommentItem {
    private val commentRenderer by lazy {
        commentItemWrapper.commentThreadRenderer?.comment?.commentRenderer
    }

    private val idItem by lazy { commentItemWrapper.getCommentId() }

    private val messageIem by lazy { commentRenderer?.contentText?.getText() }

    private val authorNameItem by lazy { commentRenderer?.authorText?.getText() }

    private val authorPhotoItem by lazy {
        commentItemWrapper.getAuthorPhotoUrl()
            ?: commentRenderer?.authorThumbnail?.getOptimalResThumbnailUrl()
    }

    private val publishedDateItem by lazy { commentRenderer?.publishedTimeText?.getText() }

    private val nestedCommentKeyItem by lazy { commentRenderer?.getContinuationKey() }

    private val replyCountItem by lazy { commentRenderer?.getContinuationLabel()?.replace(" ", Helpers.NON_BREAKING_SPACE) }

    private val isLikedItem by lazy { commentRenderer?.isLiked ?: false }

    private val likeCountItem by lazy { commentRenderer?.voteCount?.getText() }

    override fun getId(): String? = idItem

    override fun getMessage(): String? = messageIem

    override fun getAuthorName(): String? = authorNameItem

    override fun getAuthorPhoto(): String? = authorPhotoItem

    override fun getPublishedDate(): String? = publishedDateItem

    override fun getNestedCommentsKey(): String? = nestedCommentKeyItem

    override fun getReplyParams(): String? = replyParams

    override fun getReplyAction(): String? = replyAction

    override fun getDeleteCommentParams(): String? = deleteCommentParams

    override fun isOwnComment(): Boolean {
        if (ownComment) {
            return true
        }

        val account = YouTubeSignInService.instance().selectedAccount as? YouTubeAccount
            ?: return false
        return isCurrentAccountComment(
            authorNameItem,
            account.channelName,
            account.name
        )
    }

    override fun isLiked(): Boolean = isLikedItem

    override fun getLikeCount(): String? = likeCountItem

    override fun getReplyCount(): String? = replyCountItem

    override fun isTopLevelComment(): Boolean =
        commentItemWrapper.commentThreadRenderer?.comment?.commentRenderer != null ||
            commentItemWrapper.commentViewModel != null

    override fun isEmpty(): Boolean = replyCountItem == null || nestedCommentKeyItem == null // empty replies fix
}