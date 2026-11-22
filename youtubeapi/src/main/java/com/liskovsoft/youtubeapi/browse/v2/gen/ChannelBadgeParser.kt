package com.liskovsoft.youtubeapi.browse.v2.gen

import com.google.gson.JsonElement
import java.util.Locale

internal fun JsonElement.getChannelBadgeType(): String? {
    val header = takeIf { it.isJsonObject }?.asJsonObject?.get("header")
        ?.takeIf { it.isJsonObject } ?: return null
    val badgeTypes = mutableSetOf<String>()
    collectChannelBadgeTypes(header, badgeTypes)
    return when {
        "music" in badgeTypes || "verified" in badgeTypes -> "verified"
        "gaming" in badgeTypes -> "gaming"
        else -> null
    }
}

private fun collectChannelBadgeTypes(node: JsonElement, badgeTypes: MutableSet<String>) {
    when {
        node.isJsonObject -> {
            val obj = node.asJsonObject
            parseMetadataBadge(obj.get("metadataBadgeRenderer"))?.let(badgeTypes::add)
            parseAccessibilityBadge(obj.get("accessibilityContext"))?.let(badgeTypes::add)
            parseClientResourceBadge(obj.get("clientResource"))?.let(badgeTypes::add)
            obj.entrySet().forEach { collectChannelBadgeTypes(it.value, badgeTypes) }
        }
        node.isJsonArray -> node.asJsonArray.forEach { collectChannelBadgeTypes(it, badgeTypes) }
    }
}

private fun parseMetadataBadge(element: JsonElement?): String? {
    if (element == null || !element.isJsonObject) {
        return null
    }
    val badge = element.asJsonObject
    val values = listOfNotNull(
        badge.get("style")?.takeIf { it.isJsonPrimitive }?.asString,
        badge.get("tooltip")?.takeIf { it.isJsonPrimitive }?.asString,
        badge.get("label")?.takeIf { it.isJsonPrimitive }?.asString,
        badge.get("icon")?.takeIf { it.isJsonObject }?.asJsonObject
            ?.get("iconType")?.takeIf { it.isJsonPrimitive }?.asString
    )
    return badgeTypeFrom(values)
}

private fun parseAccessibilityBadge(element: JsonElement?): String? {
    if (element == null || !element.isJsonObject) {
        return null
    }
    val label = element.asJsonObject.get("label")
        ?.takeIf { it.isJsonPrimitive }?.asString ?: return null
    return badgeTypeFrom(listOf(label))
}

private fun parseClientResourceBadge(element: JsonElement?): String? {
    if (element == null || !element.isJsonObject) {
        return null
    }
    val imageName = element.asJsonObject.get("imageName")
        ?.takeIf { it.isJsonPrimitive }?.asString ?: return null
    return badgeTypeFrom(listOf(imageName))
}

private fun badgeTypeFrom(values: List<String>): String? {
    val normalized = values.joinToString(" ").uppercase(Locale.ROOT)
    return when {
        normalized.contains("OFFICIAL ARTIST") || normalized.contains("AUDIO_BADGE") ||
                normalized.contains("VERIFIED_ARTIST") -> "verified"
        normalized.contains("VERIFIED") || normalized.contains("CHECK_CIRCLE") ||
                normalized.contains("RADIO_BUTTON_CHECKED") -> "verified"
        normalized.contains("GAMING") || normalized.contains("GAME") -> "gaming"
        else -> null
    }
}
