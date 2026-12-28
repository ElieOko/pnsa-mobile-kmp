package app.partners.pnsa.core.di

import androidx.compose.runtime.staticCompositionLocalOf
import app.partners.pnsa.core.data.CatalogCache
import app.partners.pnsa.core.data.FavoriteStructures
import app.partners.pnsa.core.data.ScreenStore
import app.partners.pnsa.core.data.UiPreferences
import app.partners.pnsa.features.home.data.RepereSearch
import app.partners.pnsa.core.data.createKeyValueStore
import app.partners.pnsa.core.location.DirectionsClient
import app.partners.pnsa.core.network.ApiClient
import app.partners.pnsa.core.session.SessionRepository
import app.partners.pnsa.features.auth.data.AuthRepository
import app.partners.pnsa.features.content.data.CatalogRepository
import app.partners.pnsa.features.forum.data.CommunityRepository
import app.partners.pnsa.features.quiz.data.QuizAttemptRepository
import app.partners.pnsa.features.assistant.data.N8nChatRepository
import app.partners.pnsa.features.structure.data.OrientationRepository
import app.partners.pnsa.features.structure.data.StructureMessagingRepository
import app.partners.pnsa.features.user.data.ProfileRepository

class AppGraph {
    private val store = createKeyValueStore()
    val session: SessionRepository = SessionRepository(store)
    val prefs: UiPreferences = UiPreferences(store)
    val favorites: FavoriteStructures = FavoriteStructures(prefs)
    val search: RepereSearch = RepereSearch(prefs)
    val cache: CatalogCache = CatalogCache()
    val screens: ScreenStore = ScreenStore(store)
    val api: ApiClient = ApiClient(session)
    val auth: AuthRepository = AuthRepository(api, session)
    val catalog: CatalogRepository = CatalogRepository(api, cache, session)
    val quizAttempts: QuizAttemptRepository = QuizAttemptRepository(api)
    val orientations: OrientationRepository = OrientationRepository(api)
    val messaging: StructureMessagingRepository = StructureMessagingRepository(store)
    val assistant: N8nChatRepository = N8nChatRepository(store)
    val community: CommunityRepository = CommunityRepository(api)
    val profile: ProfileRepository = ProfileRepository(api, session)
    val directions: DirectionsClient = DirectionsClient()
}

val LocalAppGraph = staticCompositionLocalOf<AppGraph> {
    error("AppGraph n’est pas fourni")
}
