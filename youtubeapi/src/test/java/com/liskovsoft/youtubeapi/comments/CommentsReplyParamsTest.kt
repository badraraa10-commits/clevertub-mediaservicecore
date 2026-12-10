package com.liskovsoft.youtubeapi.comments

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URLDecoder
import java.util.Base64

class CommentsReplyParamsTest {
    @Test
    fun createsTopLevelCommentParamsWithExpectedProtobufBytes() {
        assertArrayEquals(
            byteArrayOf(
                0x12, 0x05, 0x76, 0x69, 0x64, 0x65, 0x6f, 0x2a, 0x00, 0x50, 0x07
            ),
            CommentsApiParams.buildCreateCommentProto("video")
        )
    }

    @Test
    fun createsReplyParamsWithExpectedProtobufBytes() {
        assertArrayEquals(
            byteArrayOf(
                0x12, 0x05, 0x76, 0x69, 0x64, 0x65, 0x6f,
                0x22, 0x06, 0x70, 0x61, 0x72, 0x65, 0x6e, 0x74,
                0x2a, 0x02, 0x08, 0x00, 0x50, 0x07
            ),
            CommentsApiParams.buildCreateReplyProto("video", "parent")
        )
    }

    @Test
    fun encodesProtoAsPaddedStandardBase64ThenUrlEncodesIt() {
        val encodedParams = CommentsApiParams.encodeParams(
            CommentsApiParams.buildCreateCommentProto("x")
        )
        assertTrue(encodedParams.contains("%3D"))
        val base64 = URLDecoder.decode(encodedParams, "UTF-8")
        assertTrue(base64.endsWith("="))
        assertArrayEquals(
            CommentsApiParams.buildCreateCommentProto("x"),
            Base64.getDecoder().decode(base64)
        )
    }
}
