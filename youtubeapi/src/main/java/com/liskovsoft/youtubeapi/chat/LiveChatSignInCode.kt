package com.liskovsoft.youtubeapi.chat

data class LiveChatSignInCode(
    val userCode: String,
    val verificationUrl: String
)
