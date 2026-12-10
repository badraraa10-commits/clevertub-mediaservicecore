package com.liskovsoft.youtubeapi.chat

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.liskovsoft.googlecommon.common.converters.gson.WithGson
import com.liskovsoft.sharedutils.okhttp.OkHttpManager
import okhttp3.OkHttpClient
import retrofit2.Call
import retrofit2.Retrofit
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.Header
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query
import com.liskovsoft.googlecommon.common.converters.gson.GsonConverterFactory

@WithGson
internal interface LiveChatDataApi {
    @FormUrlEncoded
    @POST("https://oauth2.googleapis.com/device/code")
    fun getDeviceCode(
        @Field("client_id") clientId: String,
        @Field("scope") scope: String
    ): Call<JsonElement?>

    @FormUrlEncoded
    @POST("https://oauth2.googleapis.com/token")
    fun pollDeviceToken(
        @Field("client_id") clientId: String,
        @Field("client_secret") clientSecret: String,
        @Field("device_code") deviceCode: String,
        @Field("grant_type") grantType: String
    ): Call<JsonElement?>

    @FormUrlEncoded
    @POST("https://oauth2.googleapis.com/token")
    fun refreshDeviceToken(
        @Field("client_id") clientId: String,
        @Field("client_secret") clientSecret: String,
        @Field("grant_type") grantType: String,
        @Field("refresh_token") refreshToken: String
    ): Call<JsonElement?>

    @GET("youtube/v3/videos")
    fun getLiveChatInfo(
        @Header("Authorization") authorization: String,
        @Query("part") part: String,
        @Query("id") videoId: String
    ): Call<JsonElement?>

    @POST("youtube/v3/liveChat/messages")
    fun insertLiveChatMessage(
        @Header("Authorization") authorization: String,
        @Query("part") part: String,
        @Body body: JsonObject
    ): Call<JsonElement?>
}

internal object LiveChatDataApiProvider {
    val instance: LiveChatDataApi by lazy {
        val client: OkHttpClient = OkHttpManager.instance().client.newBuilder().apply {
            interceptors().removeAll {
                it.javaClass.name == "okhttp3.logging.HttpLoggingInterceptor" ||
                    it.javaClass.name.startsWith("com.localebro.okhttpprofiler.")
            }
        }.build()
        Retrofit.Builder()
            .baseUrl("https://www.googleapis.com/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(LiveChatDataApi::class.java)
    }
}
