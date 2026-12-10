package com.liskovsoft.youtubeapi.comments.gen

import com.google.gson.JsonElement
import com.liskovsoft.youtubeapi.next.v2.gen.ContinuationItem

internal data class CommentsResult(
    val continuationContents: ContinuationContents?,
    val onResponseReceivedEndpoints: JsonElement? = null,
    val frameworkUpdates: FrameworkUpdates? = null
) {
    data class ContinuationContents(
        val itemSectionContinuation: ItemSectionContinuation?
    ) {
        data class ItemSectionContinuation(
            val contents: List<CommentItemWrapper?>?,
            val continuations: List<ContinuationItem?>?
        )
    }

    data class FrameworkUpdates(
        val entityBatchUpdate: EntityBatchUpdate?
    ) {
        data class EntityBatchUpdate(
            val mutations: List<Mutation?>?
        ) {
            data class Mutation(
                val entityKey: String?,
                val payload: JsonElement?
            )
        }
    }
}