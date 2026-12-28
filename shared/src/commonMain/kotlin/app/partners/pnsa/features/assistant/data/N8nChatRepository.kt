package app.partners.pnsa.features.assistant.data

import app.partners.pnsa.core.data.KeyValueStore
import app.partners.pnsa.core.network.AppJson
import app.partners.pnsa.core.util.randomUuid
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer

@Serializable
data class AssistantMessage(
    val id: Long,
    val text: String,
    val fromUser: Boolean,
    val timeLabel: String,
)

class N8nChatRepository(
    private val store: KeyValueStore,
    private val gateway: N8nChatGateway = N8nChatClient(),
) {
    private var nextId: Long = 1L
    private val messages: MutableList<AssistantMessage> = mutableListOf()
    private var sessionId: String = ""
    private var draft: String = ""

    init {
        loadFromStore()
        if (sessionId.isBlank()) {
            sessionId = randomUuid()
            persistSession()
        }
        if (messages.isEmpty()) {
            seedWelcome()
        }
    }

    fun sessionId(): String = sessionId

    fun messages(): List<AssistantMessage> = messages.toList()

    fun draft(): String = draft

    fun saveDraft(value: String) {
        draft = value
        store.put(KEY_DRAFT, value.takeIf { it.isNotBlank() })
    }

    fun resetConversation() {
        sessionId = randomUuid()
        messages.clear()
        nextId = 1L
        draft = ""
        persistSession()
        store.put(KEY_DRAFT, null)
        seedWelcome()
    }

    fun appendUserMessage(text: String): List<AssistantMessage> {
        val clean = text.trim()
        if (clean.isBlank()) return messages()
        messages += newMessage(fromUser = true, text = clean)
        saveDraft("")
        persistMessages()
        return messages()
    }

    suspend fun requestReply(text: String): List<AssistantMessage> {
        val clean = text.trim()
        if (clean.isBlank()) return messages()
        val replies = gateway.sendMessage(sessionId, clean)
        replies.forEach { reply ->
            messages += newMessage(fromUser = false, text = reply)
        }
        persistMessages()
        return messages()
    }

    private fun seedWelcome() {
        messages += newMessage(fromUser = false, text = WELCOME)
        persistMessages()
    }

    private fun newMessage(fromUser: Boolean, text: String): AssistantMessage {
        val id = nextId++
        val minute = (id % 60).toInt().toString().padStart(2, '0')
        return AssistantMessage(
            id = id,
            text = text,
            fromUser = fromUser,
            timeLabel = "14:$minute",
        )
    }

    private fun loadFromStore() {
        sessionId = store.get(KEY_SESSION).orEmpty()
        draft = store.get(KEY_DRAFT).orEmpty()
        val raw = store.get(KEY_MESSAGES)
        if (raw.isNullOrBlank()) return
        runCatching {
            val decoded = AppJson.decodeFromString(ListSerializer(AssistantMessage.serializer()), raw)
            messages.clear()
            messages += decoded
            nextId = (messages.maxOfOrNull { it.id } ?: 0L) + 1L
        }
    }

    private fun persistSession() {
        store.put(KEY_SESSION, sessionId)
    }

    private fun persistMessages() {
        runCatching {
            store.put(
                KEY_MESSAGES,
                AppJson.encodeToString(ListSerializer(AssistantMessage.serializer()), messages.toList()),
            )
        }
    }

    companion object {
        const val BOT_NAME: String = "Elenge"
        const val WELCOME: String =
            "Hey, ici Elenge ! 😊 Comment je peux t’aider aujourd’hui ?"
        private const val KEY_SESSION = "n8n_chat_session_id"
        private const val KEY_MESSAGES = "n8n_chat_messages"
        private const val KEY_DRAFT = "n8n_chat_draft"
    }
}
