package app.partners.pnsa

import app.partners.pnsa.core.data.FavoriteStructures
import app.partners.pnsa.core.data.KeyValueStore
import app.partners.pnsa.core.data.UiPreferences
import app.partners.pnsa.features.home.data.matchesFiltre
import app.partners.pnsa.core.ui.map.MapViewStyle
import app.partners.pnsa.core.ui.navigation.AppDestination
import app.partners.pnsa.core.ui.navigation.AppNavigator
import app.partners.pnsa.core.ui.navigation.MainTab
import app.partners.pnsa.core.ui.theme.bagdeColor
import app.partners.pnsa.core.ui.theme.wsColor
import app.partners.pnsa.features.forum.domain.models.Categorie
import app.partners.pnsa.features.forum.domain.models.Sujet
import app.partners.pnsa.features.user.domain.models.User
import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals

class MemoryStore : KeyValueStore {
    private val values = mutableMapOf<String, String>()
    override fun get(key: String): String? = values[key]
    override fun put(key: String, value: String?) {
        if (value == null) values.remove(key) else values[key] = value
    }
}

class UiPreferencesTest {
    @Test
    fun persistsNonSensitiveFilters() {
        val prefs = UiPreferences(MemoryStore())
        prefs.forumCategory = "Puberté"
        prefs.mapShowMap = false
        prefs.mapStyle = MapViewStyle.Satellite.name
        prefs.mapCity = "Gombe"
        prefs.mapQuery = "SSR"
        prefs.lastQuizId = 12
        prefs.lastQuizQuestionIndex = 3
        prefs.contentCategory = "Santé"
        prefs.contentQuery = "contraception"
        assertEquals("Puberté", prefs.forumCategory)
        assertEquals(false, prefs.mapShowMap)
        assertEquals("Satellite", prefs.mapStyle)
        assertEquals("Gombe", prefs.mapCity)
        assertEquals("SSR", prefs.mapQuery)
        assertEquals(12L, prefs.lastQuizId)
        assertEquals(3, prefs.lastQuizQuestionIndex)
        assertEquals("Santé", prefs.contentCategory)
        assertEquals("contraception", prefs.contentQuery)
    }

    @Test
    fun forumPostExposesHierarchy() {
        val sujet = Sujet(
            title = "Âge de la puberté",
            description = "Question",
            likes = "4",
            categorie = Categorie(libelle = "Puberté"),
            user = User(prenom = "Amina", nom = "K."),
            commentaires = emptyList(),
            commentairesCount = 7,
        )
        assertEquals("Puberté", sujet.categoryLabel)
        assertEquals("Amina K.", sujet.authorName)
        assertEquals(7, sujet.replyCount)
        assertEquals(4, sujet.likeCount)
    }

    @Test
    fun whatsappThemeColorsAndTabsAreConfigured() {
        assertEquals(Color.Green.copy(0.3f), wsColor)
        assertEquals(Color(0xFF1AB221), bagdeColor)
        val store = MemoryStore()
        val prefs = UiPreferences(store)
        val nav = AppNavigator(AppDestination.Home, onStateChanged = { })
        assertEquals(MainTab.Home, nav.tab)
        nav.push(AppDestination.Structures)
        assertEquals(MainTab.Explorer, nav.tab)
        nav.push(AppDestination.StructureDetail(12))
        assertEquals(AppDestination.StructureDetail(12), nav.current)
        nav.push(AppDestination.Profile)
        assertEquals(MainTab.Home, nav.tab)
        assertEquals(AppDestination.Profile, nav.current)
        nav.saveTo(prefs)

        val restored = AppNavigator(AppDestination.Home)
        restored.restoreFrom(prefs)
        assertEquals(MainTab.Home, restored.tab)
        assertEquals(AppDestination.Profile, restored.current)
        assertEquals(true, restored.navigateBack())
        assertEquals(AppDestination.Home, restored.current)
        assertEquals(false, restored.navigateBack())

        val live = AppNavigator(AppDestination.Home)
        live.openTab(MainTab.Explorer)
        live.push(AppDestination.StructureDetail(4))
        live.openTab(MainTab.Favorites)
        assertEquals(MainTab.Favorites, live.tab)
        assertEquals(true, live.navigateBack())
        assertEquals(MainTab.Explorer, live.tab)
        assertEquals(AppDestination.StructureDetail(4), live.current)
        assertEquals(true, live.navigateBack())
        assertEquals(AppDestination.Structures, live.current)
        assertEquals(true, live.navigateBack())
        assertEquals(MainTab.Home, live.tab)
        assertEquals(false, live.navigateBack())

        val aboutNav = AppNavigator(AppDestination.Home)
        aboutNav.push(AppDestination.About)
        assertEquals(MainTab.Home, aboutNav.tab)
        assertEquals(AppDestination.About, aboutNav.current)
        assertEquals("À propos", aboutNav.title())
        assertEquals(true, aboutNav.navigateBack())
        assertEquals(AppDestination.Home, aboutNav.current)
    }

