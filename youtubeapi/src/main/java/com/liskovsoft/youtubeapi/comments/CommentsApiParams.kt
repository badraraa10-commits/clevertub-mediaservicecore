package com.liskovsoft.youtubeapi.comments

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.liskovsoft.youtubeapi.common.helpers.AppClient
import com.liskovsoft.youtubeapi.common.helpers.PostDataHelper
import okio.ByteString.Companion.toByteString
import java.io.ByteArrayOutputStream
import java.net.URLEncoder

internal object CommentsApiParams {
    private const val COMMENT_ACTION_TEMPLATE: String = "\"actions\":[\"%s\"]"
    private val gson = Gson()

    fun getCommentsQuery(commentsKey: String): String {
        return getCommentsQuery(commentsKey, AppClient.TV)
    }

    fun getCommentsQuery(commentsKey: String, client: AppClient): String {
        val chatData = String.format("\"continuation\":\"%s\"", commentsKey)
        return PostDataHelper.createQuery(client, chatData)
    }

    fun getActionQuery(actionKey: String): String {
        return PostDataHelper.createQueryTV(String.format(COMMENT_ACTION_TEMPLATE, actionKey))
    }

    fun getCreateCommentQuery(videoId: String, text: String): String =
        getTvWriteQuery("createCommentParams", encodeParams(buildCreateCommentProto(videoId)), text)

    fun getCreateReplyQuery(videoId: String, parentCommentId: String, text: String): String =
        getTvWriteQuery(
            "createReplyParams",
            encodeParams(buildCreateReplyProto(videoId, parentCommentId)),
            text
        )

    internal fun buildCreateCommentProto(videoId: String): ByteArray =
        ByteArrayOutputStream().apply {
            writeStringField(2, videoId)
            writeLengthDelimitedField(5, byteArrayOf())
            writeVarintField(10, 7)
        }.toByteArray()

    internal fun buildCreateReplyProto(videoId: String, parentCommentId: String): ByteArray =
        ByteArrayOutputStream().apply {
            writeStringField(2, videoId)
            writeStringField(4, parentCommentId)
            writeLengthDelimitedField(5, byteArrayOf(0x08, 0x00))
            writeVarintField(10, 7)
        }.toByteArray()

    internal fun encodeParams(proto: ByteArray): String =
        URLEncoder.encode(proto.toByteString().base64(), "UTF-8")

    private fun getTvWriteQuery(paramName: String, params: String, text: String): String {
        val payload = JsonObject().apply {
            addProperty(paramName, params)
            addProperty("commentText", text)
        }
        val serialized = gson.toJson(payload)
        return PostDataHelper.createQueryTV(serialized.substring(1, serialized.length - 1))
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