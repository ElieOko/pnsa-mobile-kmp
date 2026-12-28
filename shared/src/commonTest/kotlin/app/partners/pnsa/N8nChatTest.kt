package app.partners.pnsa

import app.partners.pnsa.core.config.AppConfig
import app.partners.pnsa.core.util.currentTimeLabel
import app.partners.pnsa.features.assistant.data.N8nChatGateway
import app.partners.pnsa.features.assistant.data.N8nChatReplies
import app.partners.pnsa.features.assistant.data.N8nChatRepository
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

private class FakeN8nChatGateway(
    var replies: List<String> = listOf("Réponse test"),
) : N8nChatGateway {
    val sent = mutableListOf<Pair<String, String>>()
    var failWith: Exception? = null

    override suspend fun sendMessage(sessionId: String, chatInput: String): List<String> {
        sent += sessionId to chatInput
        failWith?.let { throw it }
        return replies
    }
}

class N8nChatTest {

    @Test
    fun webhookUrlPointsToProvidedChatTrigger() {
        assertEquals(
            "https://n8n.srv911679.hstgr.cloud/webhook/8d03c685-8f6f-4359-8ff9-26dd0e6ffd62/chat",
            AppConfig.n8nChatWebhookUrl,
        )
    }

    @Test
    fun extractsOutputTextFromN8nPayloads() {
        assertEquals(
            listOf("Hey, ici Elenge !"),
            N8nChatReplies.extract("""{"output":"Hey, ici Elenge !"}"""),
        )
        assertEquals(
            listOf("Bonjour"),
            N8nChatReplies.extract("""{"text":"Bonjour"}"""),
        )
        assertEquals(
            listOf("Salut"),
            N8nChatReplies.extract("""[{"output":"Salut"}]"""),
        )
        assertEquals(
            listOf("Nested"),
            N8nChatReplies.extract("""{"json":{"output":"Nested"}}"""),
        )
        assertEquals(
            listOf("Objet message"),
            N8nChatReplies.extract("""{"message":{"type":"text","text":"Objet message"}}"""),
        )
        assertEquals(emptyList(), N8nChatReplies.extract(""))
        assertEquals(emptyList(), N8nChatReplies.extract("{}"))
    }

    @Test
    fun repositorySeedsWelcomePersistsAndTalksToWebhook() = runBlocking {
        val store = MemoryStore()
        val gateway = FakeN8nChatGateway()
        val repo = N8nChatRepository(store, gateway)
        assertEquals(1, repo.messages().size)
        assertEquals(N8nChatRepository.WELCOME, repo.messages().first().text)
        assertEquals(false, repo.messages().first().fromUser)
        assertTrue(repo.sessionId().isNotBlank())

        repo.saveDraft("Brouillon")
        repo.appendUserMessage("Où trouver un centre SSR ?")
        val afterReply = repo.requestReply("Où trouver un centre SSR ?")
        assertEquals(3, afterReply.size)
        assertEquals(true, afterReply[1].fromUser)
        assertEquals("Où trouver un centre SSR ?", afterReply[1].text)
        assertEquals("Réponse test", afterReply.last().text)
        assertEquals(false, afterReply.last().fromUser)
        assertEquals("Où trouver un centre SSR ?", gateway.sent.single().second)
        assertEquals(repo.sessionId(), gateway.sent.single().first)
        assertEquals("", repo.draft())

        val reloaded = N8nChatRepository(store, FakeN8nChatGateway())
        assertEquals(repo.sessionId(), reloaded.sessionId())
        assertEquals(3, reloaded.messages().size)
        assertEquals("Réponse test", reloaded.messages().last().text)

        val previousSession = repo.sessionId()
        repo.resetConversation()
        assertNotEquals(previousSession, repo.sessionId())
        assertEquals(1, repo.messages().size)
        assertEquals(N8nChatRepository.WELCOME, repo.messages().single().text)
    }

    @Test
    fun chatMessagesUseTheCurrentLocalClock() {
        val label = currentTimeLabel()
        assertTrue(label.matches(Regex("""\d{2}:\d{2}""")))
        val store = MemoryStore()
        val repo = N8nChatRepository(store, FakeN8nChatGateway())
        repo.appendUserMessage("Première")
        repo.appendUserMessage("Deuxième")
        val times = repo.messages().takeLast(2).map { it.timeLabel }
        assertTrue(times.all { it.matches(Regex("""\d{2}:\d{2}""")) })
        assertEquals(times[0], times[1])
    }
}
