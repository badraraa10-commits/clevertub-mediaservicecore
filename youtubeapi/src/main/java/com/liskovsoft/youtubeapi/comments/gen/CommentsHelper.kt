package com.liskovsoft.youtubeapi.comments.gen

import com.google.gson.JsonElement
import com.liskovsoft.googlecommon.common.helpers.YouTubeHelper
import com.liskovsoft.youtubeapi.common.models.gen.getAccessibilityLabel
import com.liskovsoft.youtubeapi.common.models.gen.getContinuations
import com.liskovsoft.youtubeapi.common.models.gen.getDefaultParams
import com.liskovsoft.youtubeapi.common.models.gen.getOptimalResThumbnailUrl
import com.liskovsoft.youtubeapi.common.models.gen.getToggleParams
import com.liskovsoft.youtubeapi.next.v2.gen.getContinuationToken

internal fun CommentsResult.getComments(): List<CommentItemWrapper?>? = continuationContents?.itemSectionContinuation?.contents
internal fun CommentsResult.getContinuationKey(): String? = continuationContents?.itemSectionContinuation?.continuations
    ?.getContinuationToken() ?: findContinuationToken(onResponseReceivedEndpoints)
internal fun CommentsResult.getActiveCommentItem(): CommentRenderer? = getComments()?.getOrNull(0)?.commentRenderer

internal fun CommentItemWrapper.getCommentItem() = commentThreadRenderer?.comment?.commentRenderer ?: commentRenderer

internal fun CommentItemWrapper.getCommentId(): String? =
    getCommentItem()?.commentId ?: commentViewModel.findString("commentId")

internal fun isCurrentAccountComment(
    authorName: String?,
    channelHandle: String?,
    accountName: String?
): Boolean {
    val author = authorName.normalizeCommentAuthor() ?: return false
    return author == channelHandle.normalizeCommentAuthor() ||
        author == accountName.normalizeCommentAuthor()
}

private fun String?.normalizeCommentAuthor(): String? =
    this?.trim()
        ?.removePrefix("@")
        ?.lowercase()
        ?.takeIf { it.isNotEmpty() }

internal fun CommentItemWrapper.getDeleteCommentParams(
    toolbarEntities: Map<String, JsonElement> = emptyMap()
): String? {
    val comment = getCommentItem()
    val model = commentViewModel
    val menus = listOfNotNull(model, comment?.menu, comment?.actionMenu)
    val directParams = menus.firstNotNullOfOrNull { it.findString("deleteCommentParams") }
    if (directParams != null) {
        return directParams
    }

    menus.firstNotNullOfOrNull { it.findDeleteMenuAction() }?.let { return it }

    val hasDeleteMenuItem = menus.any { it.containsDeleteMenuItem() }
    if (!hasDeleteMenuItem) {
        return null
    }

    val toolbarKey = model.findString("toolbarSurfaceKey") ?: comment?.toolbarSurfaceKey
    return toolbarKey?.let(toolbarEntities::get)
        ?.findString("deleteCommentParams")
        ?: toolbarKey?.let(toolbarEntities::get)
            ?.findElement("performCommentActionEndpoint")
            ?.findCommentAction()
}

internal fun JsonElement?.findDeleteCommentParams(): String? =
    findString("deleteCommentParams") ?: findDeleteMenuAction()

private fun JsonElement?.findDeleteMenuAction(): String? {
    val element = this ?: return null
    if (element.isJsonObject) {
        val obj = element.asJsonObject
        val serviceItem = obj.get("menuServiceItemRenderer")
        if (serviceItem?.isJsonObject == true) {
            val menuItem = serviceItem.asJsonObject
            val label = menuItem.get("text").findText()
            if (label.isDeleteMenuLabel()) {
                menuItem.get("serviceEndpoint")
                    .findElement("performCommentActionEndpoint")
                    ?.findCommentAction()
                    ?.let { return it }
            }
        }
        obj.entrySet().forEach { (_, value) ->
            value.findDeleteMenuAction()?.let { return it }
        }
    } else if (element.isJsonArray) {
        element.asJsonArray.forEach { value ->
            value.findDeleteMenuAction()?.let { return it }
        }
    }
    return null
}

