package app.partners.pnsa

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.partners.pnsa.core.di.AppGraph
import app.partners.pnsa.core.di.LocalAppGraph
import app.partners.pnsa.core.ui.components.KeepAlivePane
import app.partners.pnsa.core.ui.components.PnsaScaffold
import app.partners.pnsa.core.ui.components.TikTokBottomBar
import app.partners.pnsa.core.ui.navigation.AppDestination
import app.partners.pnsa.core.ui.navigation.AppNavigator
import app.partners.pnsa.core.ui.navigation.MainTab
import app.partners.pnsa.core.ui.navigation.SystemBackHandler
import app.partners.pnsa.core.location.rememberLocationGranted
import app.partners.pnsa.core.ui.navigation.ObserveAppLifecycle
import app.partners.pnsa.core.ui.navigation.exitApplication
import app.partners.pnsa.core.ui.theme.LocalEmbeddedChrome
import app.partners.pnsa.core.ui.theme.LocalTabActive
import app.partners.pnsa.core.ui.theme.PnsaInk
import app.partners.pnsa.core.ui.theme.PnsaTheme
import app.partners.pnsa.features.assistant.ui.AssistantChatFab
import app.partners.pnsa.features.assistant.ui.AssistantChatOverlay
import app.partners.pnsa.features.auth.ui.LegalScreen
import app.partners.pnsa.features.home.ui.AboutScreen
import app.partners.pnsa.features.home.ui.FavoritesScreen
import app.partners.pnsa.features.home.ui.HomeScreen
import app.partners.pnsa.features.content.ui.ContentDetailScreen
import app.partners.pnsa.features.content.ui.ContentListScreen
import app.partners.pnsa.features.forum.ui.AdviceChatScreen
import app.partners.pnsa.features.forum.ui.AdviceListScreen
import app.partners.pnsa.features.structure.ui.OrientationCreateScreen
import app.partners.pnsa.features.structure.ui.OrientationDetailScreen
import app.partners.pnsa.features.structure.ui.OrientationListScreen
import app.partners.pnsa.features.structure.ui.StructureChatScreen
import app.partners.pnsa.features.structure.ui.StructureConversationsScreen
import app.partners.pnsa.features.structure.ui.StructureDetailScreen
import app.partners.pnsa.features.structure.data.KinshasaCenters
import app.partners.pnsa.features.structure.ui.StructureListScreen
import app.partners.pnsa.features.structure.ui.prefetchStructurePhotos
import app.partners.pnsa.features.user.ui.HelpScreen
import kotlinx.coroutines.delay

@Composable
fun App() {
    val graph = remember { AppGraph() }
    PnsaTheme(darkTheme = false) {
        CompositionLocalProvider(LocalAppGraph provides graph) {
            PnsaRoot()
        }
    }
}

