package com.liskovsoft.youtubeapi.comments

import android.util.Log
import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.liskovsoft.googlecommon.common.helpers.RetrofitHelper
import com.liskovsoft.googlecommon.common.helpers.RetrofitOkHttpHelper
import com.liskovsoft.mediaserviceinterfaces.data.CommentGroup
import com.liskovsoft.mediaserviceinterfaces.data.CommentItem
import com.liskovsoft.youtubeapi.app.AppService
import com.liskovsoft.youtubeapi.comments.gen.CommentsResult
import com.liskovsoft.youtubeapi.comments.gen.getActiveCommentItem
import com.liskovsoft.youtubeapi.comments.gen.getComments
import com.liskovsoft.youtubeapi.comments.gen.getDislikeParams
import com.liskovsoft.youtubeapi.comments.gen.findString
import com.liskovsoft.youtubeapi.comments.gen.getLikeParams
import com.liskovsoft.youtubeapi.comments.gen.getUnLikeParams
import com.liskovsoft.youtubeapi.comments.gen.findDeleteCommentParams
import com.liskovsoft.youtubeapi.comments.impl.CommentGroupImpl
import com.liskovsoft.youtubeapi.comments.impl.CommentItemImpl
import com.liskovsoft.youtubeapi.comments.gen.CommentItemWrapper
import com.liskovsoft.youtubeapi.comments.gen.CommentRenderer
import com.liskovsoft.youtubeapi.common.helpers.AppClient
import com.liskovsoft.youtubeapi.next.v2.WatchNextApi
import com.liskovsoft.youtubeapi.service.YouTubeSignInService
import retrofit2.Call
import retrofit2.Response
import java.io.IOException

internal object CommentsServiceInt {
    private const val TAG = "CommentsWrite"
    private val mApi = RetrofitHelper.create(CommentsApi::class.java)
    private val mWatchNextApi = RetrofitHelper.create(WatchNextApi::class.java)
    private val mGson = Gson()

    fun getComments(key: String): CommentGroup? =
        getCommentsResult(key)?.let { CommentGroupImpl(it) }

    fun toggleLike(key: String) {
        val activeCommentItem = getCommentsResult(key)?.getActiveCommentItem()
        val params = activeCommentItem?.let {
            if (it.isLiked == true) it.getUnLikeParams() else it.getLikeParams()
        }
        params?.let { RetrofitHelper.get(mApi.commentAction(CommentsApiParams.getActionQuery(it))) }
    }

    fun toggleDislike(key: String) {
        val params = getCommentsResult(key)?.getActiveCommentItem()?.getDislikeParams()
        params?.let { RetrofitHelper.get(mApi.commentAction(CommentsApiParams.getActionQuery(it))) }
    }

    fun createComment(videoId: String, text: String): CommentItem {
        checkWriteAuth()
        val response = executeWrite(
            mApi.createComment(CommentsApiParams.getCreateCommentQuery(videoId, text)),
            isReply = false,
            videoId = videoId
        )
        validateWriteResponse(response)
        return findCommentItem(response) ?: EmptyCommentItem
    }

    fun reply(videoId: String, commentItem: CommentItem, text: String): CommentItem {
        if (!commentItem.isTopLevelComment) {
            throw IllegalArgumentException("Replies to replies are not supported.")
        }
        val commentId = commentItem.id?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Could not identify the comment to reply to.")

        checkWriteAuth()
        val response = executeWrite(
            mApi.createCommentReply(
                CommentsApiParams.getCreateReplyQuery(videoId, commentId, text)
            ),
            isReply = true,
            videoId = videoId,
            commentId = commentId
        )
        validateWriteResponse(response)
        return findCommentItem(response) ?: EmptyCommentItem
    }

    fun deleteComment(deleteCommentParams: String) {
        val params = deleteCommentParams.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("YouTube did not provide a remove action for this comment.")
        checkWriteAuth()

        val trackedCall = TrackedCall(mApi.commentAction(CommentsApiParams.getActionQuery(params)))
        try {
            RetrofitHelper.getWithErrors(trackedCall)
        } catch (error: RuntimeException) {
            val status = trackedCall.statusCode?.let { "HTTP $it" } ?: "network error"
            val body = trackedCall.responseBody ?: error.message ?: "(empty response body)"
            Log.e(TAG, "Comment removal failed: $status body=$body", error)
            throw IllegalStateException("Comment removal failed ($status): $body", error)
        }

        if (trackedCall.successful == false) {
            val status = trackedCall.statusCode?.let { "HTTP $it" } ?: "network error"
            val body = trackedCall.responseBody ?: "(empty response body)"
            throw IllegalStateException("Comment removal failed ($status): $body")
        }
    }

    private fun checkWriteAuth() {
        YouTubeSignInService.instance().checkAuth()
        if (RetrofitOkHttpHelper.authHeaders["Authorization"].isNullOrBlank()) {
            throw IllegalStateException("Autentifică-te în YouTube înainte de a publica un comentariu.")
        }
    }

    private fun executeWrite(
        call: Call<JsonElement?>,
        isReply: Boolean,
        videoId: String,
        commentId: String? = null
    ): JsonElement {
        val trackedCall = TrackedCall(call)
        val response = try {
            RetrofitHelper.getWithErrors(trackedCall)
        } catch (error: RuntimeException) {
            throw writeFailure(trackedCall, isReply, videoId, commentId, error)
        }

        if (trackedCall.successful == false) {
            throw writeFailure(trackedCall, isReply, videoId, commentId)
        }
        return response ?: throw writeFailure(
            trackedCall,
            isReply,
            videoId,
            commentId,
            IllegalStateException("YouTube returned an empty response.")
        )
    }