private fun JsonElement?.containsDeleteMenuItem(): Boolean {
    val element = this ?: return false
    if (element.isJsonObject) {
        val obj = element.asJsonObject
        val serviceItem = obj.get("menuServiceItemRenderer")
        if (serviceItem?.isJsonObject == true &&
            serviceItem.asJsonObject.get("text").findText().isDeleteMenuLabel()) {
            return true
        }
        return obj.entrySet().any { (_, value) -> value.containsDeleteMenuItem() }
    }
    if (element.isJsonArray) {
        return element.asJsonArray.any { it.containsDeleteMenuItem() }
    }
    return false
}

private fun JsonElement?.findCommentAction(): String? {
    val element = this ?: return null
    if (element.isJsonObject) {
        val obj = element.asJsonObject
        obj.get("action")?.primitiveString()?.takeIf { it.isNotBlank() }?.let { return it }
        obj.get("actions")?.takeIf { it.isJsonArray }?.asJsonArray
            ?.firstOrNull()
            ?.primitiveString()
            ?.takeIf { it.isNotBlank() }
            ?.let { return it }
    }
    return null
}

private fun JsonElement?.findText(): String? {
    val element = this ?: return null
    if (element.isJsonPrimitive && element.asJsonPrimitive.isString) {
        return element.asString
    }
    if (element.isJsonObject) {
        val obj = element.asJsonObject
        obj.get("text")?.findText()?.let { return it }
        obj.get("simpleText")?.findText()?.let { return it }
        obj.get("runs")?.findText()?.let { return it }
    } else if (element.isJsonArray) {
        return element.asJsonArray.mapNotNull { it.findText() }.joinToString("").takeIf { it.isNotBlank() }
    }
    return null
}

private fun String?.isDeleteMenuLabel(): Boolean =
    this?.contains("delete", ignoreCase = true) == true ||
        this?.contains("remove", ignoreCase = true) == true

internal fun CommentItemWrapper.getAuthorPhotoUrl(): String? =
    getCommentItem()?.authorThumbnail?.getOptimalResThumbnailUrl()
        ?: (commentViewModel?.findElement("author") ?: commentViewModel)?.findAuthorPhotoUrl()

private fun JsonElement?.findAuthorPhotoUrl(): String? {
    val element = this ?: return null
    if (element.isJsonObject) {
        val obj = element.asJsonObject
        val photo = listOf("avatarThumbnailUrl", "authorThumbnail", "thumbnail", "avatar", "photo")
            .firstNotNullOfOrNull { key -> obj.get(key)?.findUrl() }
        if (photo != null) {
            return normalizeAvatarUrl(photo)
        }
        return listOf("author", "avatar", "thumbnails", "sources")
            .firstNotNullOfOrNull { key -> obj.get(key)?.findAuthorPhotoUrl() }
    }
    if (element.isJsonArray) {
        return element.asJsonArray.firstNotNullOfOrNull { it.findAuthorPhotoUrl() }
    }
    return null
}

private fun JsonElement?.findUrl(): String? {
    val element = this ?: return null
    if (element.isJsonPrimitive && element.asJsonPrimitive.isString) {
        return element.asString.takeIf { it.startsWith("http://") || it.startsWith("https://") || it.startsWith("//") }
    }
    if (element.isJsonObject) {
        element.asJsonObject.get("url")?.findUrl()?.let { return it }
        return element.asJsonObject.entrySet().firstNotNullOfOrNull { (_, value) -> value.findUrl() }
    }
    if (element.isJsonArray) {
        return element.asJsonArray.firstNotNullOfOrNull { it.findUrl() }
    }
    return null
}

private fun normalizeAvatarUrl(url: String): String =
    YouTubeHelper.avatarBlockFix(if (url.startsWith("//")) "https:$url" else url)

internal data class CommentReplyOptions(
    val params: String? = null,
    val action: String? = null
)

