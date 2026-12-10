package com.liskovsoft.youtubeapi.chat

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test
import java.net.URLDecoder
import java.util.Base64

class LiveChatApiParamsTest {
    @Test
    fun createsLiveMessageParamsWithExpectedProtobufBytes() {
        assertArrayEquals(
            byteArrayOf(
                0x0A, 0x12, 0x2A, 0x10, 0x0A, 0x07,
                0x63, 0x68, 0x61, 0x6E, 0x6E, 0x65, 0x6C,
                0x12, 0x05, 0x76, 0x69, 0x64, 0x65, 0x6F,
                0x10, 0x01, 0x18, 0x04
            ),
            LiveChatApiParams.buildSendMessageProto("video", "channel")
        )
    }

    @Test
    fun encodesParamsAsBase64OfUrlEncodedBase64() {
        val encodedParams = LiveChatApiParams.encodeSendMessageParams("video", "channel")
        assertEquals("Q2hJcUVBb0hZMmhoYm01bGJCSUZkbWxrWlc4UUFSZ0U=", encodedParams)
        val urlEncodedBase64 = Base64.getDecoder().decode(encodedParams).toString(Charsets.UTF_8)
        val protoBase64 = URLDecoder.decode(urlEncodedBase64, "UTF-8")

        assertArrayEquals(
            LiveChatApiParams.buildSendMessageProto("video", "channel"),
            Base64.getDecoder().decode(protoBase64)
        )
    }

    @Test
    fun encodesParamsWithEncodeURIComponentRules() {
        assertEquals("a%2Bb%2Fc%3D", LiveChatApiParams.encodeURIComponent("a+b/c="))
    }

    @Test
    fun createsOfficialDataApiInsertBody() {
        val body = LiveChatDataApiParams.createInsertBody("chat-id", "hello")

        assertEquals(
            """{"snippet":{"liveChatId":"chat-id","type":"textMessageEvent","textMessageDetails":{"messageText":"hello"}}}""",
            body.toString()
        )
    }

    @Test
    fun parsesActiveLiveChatId() {
        val liveChatId = LiveChatDataApiParams.getActiveLiveChatId(
            com.google.gson.JsonParser().parse(
                """{"items":[{"liveStreamingDetails":{"activeLiveChatId":"chat-id"}}]}"""
            )
        )

        assertEquals("chat-id", liveChatId)
    }

    @Test
    fun extractsDataApiFailureReasonAndMessage() {
        val error = LiveChatDataApiParams.getApiError(
            """{"error":{"code":403,"message":"Quota exceeded","status":"RESOURCE_EXHAUSTED","errors":[{"reason":"quotaExceeded"}]}}"""
        )

        assertEquals("quotaExceeded", error.reason)
        assertEquals("RESOURCE_EXHAUSTED", error.status)
        assertEquals("Quota exceeded", error.message)
    }
}