    @Test
    fun sessionRestoreKeepsPageUntilCleanExit() {
        val prefs = UiPreferences(MemoryStore())
        val nav = AppNavigator(AppDestination.Home)
        nav.push(AppDestination.StructureDetail(9))
        nav.saveTo(prefs)
        prefs.sessionRestorable = true
        val restored = AppNavigator(AppDestination.Home)
        restored.restoreFrom(prefs)
        assertEquals(AppDestination.StructureDetail(9), restored.current)
        prefs.clearNavigationSession()
        assertEquals(false, prefs.sessionRestorable)
        assertEquals(null, prefs.navStacksJson)
        restored.resetToHome()
        assertEquals(AppDestination.Home, restored.current)
        assertEquals(MainTab.Home, restored.tab)
    }

    @Test
    fun chatMessagingDoesNotAutoReplyAndPersistsAcrossRestarts() {
        val store = MemoryStore()
        val repo = app.partners.pnsa.features.structure.data.StructureMessagingRepository(store)
        val center = app.partners.pnsa.features.structure.data.KinshasaCenters.all.first()
        val centerId = center.id!!
        val initialCount = repo.messagesFor(center).size
        repo.sendToStructure(center, "Bonjour, avez-vous un médecin ?")
        repo.saveDraft(centerId, "Brouillon test")
        val afterSend = repo.messagesFor(center)
        assertEquals(initialCount + 1, afterSend.size)
        assertEquals(false, afterSend.last().fromStructure)
        assertEquals("Bonjour, avez-vous un médecin ?", afterSend.last().text)

        val reloadedRepo = app.partners.pnsa.features.structure.data.StructureMessagingRepository(store)
        assertEquals(afterSend.size, reloadedRepo.messagesFor(center).size)
        assertEquals("Bonjour, avez-vous un médecin ?", reloadedRepo.messagesFor(center).last().text)
        assertEquals("Brouillon test", reloadedRepo.draftFor(centerId))

        val afterVoice = reloadedRepo.sendVoiceToStructure(center, durationSeconds = 9, audioPath = "/tmp/voice_test.m4a")
        val lastVoice = afterVoice.last()
        assertEquals(9, lastVoice.audioDurationSeconds)
        assertEquals("/tmp/voice_test.m4a", lastVoice.audioPath)
        assertEquals("00:09", app.partners.pnsa.core.audio.formatVoiceTimer(lastVoice.audioDurationSeconds ?: 0))
        val preview = reloadedRepo.previews(listOf(center), includeWithoutMessages = true).first()
        assertEquals("Message vocal (00:09)", preview.lastMessage)
    }

    @Test
    fun repereFiltersAndFavoritesMatchTheYouthCatalogue() {
        assertEquals(true, matchesFiltre("Préservatif masculin . Pilule COC", "Contraception"))
        assertEquals(true, matchesFiltre("Prise en charge IST/VIH", "IST et VIH/SIDA"))
        assertEquals(true, matchesFiltre("IEC / CCC", "Conseil"))
        assertEquals(true, matchesFiltre("Prise en charge VBG", "Violence"))
        assertEquals(false, matchesFiltre("Consultation prénatale (CPN)", "Violence"))
        assertEquals(true, matchesFiltre(null, "Tous"))

        val prefs = UiPreferences(MemoryStore())
        val favorites = FavoriteStructures(prefs)
        favorites.toggle(-1009L)
        favorites.toggle(-1018L)
        assertEquals(setOf(-1009L, -1018L), favorites.ids)
        favorites.toggle(-1009L)
        val reloaded = FavoriteStructures(prefs)
        assertEquals(setOf(-1018L), reloaded.ids)
    }
}
