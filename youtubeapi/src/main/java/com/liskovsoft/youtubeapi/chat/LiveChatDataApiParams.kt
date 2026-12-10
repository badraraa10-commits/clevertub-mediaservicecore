package com.liskovsoft.youtubeapi.chat

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.JsonSyntaxException

internal object LiveChatDataApiParams {
    fun createInsertBody(liveChatId: String, text: String): JsonObject =
        JsonObject().apply {
            add("snippet", JsonObject().apply {
                addProperty("liveChatId", liveChatId)
                addProperty("type", "textMessageEvent")
                add("textMessageDetails", JsonObject().apply {
                    addProperty("messageText", text)
                })
            })
        }

    fun getActiveLiveChatId(response: com.google.gson.JsonElement?): String? =
        response?.takeIf { it.isJsonObject }
            ?.asJsonObject
            ?.getAsJsonArray("items")
            ?.firstOrNull()
            ?.takeIf { it.isJsonObject }
            ?.asJsonObject
            ?.getAsJsonObject("liveStreamingDetails")
            ?.get("activeLiveChatId")
            ?.takeIf { it.isJsonPrimitive }
            ?.asString
            ?.takeIf { it.isNotBlank() }

    fun getApiError(responseBody: String?): LiveChatDataApiError {
        if (responseBody.isNullOrBlank()) {
            return LiveChatDataApiError(null, null, null)
        }

        return try {
            val root = JsonParser().parse(responseBody)
                .takeIf { it.isJsonObject }
                ?.asJsonObject
            val errorElement = root?.get("error")
            if (errorElement?.isJsonPrimitive == true) {
                return LiveChatDataApiError(
                    errorElement.asString,
                    null,
                    root?.get("error_description")?.takeIf { it.isJsonPrimitive }?.asString
                )
            }
            val error = errorElement
                ?.takeIf { it.isJsonObject }
                ?.asJsonObject
            val nestedError = error?.getAsJsonArray("errors")?.firstOrNull()
                ?.takeIf { it.isJsonObject }
                ?.asJsonObject
            LiveChatDataApiError(
                nestedError?.get("reason")?.takeIf { it.isJsonPrimitive }?.asString,
                error?.get("status")?.takeIf { it.isJsonPrimitive }?.asString
                    ?: nestedError?.get("status")?.takeIf { it.isJsonPrimitive }?.asString,
                error?.get("message")?.takeIf { it.isJsonPrimitive }?.asString
                    ?: error?.get("error_description")?.takeIf { it.isJsonPrimitive }?.asString
            )
        } catch (_: JsonSyntaxException) {
            LiveChatDataApiError(null, null, null)
        }
    }
}

internal data class LiveChatDataApiError(
    val reason: String?,
    val status: String?,
    val message: String?
)
