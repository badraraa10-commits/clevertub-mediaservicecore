package com.liskovsoft.youtubeapi.comments

import com.google.gson.JsonElement
import com.liskovsoft.youtubeapi.comments.gen.CommentsResult
import com.liskovsoft.googlecommon.common.converters.gson.WithGson
import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.POST

@WithGson
internal interface CommentsApi {
    @Headers("Content-Type: application/json")
    @POST("https://www.youtube.com/youtubei/v1/next")
    fun getComments(@Body commentsQuery: String): Call<CommentsResult?>

    @Headers("Content-Type: application/json")
    @POST("https://www.youtube.com/youtubei/v1/next")
    fun getComments(
        @Body commentsQuery: String,
        @Header("X-Goog-Visitor-Id") visitorId: String?
    ): Call<CommentsResult?>

    @Headers("Content-Type: application/json")
    @POST("https://www.youtube.com/youtubei/v1/next")
    fun getCommentsRaw(
        @Body commentsQuery: String,
        @Header("X-Goog-Visitor-Id") visitorId: String?
    ): Call<JsonElement?>

    @Headers("Content-Type: application/json")
    @POST("https://www.youtube.com/youtubei/v1/comment/perform_comment_action")
    fun commentAction(@Body actionQuery: String): Call<Void?>

    @Headers("Content-Type: application/json")
    @POST("https://www.youtube.com/youtubei/v1/comment/create_comment")
    fun createComment(@Body commentQuery: String): Call<JsonElement?>

    @Headers("Content-Type: application/json")
    @POST("https://www.youtube.com/youtubei/v1/comment/create_comment_reply")
    fun createCommentReply(@Body replyQuery: String): Call<JsonElement?>
}