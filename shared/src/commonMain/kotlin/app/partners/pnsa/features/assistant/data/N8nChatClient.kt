package app.partners.pnsa.features.assistant.data

import app.partners.pnsa.core.config.AppConfig
import app.partners.pnsa.core.network.ApiException
import app.partners.pnsa.core.network.AppJson
import app.partners.pnsa.core.network.platformHttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.Serializable

interface N8nChatGateway {
    suspend fun sendMessage(sessionId: String, chatInput: String): List<String>
}

@Serializable
data class N8nChatRequest(
    val action: String,
    val sessionId: String,
    val chatInput: String,
)

class N8nChatClient : N8nChatGateway {
    private val http = platformHttpClient {
        expectSuccess = false
        install(ContentNegotiation) {
            json(AppJson)
        }
        install(HttpTimeout) {
            requestTimeoutMillis = 90_000
            connectTimeoutMillis = 15_000
            socketTimeoutMillis = 90_000
        }
    }

    override suspend fun sendMessage(sessionId: String, chatInput: String): List<String> {
        val response = try {
            http.post(AppConfig.n8nChatWebhookUrl) {
                contentType(ContentType.Application.Json)
                header(HttpHeaders.Accept, "application/json")
                header("X-Instance-Id", AppConfig.n8nChatInstanceId)
                setBody(
                    N8nChatRequest(
                        action = "sendMessage",
                        sessionId = sessionId,
                        chatInput = chatInput,
                    ),
                )
            }
        } catch (_: Exception) {
            throw ApiException(
                statusCode = 0,
                message = "Connexion indisponible. Vérifie ton réseau puis réessaie.",
            )
        }
        val body = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw ApiException(
                statusCode = response.status.value,
                message = "Le chat est temporairement indisponible. Réessaie dans un instant.",
            )
        }
        val replies = N8nChatReplies.extract(body)
        if (replies.isEmpty()) {
            throw ApiException(
                statusCode = response.status.value,
                message = "Je n’ai pas pu lire la réponse. Réessaie dans un instant.",
            )
        }
        return replies
    }
}
