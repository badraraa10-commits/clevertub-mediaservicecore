package com.liskovsoft.youtubeapi.chat

import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.liskovsoft.youtubeapi.common.helpers.AppClient
import com.liskovsoft.youtubeapi.common.helpers.PostDataHelper
import okio.ByteString.Companion.toByteString
import java.io.ByteArrayOutputStream
import java.util.UUID

internal object LiveChatApiParams {
    private val gson = Gson()

    fun getLiveChatQuery(chatKey: String): String {
        return getLiveChatQuery(chatKey, AppClient.TV)
    }

    fun getLiveChatQuery(chatKey: String, client: AppClient): String {
        val chatData = String.format("\"continuation\":\"%s\"", chatKey)
        return PostDataHelper.createQuery(client, chatData)
    }

    fun getSendMessageQuery(videoId: String, channelId: String, text: String): String {
        return getSendMessageQuery(text, encodeSendMessageParams(videoId, channelId), AppClient.TV)
    }

    fun getSendMessageQuery(
        text: String,
        params: String,
        client: AppClient,
        clientMessageId: String = UUID.randomUUID().toString()
    ): String {
        val payload = JsonObject().apply {
            add("richMessage", JsonObject().apply {
                add("textSegments", JsonArray().apply {
                    add(JsonObject().apply { addProperty("text", text) })
                })
            })
            addProperty("clientMessageId", clientMessageId)
            addProperty("params", params)
        }
        val serialized = gson.toJson(payload)
        return PostDataHelper.createQuery(client, serialized.substring(1, serialized.length - 1))
    }

    internal fun buildSendMessageProto(videoId: String, channelId: String): ByteArray {
        val ids = ByteArrayOutputStream().apply {
            writeStringField(1, channelId)
            writeStringField(2, videoId)
        }.toByteArray()
        val params = ByteArrayOutputStream().apply {
            writeLengthDelimitedField(5, ids)
        }.toByteArray()

        return ByteArrayOutputStream().apply {
            writeLengthDelimitedField(1, params)
            writeVarintField(2, 1)
            writeVarintField(3, 4)
        }.toByteArray()
    }

    internal fun encodeSendMessageParams(videoId: String, channelId: String): String {
        val params = buildSendMessageProto(videoId, channelId).toByteString().base64()
        val encodedParams = encodeURIComponent(params)
        return encodedParams.toByteArray(Charsets.UTF_8).toByteString().base64()
    }

    internal fun encodeURIComponent(value: String): String {
        val unescaped = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_.!~*'()"
        val hex = "0123456789ABCDEF"
        return buildString {
            value.toByteArray(Charsets.UTF_8).forEach { byte ->
                val valueByte = byte.toInt() and 0xff
                val char = valueByte.toChar()
                if (char in unescaped) {
                    append(char)
                } else {
                    append('%')
                    append(hex[valueByte ushr 4])
                    append(hex[valueByte and 0x0f])
                }
            }
        }
    }

    private fun ByteArrayOutputStream.writeStringField(fieldNumber: Int, value: String) {
        writeLengthDelimitedField(fieldNumber, value.toByteArray(Charsets.UTF_8))
    }

    private fun ByteArrayOutputStream.writeLengthDelimitedField(fieldNumber: Int, value: ByteArray) {
        writeVarint((fieldNumber shl 3) or 2)
        writeVarint(value.size)
        write(value)
    }

    private fun ByteArrayOutputStream.writeVarintField(fieldNumber: Int, value: Int) {
        writeVarint(fieldNumber shl 3)
        writeVarint(value)
    }

    private fun ByteArrayOutputStream.writeVarint(value: Int) {
        var remaining = value
        while (remaining and 0x7f.inv() != 0) {
            write((remaining and 0x7f) or 0x80)
            remaining = remaining ushr 7
        }
        write(remaining)
    }
}