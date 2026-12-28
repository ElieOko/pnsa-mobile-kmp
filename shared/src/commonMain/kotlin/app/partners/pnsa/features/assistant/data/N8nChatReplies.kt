package app.partners.pnsa.features.assistant.data

import app.partners.pnsa.core.network.AppJson
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

object N8nChatReplies {
    fun extract(raw: String): List<String> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return emptyList()
        val element = runCatching { AppJson.parseToJsonElement(trimmed) }.getOrNull()
            ?: return listOfNotNull(trimmed.takeIf { it.isNotBlank() && !it.startsWith("<") })
        return extractFrom(element).map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    }

    private fun extractFrom(element: JsonElement): List<String> = when (element) {
        is JsonNull -> emptyList()
        is JsonPrimitive -> {
            val text = element.contentOrNull?.trim().orEmpty()
            if (text.isEmpty() || text == "null") {
                emptyList()
            } else {
                val nested = text.takeIf { it.startsWith("{") || it.startsWith("[") }
                    ?.let { runCatching { AppJson.parseToJsonElement(it) }.getOrNull() }
                if (nested != null && nested !is JsonPrimitive) {
                    extractFrom(nested).ifEmpty { listOf(text) }
                } else {
                    listOf(text)
                }
            }
        }
        is JsonArray -> element.flatMap { extractFrom(it) }
        is JsonObject -> {
            for (key in listOf("output", "text", "message", "content", "reply")) {
                val child = element[key] ?: continue
                val found = extractFrom(child)
                if (found.isNotEmpty()) return found
            }
            for (key in listOf("json", "data", "response", "result")) {
                val child = element[key] ?: continue
                val found = extractFrom(child)
                if (found.isNotEmpty()) return found
            }
            emptyList()
        }
    }
}