    private fun writeFailure(
        call: TrackedCall<JsonElement?>,
        isReply: Boolean,
        videoId: String,
        commentId: String?,
        cause: Throwable? = null
    ): IllegalStateException {
        val status = call.statusCode?.let { "HTTP $it" } ?: "network error"
        val body = call.responseBody ?: "(empty response body)"

        if (isReply && call.statusCode == 400 && commentId != null) {
            val link = "https://www.youtube.com/watch?v=$videoId&lc=$commentId"
            return IllegalStateException(
                "Răspunsurile nu sunt acceptate cu autentificarea curentă (HTTP 400). " +
                    "Poți răspunde aici: $link. Răspuns: $body",
                cause
            )
        }

        return IllegalStateException("Cererea de comentariu YouTube a eșuat ($status): $body", cause)
    }

    private fun validateWriteResponse(response: JsonElement) {
        val actionResult = findProperty(response, "actionResult")
        val status = actionResult?.asJsonObject
            ?.get("status")
            ?.takeIf { it.isJsonPrimitive }
            ?.asString
        if (status != "STATUS_SUCCEEDED") {
            val feedback = findFeedbackText(response)
            Log.e(TAG, "Write failed: status=$status response=$response")
            throw IllegalStateException(feedback ?: "YouTube nu a acceptat comentariul.")
        }
    }

    private fun findFeedbackText(element: JsonElement): String? {
        val feedback = findProperty(element, "feedbackText")
            ?.takeIf { it.isJsonObject }
            ?.asJsonObject
            ?.get("runs")
            ?.takeIf { it.isJsonArray }
            ?.asJsonArray
            ?: return null
        return feedback.mapNotNull { run ->
            run.takeIf { it.isJsonObject }
                ?.asJsonObject
                ?.get("text")
                ?.takeIf { it.isJsonPrimitive }
                ?.asString
        }.joinToString("").takeIf { it.isNotBlank() }
    }

    private fun findCommentItem(element: JsonElement): CommentItem? {
        val rendererJson = findCommentRenderer(element) ?: return null
        val renderer = mGson.fromJson(rendererJson, CommentRenderer::class.java)
        val wrapper = CommentItemWrapper(
            CommentItemWrapper.CommentThreadRenderer(
                CommentItemWrapper.CommentThreadRenderer.Comment(renderer)
            ),
            null
        )
        val deleteParams = rendererJson.findDeleteCommentParams()
        return CommentItemImpl(wrapper, null, null, deleteParams, ownComment = true)
    }

    private fun findCommentRenderer(element: JsonElement): JsonObject? {
        if (element.isJsonObject) {
            val obj = element.asJsonObject
            obj.get("commentRenderer")
                ?.takeIf { it.isJsonObject && it.asJsonObject.has("commentId") }
                ?.let { return it.asJsonObject }
            obj.entrySet().forEach { (_, value) ->
                findCommentRenderer(value)?.let { return it }
            }
        } else if (element.isJsonArray) {
            element.asJsonArray.forEach { item ->
                findCommentRenderer(item)?.let { return it }
            }
        }
        return null
    }

    private fun findProperty(element: JsonElement, key: String): JsonElement? {
        if (element.isJsonObject) {
            val obj = element.asJsonObject
            obj.get(key)?.let { return it }
            obj.entrySet().forEach { (_, value) ->
                findProperty(value, key)?.let { return it }
            }
        } else if (element.isJsonArray) {
            element.asJsonArray.forEach { item ->
                findProperty(item, key)?.let { return it }
            }
        }
        return null
    }

    private fun getCommentsResult(commentsKey: String): CommentsResult? {
        val query = CommentsApiParams.getCommentsQuery(commentsKey, AppClient.TV)
        val response = RetrofitHelper.getResponse(
            mApi.getCommentsRaw(query, AppService.instance().visitorData)
        )
        val rawResult = response?.body() ?: return null
        if (!response.isSuccessful) return null
        return mGson.fromJson(rawResult, CommentsResult::class.java)
    }

    private class TrackedCall<T>(private val delegate: Call<T>) : Call<T> by delegate {
        var statusCode: Int? = null
            private set
        var successful: Boolean? = null
            private set
        var responseBody: String? = null
            private set

        override fun execute(): Response<T> {
            try {
                return delegate.execute().also { response ->
                    statusCode = response.code()
                    successful = response.isSuccessful
                    if (!response.isSuccessful) {
                        responseBody = response.raw().peekBody(Long.MAX_VALUE).string()
                        Log.e(TAG, "Comment write failed: HTTP ${response.code()} body=$responseBody")
                    }
                }
            } catch (error: IOException) {
                Log.e(TAG, "Comment write network failure", error)
                throw IllegalStateException("Comment write network failure: ${error.message}", error)
            }
        }
    }

    private object EmptyCommentItem : CommentItem {
        override fun getId(): String? = null
        override fun getMessage(): String? = null
        override fun getAuthorName(): String? = null
        override fun getAuthorPhoto(): String? = null
        override fun getPublishedDate(): String? = null
        override fun getNestedCommentsKey(): String? = null
        override fun getReplyParams(): String? = null
        override fun getReplyAction(): String? = null
        override fun isLiked(): Boolean = false
        override fun getLikeCount(): String? = null
        override fun getReplyCount(): String? = null
        override fun isTopLevelComment(): Boolean = false
        override fun isEmpty(): Boolean = true
    }
}