internal fun CommentsResult.getReplyParamsByCommentId(): Map<String, String> =
    getReplyOptionsByCommentId().mapNotNull { (commentId, options) ->
        options.params?.let { commentId to it }
    }.toMap()

internal fun CommentsResult.getReplyOptionsByCommentId(): Map<String, CommentReplyOptions> {
    val result = mutableMapOf<String, CommentReplyOptions>()
    val toolbarEntities = frameworkUpdates?.entityBatchUpdate?.mutations.orEmpty()
        .mapNotNull { mutation ->
            val key = mutation?.entityKey ?: return@mapNotNull null
            val payload = mutation.payload ?: return@mapNotNull null
            key to payload
        }.toMap()

    getComments().orEmpty().forEach { wrapper ->
        wrapper?.commentViewModel?.let { model ->
            val commentId = model.findString("commentId")
            val toolbarKey = model.findString("toolbarSurfaceKey")
            val params = model.findString("createReplyParams")
                ?: model.findString("createCommentReplyParams")
                ?: model.findString("replyParams")
                ?: toolbarKey?.let(toolbarEntities::get)?.findString("createReplyParams")
                ?: toolbarKey?.let(toolbarEntities::get)?.findString("createCommentReplyParams")
                ?: toolbarKey?.let(toolbarEntities::get)?.findString("replyParams")
            val action = toolbarKey?.let(toolbarEntities::get)
                ?.findElement("replyCommand")
                ?.findCommentReplyAction()
                ?: model.findElement("replyCommand")?.findCommentReplyAction()
            if (commentId != null && (params != null || action != null)) {
                result[commentId] = CommentReplyOptions(params, action?.toString())
            }
        }

        val comment = wrapper?.getCommentItem() ?: return@forEach
        val params = comment.getReplyParams(toolbarEntities)
        val action = comment.actionButtons?.commentActionButtonsRenderer?.replyButton
            ?.findCommentReplyAction()
        if (comment.commentId != null && (params != null || action != null)) {
            result[comment.commentId] = CommentReplyOptions(params, action?.toString())
        }
    }

    collectReplyOptions(onResponseReceivedEndpoints, toolbarEntities, result)
    return result
}

private fun CommentRenderer.getReplyParams(toolbarEntities: Map<String, JsonElement>): String? {
    val key = toolbarSurfaceKey
    val toolbarParams = key?.let(toolbarEntities::get)?.findString("createReplyParams")
        ?: key?.let(toolbarEntities::get)?.findString("createCommentReplyParams")
        ?: key?.let(toolbarEntities::get)?.findString("replyParams")
    val buttonParams = actionButtons?.commentActionButtonsRenderer?.replyButton?.findString("createReplyParams")
        ?: actionButtons?.commentActionButtonsRenderer?.replyButton?.findString("createCommentReplyParams")
        ?: actionButtons?.commentActionButtonsRenderer?.replyButton?.findString("replyParams")
    return buttonParams ?: toolbarParams
}

private fun collectReplyOptions(
    element: JsonElement?,
    toolbarEntities: Map<String, JsonElement>,
    output: MutableMap<String, CommentReplyOptions>
) {
    if (element == null || element.isJsonNull) return

    when {
        element.isJsonArray -> element.asJsonArray.forEach { collectReplyOptions(it, toolbarEntities, output) }
        element.isJsonObject -> {
            val obj = element.asJsonObject
            val commentId = obj.get("commentId")?.primitiveString()
            if (commentId != null) {
                val toolbarKey = obj.get("toolbarSurfaceKey")?.primitiveString()
                val params = obj.get("createReplyParams")?.primitiveString()
                    ?: obj.get("createCommentReplyParams")?.primitiveString()
                    ?: obj.get("replyParams")?.primitiveString()
                    ?: toolbarKey?.let(toolbarEntities::get)?.findString("createReplyParams")
                    ?: toolbarKey?.let(toolbarEntities::get)?.findString("createCommentReplyParams")
                    ?: toolbarKey?.let(toolbarEntities::get)?.findString("replyParams")
                    ?: obj.get("replyButton")?.findString("createReplyParams")
                    ?: obj.get("replyButton")?.findString("createCommentReplyParams")
                    ?: obj.get("replyButton")?.findString("replyParams")
                val action = toolbarKey?.let(toolbarEntities::get)?.findElement("replyCommand")
                    ?.findCommentReplyAction()
                    ?: obj.findElement("replyCommand")?.findCommentReplyAction()
                    ?: obj.get("replyButton")?.findCommentReplyAction()
                if (params != null || action != null) {
                    output[commentId] = CommentReplyOptions(params, action?.toString())
                }
            }
            obj.entrySet().forEach { (_, value) -> collectReplyOptions(value, toolbarEntities, output) }
        }
    }
}

