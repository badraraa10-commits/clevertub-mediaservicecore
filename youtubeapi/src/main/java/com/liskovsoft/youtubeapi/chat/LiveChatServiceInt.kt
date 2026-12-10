package com.liskovsoft.youtubeapi.chat

import com.google.gson.Gson
import com.google.gson.JsonElement
import com.liskovsoft.youtubeapi.BuildConfig
import com.liskovsoft.googlecommon.common.helpers.RetrofitHelper
import com.liskovsoft.youtubeapi.common.helpers.AppClient
import com.liskovsoft.mediaserviceinterfaces.data.ChatItem
import com.liskovsoft.sharedutils.mylogger.Log
import com.liskovsoft.youtubeapi.chat.gen.LiveChatResult
import com.liskovsoft.youtubeapi.chat.gen.getActions
import com.liskovsoft.youtubeapi.chat.gen.getContinuation
import com.liskovsoft.youtubeapi.chat.impl.ChatItemImpl
import java.io.InterruptedIOException
import java.net.SocketTimeoutException
import java.util.concurrent.ConcurrentHashMap

internal object LiveChatServiceInt {
    private val TAG = LiveChatServiceInt::class.simpleName
    private val mApi = RetrofitHelper.create(LiveChatApi::class.java)
    private val mDataApi = LiveChatDataApiProvider.instance
    private val gson = Gson()
    private val activeLiveChatIds = ConcurrentHashMap<String, String>()

    fun openLiveChat(chatKey: String, onChatItem: OnChatItem) {
        // It's common to stream to be interrupted multiple times
        while (true) {
            try {
                openLiveChatInt(chatKey, onChatItem)
                Thread.sleep(5_000) // fix too frequent request
            } catch (e: SocketTimeoutException) {
                Log.e(TAG, "Connection hanged. Reconnecting...")
            } catch (e: InterruptedIOException) {
                Log.e(TAG, "Oops. Stopping. Listening thread interrupted.")
                break
            } catch (e: InterruptedException) {
                Log.e(TAG, "Oops. Stopping. Listening thread interrupted.")
                break
            } catch (e: NullPointerException) {
                Log.e(TAG, "Oops. Stopping. Got NPE.")
                e.printStackTrace()
                break
            } catch (e: Throwable) {
                Log.e(TAG, e.message)
                // Continue to listen whichever is happening.
                // Android 4.4: StackOverflowError sometimes (is it recoverable?)
            }
        }
    }

    @Suppress("UNUSED_PARAMETER")
    fun sendMessage(videoId: String, channelId: String, chatKey: String, text: String) {
        LiveChatOAuthService.getAccessToken()

        val liveChatId = activeLiveChatIds[videoId] ?: loadActiveLiveChatId(videoId)
        val insertBody = LiveChatDataApiParams.createInsertBody(liveChatId, text)
        val result = executeDataApi("message insert") {
            mDataApi.insertLiveChatMessage(
                "Bearer ${LiveChatOAuthService.getAccessToken()}",
                "snippet",
                insertBody
            )
        }
        val messageId = result?.takeIf { it.isJsonObject }
            ?.asJsonObject
            ?.get("id")
            ?.takeIf { it.isJsonPrimitive }
            ?.asString
        if (messageId.isNullOrBlank()) {
            throw IllegalStateException("YouTube accepted the live-chat request without returning a message ID.")
        }
    }

    private fun openLiveChatInt(chatKey: String, onChatItem: OnChatItem) {
        var continuationKey: String? = chatKey
        var timeoutMs: Int?

        while (true) {
            if (continuationKey.isNullOrEmpty()) {
                break
            }

            val chatResult = getLiveChatResult(continuationKey)
            val continuation = chatResult?.getContinuation()
            continuationKey = continuation?.continuation
            timeoutMs = continuation?.timeoutMs

            val actions = chatResult?.getActions()
            actions?.forEach { it?.let { onChatItem.onChatItem(ChatItemImpl(it)) } }

            timeoutMs?.run { Thread.sleep(timeoutMs.toLong()) }
        }
    }

    private fun getLiveChatResult(chatKey: String): LiveChatResult? {
        val result = getLiveChatResponse(
            chatKey,
            AppClient.TV,
            "polling"
        ) ?: return null
        return gson.fromJson(result, LiveChatResult::class.java)
    }

    interface OnChatItem {
        fun onChatItem(chatItem: ChatItem)
    }

    private fun getLiveChatResponse(chatKey: String, client: AppClient, source: String): JsonElement? {
        val response = RetrofitHelper.getResponse(
            mApi.getLiveChatRaw(LiveChatApiParams.getLiveChatQuery(chatKey, client))
        ) ?: return null
        val body = response.body()
        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Live-chat lookup source=$source client=$client HTTP ${response.code()} bodyPresent=${body != null}")
        }
        return body.takeIf { response.isSuccessful }
    }

    private fun loadActiveLiveChatId(videoId: String): String {
        val response = executeDataApi("live-chat lookup") {
            mDataApi.getLiveChatInfo(
                "Bearer ${LiveChatOAuthService.getAccessToken()}",
                "liveStreamingDetails",
                videoId
            )
        }
        val liveChatId = LiveChatDataApiParams.getActiveLiveChatId(response)
            ?: throw IllegalStateException("No active live chat is available for this stream.")
        activeLiveChatIds[videoId] = liveChatId
        return liveChatId
    }

    private fun <T> executeDataApi(step: String, callFactory: () -> retrofit2.Call<T>): T? {
        var response = RetrofitHelper.getResponse(callFactory())
            ?: throw IllegalStateException("YouTube Data API $step returned no response.")
        if (response.code() == 401) {
            response.errorBody()?.close()
            LiveChatOAuthService.refreshAccessToken()
            response = RetrofitHelper.getResponse(callFactory())
                ?: throw IllegalStateException("YouTube Data API $step returned no response after refreshing sign-in.")
        }
        if (!response.isSuccessful) {
            val errorBody = response.errorBody()?.string()
            val apiError = LiveChatDataApiParams.getApiError(errorBody)
            if (BuildConfig.DEBUG) {
                Log.d(
                    TAG,
                    "YouTube Data API $step failed HTTP ${response.code()} reason=${apiError.reason.orEmpty()} " +
                        "status=${apiError.status.orEmpty()} message=${apiError.message.orEmpty()}"
                )
            }
            throw IllegalStateException(formatApiError(step, response.code(), apiError))
        }
        return response.body()
    }

    private fun formatApiError(step: String, httpCode: Int, error: LiveChatDataApiError): String {
        val reasonMessage = when (error.reason) {
            "liveChatDisabled" -> "Live chat is disabled for this stream."
            "liveChatEnded" -> "This live chat has ended."
            "liveChatNotFound" -> "YouTube could not find an active live chat for this stream."
            "rateLimitExceeded" -> "YouTube is limiting live-chat messages. Try again later."
            "quotaExceeded" -> "The YouTube API quota has been exceeded."
            "accessNotConfigured" -> "YouTube Data API v3 is not enabled for the chat OAuth project."
            "forbidden", "insufficientPermissions" -> "This sign-in is not permitted to send live-chat messages."
            else -> null
        }
        val serverMessage = error.message?.takeIf { it.isNotBlank() }
        val message = when {
            reasonMessage != null && serverMessage != null -> "$reasonMessage $serverMessage"
            reasonMessage != null -> reasonMessage
            serverMessage != null -> serverMessage
            else -> "YouTube did not accept the live-chat request."
        }
        return "Live-chat $step failed (HTTP $httpCode${error.reason?.let { ", $it" }.orEmpty()}): $message"
    }

}