@Composable
private fun PnsaRoot() {
    val graph = LocalAppGraph.current
    val navigator = remember {
        var navRef: AppNavigator? = null
        AppNavigator(
            start = AppDestination.Home,
            onStateChanged = { navRef?.saveTo(graph.prefs) },
        ).also { nav ->
            navRef = nav
            if (graph.prefs.sessionRestorable) {
                nav.restoreFrom(graph.prefs)
            }
        }
    }
    val visited = remember { mutableStateListOf(navigator.tab) }
    var exitPending by remember { mutableStateOf(false) }
    var assistantOpen by rememberSaveable { mutableStateOf(false) }
    rememberLocationGranted()

    LaunchedEffect(Unit) {
        val urls = KinshasaCenters.all.mapNotNull { it.photoUrl }
        prefetchStructurePhotos(urls.take(18))
        prefetchStructurePhotos(urls.drop(18), ahead = false)
    }

    LaunchedEffect(navigator.tab, navigator.current) {
        if (navigator.tab !in visited) visited += navigator.tab
        exitPending = false
        navigator.saveTo(graph.prefs)
        when (navigator.current) {
            AppDestination.Profile, AppDestination.ProfileEdit, AppDestination.More -> navigator.navigateBack()
            else -> Unit
        }
    }

    LaunchedEffect(exitPending) {
        if (exitPending) {
            delay(2000L)
            exitPending = false
        }
    }

    fun persistSession() {
        navigator.saveTo(graph.prefs)
        graph.prefs.sessionRestorable = true
    }

    fun discardSession() {
        graph.prefs.clearNavigationSession()
        navigator.resetToHome()
    }

    fun handleBackPress() {
        if (assistantOpen) {
            assistantOpen = false
            exitPending = false
            return
        }
        val navigated = navigator.navigateBack()
        if (navigated) {
            exitPending = false
        } else if (exitPending) {
            discardSession()
            exitApplication()
        } else {
            exitPending = true
        }
    }

    ObserveAppLifecycle(
        onBackground = { persistSession() },
        onFinishing = { discardSession() },
    )

    SystemBackHandler(enabled = true) {
        handleBackPress()
    }

    val isChatConversation = when (navigator.current) {
        is AppDestination.StructureChat,
        is AppDestination.AdviceChat,
        -> true
        else -> false
    }

    CompositionLocalProvider(LocalEmbeddedChrome provides true) {
        Box(Modifier.fillMaxSize()) {
            PnsaScaffold(
                containerColor = Color.White,
                bottomBar = {
                    if (!isChatConversation && !assistantOpen) {
                        TikTokBottomBar(
                            selected = navigator.tab,
                            onSelect = { navigator.openTab(it) },
                        )
                    }
                },
                floatingActionButton = {
                    if (!isChatConversation && !assistantOpen) {
                        AssistantChatFab(onClick = { assistantOpen = true })
                    }
                },
            ) { padding ->
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .consumeWindowInsets(padding)
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .clipToBounds(),
                ) {
                    MainTab.entries.forEach { tab ->
                        if (tab in visited) {
                            KeepAlivePane(visible = navigator.tab == tab) {
                                CompositionLocalProvider(LocalTabActive provides (navigator.tab == tab)) {
                                    SignedInFlow(navigator, tab, onBack = { handleBackPress() })
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = exitPending,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 24.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = PnsaInk.copy(alpha = 0.90f),
                            shadowElevation = 4.dp,
                        ) {
                            Text(
                                text = "Appuie encore une fois sur retour pour quitter l’application",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            )
                        }
                    }
                }
            }
            AssistantChatOverlay(
                visible = assistantOpen,
                onClose = { assistantOpen = false },
            )
        }
    }
}

@Composable
private fun ExplorerTab(navigator: AppNavigator, onBack: () -> Unit) {
    val dest = navigator.currentFor(MainTab.Explorer)
    var lastDetailId by remember { mutableStateOf<Long?>(null) }
    if (dest is AppDestination.StructureDetail) lastDetailId = dest.id
    Box(Modifier.fillMaxSize()) {
        KeepAlivePane(visible = dest == AppDestination.Structures) {
            StructureListScreen(navigator)
        }
        lastDetailId?.let { detailId ->
            KeepAlivePane(visible = dest is AppDestination.StructureDetail) {
                StructureDetailScreen(detailId, navigator, onBack = onBack)
            }
        }
    }
}

@Composable
private fun SignedInFlow(navigator: AppNavigator, tab: MainTab, onBack: () -> Unit) {
    if (tab == MainTab.Explorer) {
        ExplorerTab(navigator, onBack)
        return
    }
    val dest = navigator.currentFor(tab)
    Box(Modifier.fillMaxSize()) {
        if (tab == MainTab.Home) {
            KeepAlivePane(visible = dest == AppDestination.Home) {
                HomeScreen(navigator)
            }
        }
        if (tab == MainTab.Favorites) {
            KeepAlivePane(visible = dest == AppDestination.Favorites) {
                FavoritesScreen(navigator)
            }
        }
        when (dest) {
            AppDestination.Home, AppDestination.Favorites -> Unit
            AppDestination.Structures -> StructureListScreen(navigator)
            is AppDestination.StructureDetail -> StructureDetailScreen(dest.id, navigator, onBack = onBack)
            AppDestination.Messages -> StructureConversationsScreen(navigator)
            is AppDestination.StructureChat -> StructureChatScreen(dest.structureId, onBack = onBack)
            AppDestination.Advice -> AdviceListScreen(navigator)
            is AppDestination.AdviceChat -> AdviceChatScreen(dest.id, onBack = onBack)
            AppDestination.Orientations -> OrientationListScreen(navigator)
            is AppDestination.OrientationDetail -> OrientationDetailScreen(dest.id, onBack = onBack)
            is AppDestination.OrientationCreate -> OrientationCreateScreen(dest.structureId, navigator, onBack = onBack)
            AppDestination.Learn -> ContentListScreen(navigator)
            is AppDestination.ContentDetail -> ContentDetailScreen(dest.id, onBack = onBack)
            AppDestination.Profile, AppDestination.ProfileEdit, AppDestination.More -> Unit
            AppDestination.Help, AppDestination.PublicHelp -> HelpScreen(onBack = onBack, navigator = navigator)
            AppDestination.About -> AboutScreen(onBack = onBack)
            AppDestination.PublicLegal -> LegalScreen(onBack = onBack)
            AppDestination.Welcome,
            AppDestination.Login,
            AppDestination.Register,
            -> Unit
        }
    }
}