private fun JsonElement?.findCommentReplyAction(): JsonElement? {
    if (this == null || isJsonNull) return null

    if (isJsonObject) {
        val obj = asJsonObject
        val actionEndpoint = obj.get("performCommentActionEndpoint")
        if (actionEndpoint?.isJsonObject == true) {
            val endpoint = actionEndpoint.asJsonObject
            endpoint.get("action")?.takeIf { !it.isJsonNull }?.let { return it }
            endpoint.get("actions")?.takeIf { it.isJsonArray }?.let { return it }
        }
        obj.entrySet().forEach { (_, value) ->
            value.findCommentReplyAction()?.let { return it }
        }
    } else if (isJsonArray) {
        asJsonArray.forEach { value ->
            value.findCommentReplyAction()?.let { return it }
        }
    }

    return null
}

private fun findContinuationToken(element: JsonElement?): String? {
    if (element == null || element.isJsonNull) return null

    if (element.isJsonArray) {
        element.asJsonArray.forEach { item ->
            findContinuationToken(item)?.let { return it }
        }
    } else if (element.isJsonObject) {
        val obj = element.asJsonObject
        val continuationItems = obj.get("continuationItems")
        if (continuationItems?.isJsonArray == true) {
            continuationItems.asJsonArray.lastOrNull()?.let { last ->
                last.findString("token")?.let { return it }
            }
        }
        obj.entrySet().forEach { (_, value) ->
            findContinuationToken(value)?.let { return it }
        }
    }

    return null
}

internal fun JsonElement?.findString(key: String): String? {
    val element = this ?: return null
    if (element.isJsonObject) {
        val obj = element.asJsonObject
        obj.get(key)?.primitiveString()?.let { return it }
        obj.entrySet().forEach { (_, value) ->
            value.findString(key)?.let { return it }
        }
    } else if (element.isJsonArray) {
        element.asJsonArray.forEach { value ->
            value.findString(key)?.let { return it }
        }
    }
    return null
}

private fun JsonElement?.findElement(key: String): JsonElement? {
    val element = this ?: return null
    if (element.isJsonObject) {
        val obj = element.asJsonObject
        obj.get(key)?.takeIf { !it.isJsonNull }?.let { return it }
        obj.entrySet().forEach { (_, value) ->
            value.findElement(key)?.let { return it }
        }
    } else if (element.isJsonArray) {
        element.asJsonArray.forEach { value ->
            value.findElement(key)?.let { return it }
        }
    }
    return null
}

private fun JsonElement.primitiveString(): String? =
    takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString

internal fun CommentRenderer.getContinuationKey() = detailViewEndpoint?.getContinuations()?.getContinuationToken()
internal fun CommentRenderer.getContinuationLabel() = repliesCount?.getAccessibilityLabel()
internal fun CommentRenderer.getLikeParams() = actionButtons?.commentActionButtonsRenderer?.likeButton?.toggleButtonRenderer?.getDefaultParams()
internal fun CommentRenderer.getUnLikeParams() = actionButtons?.commentActionButtonsRenderer?.likeButton?.toggleButtonRenderer?.getToggleParams()
internal fun CommentRenderer.getDislikeParams() = actionButtons?.commentActionButtonsRenderer?.dislikeButton?.toggleButtonRenderer?.getDefaultParams()
internal fun CommentRenderer.getUnDislikeParams() = actionButtons?.commentActionButtonsRenderer?.dislikeButton?.toggleButtonRenderer?.getToggleParams()