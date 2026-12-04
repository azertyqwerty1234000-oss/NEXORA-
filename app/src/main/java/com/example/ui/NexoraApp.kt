package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Theaters
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Theaters
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.R
import com.example.auth.AuthScreen
import com.example.auth.SecureSessionStore
import com.example.auth.SessionValidationResult
import com.example.auth.expireSession
import com.example.auth.signOut
import com.example.auth.validateFirebaseSession
import com.example.data.catalog.OpenCinemaCatalogProvider
import com.example.data.firebase.NexoraUserRepository
import com.example.data.model.CatalogSection
import com.example.data.model.CatalogUniverse
import com.example.data.model.StreamingQuality
import com.example.data.model.UiState
import com.example.ui.components.RubriqueTab
import com.example.ui.navigation.AnimeRoute
import com.example.ui.navigation.CollectionRoute
import com.example.ui.navigation.DetailRoute
import com.example.ui.navigation.DramaRoute
import com.example.ui.navigation.ExploreHubRoute
import com.example.ui.navigation.FilmsRoute
import com.example.ui.navigation.HomeRoute
import com.example.ui.navigation.LibraryRoute
import com.example.ui.navigation.PlayerRoute
import com.example.ui.navigation.ProfileRoute
import com.example.ui.navigation.SearchRoute
import com.example.ui.navigation.SeriesRoute
import com.example.ui.screens.CatalogCollectionScreen
import com.example.ui.screens.DetailScreen
import com.example.ui.screens.ExploreHubScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NexoraAnimeScreen
import com.example.ui.screens.NexoraDramaScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.MauveGlow
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianSurface
import com.example.ui.viewmodel.NexoraViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private data class TopDestination(
    val route: Any,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

@Composable
fun NexoraApp() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val sessionStore = remember(context) { SecureSessionStore(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var sessionExpiredNotice by remember { mutableStateOf<String?>(null) }

    suspend fun verifyActiveSession(activeUser: FirebaseUser) {
        if (sessionStore.readSessionAsync()?.explicitSignOut == true) {
            signOut(
                credentialManager = credentialManager,
                sessionStore = sessionStore,
                scope = coroutineScope,
                onSignOutComplete = { currentUser = null },
            )
            return
        }
        when (val validation = validateFirebaseSession(activeUser, sessionStore)) {
            is SessionValidationResult.Valid -> Unit
            is SessionValidationResult.Expired -> {
                expireSession(credentialManager, sessionStore)
                sessionExpiredNotice = validation.reason
                currentUser = null
            }
        }
    }

    DisposableEffect(Unit) {
        val authStateListener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        val idTokenListener = FirebaseAuth.IdTokenListener { auth ->
            val firebaseUser = auth.currentUser
            currentUser = firebaseUser
            if (firebaseUser != null) {
                coroutineScope.launch {
                    if (!sessionStore.isSessionExpiredAsync() &&
                        sessionStore.readSessionAsync()?.explicitSignOut != true
                    ) {
                        sessionStore.recordAuthenticatedSessionAsync(firebaseUser.uid)
                    }
                }
            }
        }
        Firebase.auth.addAuthStateListener(authStateListener)
        Firebase.auth.addIdTokenListener(idTokenListener)
        onDispose {
            Firebase.auth.removeAuthStateListener(authStateListener)
            Firebase.auth.removeIdTokenListener(idTokenListener)
        }
    }

    LaunchedEffect(currentUser?.uid) {
        val activeUser = currentUser ?: return@LaunchedEffect
        verifyActiveSession(activeUser)
    }

    DisposableEffect(lifecycleOwner, currentUser?.uid) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val activeUser = Firebase.auth.currentUser ?: return@LifecycleEventObserver
                coroutineScope.launch {
                    verifyActiveSession(activeUser)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = {
                sessionExpiredNotice = null
                currentUser = Firebase.auth.currentUser
            },
            sessionStore = sessionStore,
            initialNoticeMessage = sessionExpiredNotice,
            onNoticeConsumed = { sessionExpiredNotice = null },
        )
    } else {
        key(user.uid) {
            AuthenticatedNexoraShell(
                user = user,
                sessionStore = sessionStore,
                onUserSignedOut = {
                    sessionExpiredNotice = null
                    currentUser = null
                },
            )
        }
    }
}

@Composable
private fun AuthenticatedNexoraShell(
    user: FirebaseUser,
    sessionStore: SecureSessionStore,
    onUserSignedOut: () -> Unit,
) {
    val uid = user.uid
    val vm: NexoraViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                NexoraViewModel(
                    repository = NexoraUserRepository(db),
                    catalogProvider = OpenCinemaCatalogProvider(),
                    currentUserId = uid,
                    initialDisplayName = user.displayName ?: "Cinéphile Nexora",
                    initialEmail = user.email,
                    initialPhotoUrl = user.photoUrl?.toString(),
                )
            }
        }
    )

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(vm) {
        vm.toastMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val favoritesState by vm.favoritesState.collectAsStateWithLifecycle()
    val favoriteIds by vm.favoriteIds.collectAsStateWithLifecycle()
    val continueWatching by vm.continueWatching.collectAsStateWithLifecycle()
    val historyEntries by vm.watchHistoryEntries.collectAsStateWithLifecycle()
    val progressByPlaybackId by vm.progressByPlaybackId.collectAsStateWithLifecycle()
    val searchFilter by vm.searchFilter.collectAsStateWithLifecycle()
    val searchResults by vm.searchResults.collectAsStateWithLifecycle()

    val compactDestinations = remember {
        listOf(
            TopDestination(HomeRoute, "Accueil", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
            TopDestination(ExploreHubRoute, "Rubriques", Icons.Rounded.Explore, Icons.Outlined.Explore, "nav_explore"),
            TopDestination(SearchRoute, "Recherche", Icons.Rounded.Search, Icons.Outlined.Search, "nav_search"),
            TopDestination(LibraryRoute(), "Ma liste", Icons.Rounded.Bookmarks, Icons.Outlined.Bookmarks, "nav_library"),
            TopDestination(ProfileRoute, "Profil", Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile"),
        )
    }

    val railDestinations = remember {
        listOf(
            TopDestination(HomeRoute, "Accueil", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
            TopDestination(FilmsRoute, "Films", Icons.Rounded.Movie, Icons.Outlined.Movie, "nav_films"),
            TopDestination(SeriesRoute, "Séries", Icons.Rounded.Tv, Icons.Outlined.Tv, "nav_series"),
            TopDestination(AnimeRoute, "Anime", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_anime"),
            TopDestination(DramaRoute, "Drama", Icons.Rounded.Theaters, Icons.Outlined.Theaters, "nav_drama"),
            TopDestination(SearchRoute, "Recherche", Icons.Rounded.Search, Icons.Outlined.Search, "nav_search"),
            TopDestination(LibraryRoute(), "Ma liste", Icons.Rounded.Bookmarks, Icons.Outlined.Bookmarks, "nav_library"),
            TopDestination(ProfileRoute, "Profil", Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile"),
        )
    }

    val navigateToRubrique: (RubriqueTab) -> Unit = { tab ->
        val target: Any = when (tab) {
            RubriqueTab.HOME -> HomeRoute
            RubriqueTab.FILMS -> FilmsRoute
            RubriqueTab.SERIES -> SeriesRoute
            RubriqueTab.ANIME -> AnimeRoute
            RubriqueTab.DRAMA -> DramaRoute
        }
        navController.navigate(target) {
            popUpTo(HomeRoute) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val navigateToSection: (CatalogSection) -> Unit = { section ->
        when (section) {
            CatalogSection.POPULAR_MOVIES -> navigateToRubrique(RubriqueTab.FILMS)
            CatalogSection.POPULAR_SERIES -> navigateToRubrique(RubriqueTab.SERIES)
            CatalogSection.NEXORA_ANIME -> navigateToRubrique(RubriqueTab.ANIME)
            CatalogSection.NEXORA_DRAMA -> navigateToRubrique(RubriqueTab.DRAMA)
            else -> navController.navigate(CollectionRoute(section.name)) {
                launchSingleTop = true
            }
        }
    }

    val showChrome = currentDest == null ||
        currentDest.hasRoute<HomeRoute>() ||
        currentDest.hasRoute<FilmsRoute>() ||
        currentDest.hasRoute<SeriesRoute>() ||
        currentDest.hasRoute<AnimeRoute>() ||
        currentDest.hasRoute<DramaRoute>() ||
        currentDest.hasRoute<ExploreHubRoute>() ||
        currentDest.hasRoute<CollectionRoute>() ||
        currentDest.hasRoute<SearchRoute>() ||
        currentDest.hasRoute<LibraryRoute>() ||
        currentDest.hasRoute<ProfileRoute>()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianBlack,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = if (!showChrome) Modifier else Modifier.navigationBarsPadding()
                )
            },
            bottomBar = {
                if (showChrome && !useRail) {
                    NavigationBar(
                        containerColor = ObsidianSurface,
                        contentColor = Color.White,
                    ) {
                        compactDestinations.forEach { dest ->
                            val selected = when (dest.route) {
                                is HomeRoute -> currentDest?.hasRoute<HomeRoute>() == true
                                is ExploreHubRoute -> currentDest?.hasRoute<ExploreHubRoute>() == true ||
                                    currentDest?.hasRoute<FilmsRoute>() == true ||
                                    currentDest?.hasRoute<SeriesRoute>() == true ||
                                    currentDest?.hasRoute<AnimeRoute>() == true ||
                                    currentDest?.hasRoute<DramaRoute>() == true ||
                                    currentDest?.hasRoute<CollectionRoute>() == true
                                is SearchRoute -> currentDest?.hasRoute<SearchRoute>() == true
                                is LibraryRoute -> currentDest?.hasRoute<LibraryRoute>() == true
                                is ProfileRoute -> currentDest?.hasRoute<ProfileRoute>() == true
                                else -> false
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(dest.route) {
                                        popUpTo(HomeRoute) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label,
                                    )
                                },
                                label = { Text(dest.label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Color.White,
                                    selectedTextColor = MauveGlow,
                                    indicatorColor = ElectricViolet,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showChrome && useRail) {
                    NavigationRail(
                        containerColor = ObsidianSurface,
                        contentColor = Color.White,
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                    ) {
                        railDestinations.forEach { dest ->
                            val selected = when (dest.route) {
                                is HomeRoute -> currentDest?.hasRoute<HomeRoute>() == true
                                is FilmsRoute -> currentDest?.hasRoute<FilmsRoute>() == true
                                is SeriesRoute -> currentDest?.hasRoute<SeriesRoute>() == true
                                is AnimeRoute -> currentDest?.hasRoute<AnimeRoute>() == true
                                is DramaRoute -> currentDest?.hasRoute<DramaRoute>() == true
                                is SearchRoute -> currentDest?.hasRoute<SearchRoute>() == true
                                is LibraryRoute -> currentDest?.hasRoute<LibraryRoute>() == true
                                is ProfileRoute -> currentDest?.hasRoute<ProfileRoute>() == true
                                else -> false
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(dest.route) {
                                        popUpTo(HomeRoute) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label,
                                    )
                                },
                                label = { Text(dest.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = Color.White,
                                    selectedTextColor = MauveGlow,
                                    indicatorColor = ElectricViolet,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = HomeRoute,
                    ) {
                        composable<HomeRoute> {
                            HomeScreen(
                                featuredItem = vm.featuredItem,
                                continueWatching = continueWatching,
                                sections = vm.sections,
                                favoriteIds = favoriteIds,
                                progressByPlaybackId = progressByPlaybackId,
                                onOpenDetails = { mediaId -> navController.navigate(DetailRoute(mediaId)) },
                                onWatch = { mediaId, episodeId -> navController.navigate(PlayerRoute(mediaId, episodeId)) },
                                onToggleFavorite = vm::toggleFavorite,
                                onSelectRubrique = navigateToRubrique,
                                onSeeAllSection = navigateToSection,
                                onSeeAllContinueWatching = {
                                    navController.navigate(LibraryRoute(initialTab = 1)) {
                                        popUpTo(HomeRoute) { saveState = true }
                                        launchSingleTop = true
                                    }
                                },
                            )
                        }

                        composable<FilmsRoute> {
                            CatalogCollectionScreen(
                                title = "Films",
                                subtitle = "Longs métrages, courts métrages primés et classiques du domaine public",
                                items = vm.itemsForUniverse(CatalogUniverse.FILMS),
                                favoriteIds = favoriteIds,
                                progressByPlaybackId = progressByPlaybackId,
                                selectedRubrique = RubriqueTab.FILMS,
                                onSelectRubrique = navigateToRubrique,
                                onOpenDetails = { mediaId -> navController.navigate(DetailRoute(mediaId)) },
                                onWatch = { mediaId, episodeId -> navController.navigate(PlayerRoute(mediaId, episodeId)) },
                                onToggleFavorite = vm::toggleFavorite,
                            )
                        }

                        composable<SeriesRoute> {
                            CatalogCollectionScreen(
                                title = "Séries",
                                subtitle = "Séries anthologiques et sagas organisées par saisons et épisodes",
                                items = vm.itemsForUniverse(CatalogUniverse.SERIES),
                                favoriteIds = favoriteIds,
                                progressByPlaybackId = progressByPlaybackId,
                                selectedRubrique = RubriqueTab.SERIES,
                                onSelectRubrique = navigateToRubrique,
                                onOpenDetails = { mediaId -> navController.navigate(DetailRoute(mediaId)) },
                                onWatch = { mediaId, episodeId -> navController.navigate(PlayerRoute(mediaId, episodeId)) },
                                onToggleFavorite = vm::toggleFavorite,
                            )
                        }

                        composable<AnimeRoute> {
                            NexoraAnimeScreen(
                                animeItems = vm.itemsForUniverse(CatalogUniverse.ANIME),
                                favoriteIds = favoriteIds,
                                progressByPlaybackId = progressByPlaybackId,
                                onSelectRubrique = navigateToRubrique,
                                onOpenDetails = { mediaId -> navController.navigate(DetailRoute(mediaId)) },
                                onWatch = { mediaId, episodeId -> navController.navigate(PlayerRoute(mediaId, episodeId)) },
                                onToggleFavorite = vm::toggleFavorite,
                            )
                        }

                        composable<DramaRoute> {
                            NexoraDramaScreen(
                                dramaItems = vm.itemsForUniverse(CatalogUniverse.DRAMA),
                                favoriteIds = favoriteIds,
                                progressByPlaybackId = progressByPlaybackId,
                                onSelectRubrique = navigateToRubrique,
                                onOpenDetails = { mediaId -> navController.navigate(DetailRoute(mediaId)) },
                                onWatch = { mediaId, episodeId -> navController.navigate(PlayerRoute(mediaId, episodeId)) },
                                onToggleFavorite = vm::toggleFavorite,
                            )
                        }

                        composable<ExploreHubRoute> {
                            ExploreHubScreen(
                                onOpenRubrique = navigateToRubrique,
                                onOpenSection = navigateToSection,
                                onOpenSearch = {
                                    navController.navigate(SearchRoute) {
                                        popUpTo(HomeRoute) { saveState = true }
                                        launchSingleTop = true
                                    }
                                },
                                onOpenLibrary = {
                                    navController.navigate(LibraryRoute()) {
                                        popUpTo(HomeRoute) { saveState = true }
                                        launchSingleTop = true
                                    }
                                },
                            )
                        }

                        composable<CollectionRoute> { entry ->
                            val route = entry.toRoute<CollectionRoute>()
                            val section = CatalogSection.entries.firstOrNull { it.name == route.sectionName }
                                ?: CatalogSection.NEW_RELEASES
                            CatalogCollectionScreen(
                                title = section.titleFr,
                                subtitle = "Sélection vérifiée disponible en lecture immédiate",
                                items = vm.itemsForSection(section),
                                favoriteIds = favoriteIds,
                                progressByPlaybackId = progressByPlaybackId,
                                onBack = { navController.popBackStack() },
                                onOpenDetails = { mediaId -> navController.navigate(DetailRoute(mediaId)) },
                                onWatch = { mediaId, episodeId -> navController.navigate(PlayerRoute(mediaId, episodeId)) },
                                onToggleFavorite = vm::toggleFavorite,
                            )
                        }

                        composable<SearchRoute> {
                            SearchScreen(
                                filterState = searchFilter,
                                results = searchResults,
                                availableYears = vm.availableYears,
                                favoriteIds = favoriteIds,
                                onQueryChange = vm::updateSearchQuery,
                                onSelectType = vm::selectTypeFilter,
                                onSelectGenre = vm::selectGenreFilter,
                                onSelectYear = vm::selectYearFilter,
                                onClearFilters = vm::clearSearchFilters,
                                onOpenDetails = { mediaId -> navController.navigate(DetailRoute(mediaId)) },
                                onWatch = { mediaId, episodeId -> navController.navigate(PlayerRoute(mediaId, episodeId)) },
                                onToggleFavorite = vm::toggleFavorite,
                            )
                        }

                        composable<LibraryRoute> { entry ->
                            val route = entry.toRoute<LibraryRoute>()
                            LibraryScreen(
                                favoritesState = favoritesState,
                                historyEntries = historyEntries,
                                findCatalogItem = vm::findCatalogItem,
                                onOpenDetails = { mediaId -> navController.navigate(DetailRoute(mediaId)) },
                                onWatch = { mediaId, episodeId -> navController.navigate(PlayerRoute(mediaId, episodeId)) },
                                onToggleFavorite = vm::toggleFavorite,
                                onRemoveHistoryItem = vm::removeHistoryItem,
                                initialTab = route.initialTab,
                            )
                        }

                        composable<ProfileRoute> {
                            ProfileScreen(
                                profileState = profileState,
                                providerName = vm.providerName,
                                favoritesCount = favoriteIds.size,
                                historyCount = historyEntries.size,
                                onUpdatePreferences = vm::updatePreferences,
                                onSignedOut = onUserSignedOut,
                                sessionStore = sessionStore,
                            )
                        }

                        composable<DetailRoute> { entry ->
                            val route = entry.toRoute<DetailRoute>()
                            val item = vm.findCatalogItem(route.mediaId)
                            DetailScreen(
                                item = item,
                                isFavorite = favoriteIds.contains(route.mediaId),
                                progressByPlaybackId = progressByPlaybackId,
                                onBack = { navController.popBackStack() },
                                onWatch = { mediaId, episodeId -> navController.navigate(PlayerRoute(mediaId, episodeId)) },
                                onToggleFavorite = vm::toggleFavorite,
                            )
                        }

                        composable<PlayerRoute> { entry ->
                            val route = entry.toRoute<PlayerRoute>()
                            val item = vm.findCatalogItem(route.mediaId)
                            val playbackId = item?.primaryPlaybackId(route.episodeId) ?: route.mediaId
                            val saved = progressByPlaybackId[playbackId]
                            val initialPos = if (saved != null && !saved.completed) saved.positionMs else 0L
                            val profile = (profileState as? UiState.Success)?.data
                            val prefQuality = StreamingQuality.fromWire(profile?.preferredQuality)
                            val subtitlesDef = profile?.subtitlesDefault ?: true
                            val dataSaver = profile?.dataSaverMode ?: false

                            PlayerScreen(
                                item = item,
                                episodeId = route.episodeId,
                                initialPositionMs = initialPos,
                                preferredQuality = prefQuality,
                                subtitlesDefault = subtitlesDef,
                                dataSaverMode = dataSaver,
                                onSaveProgress = vm::saveWatchProgress,
                                onBack = { navController.popBackStack() },
                            )
                        }
                    }
                }
            }
        }
    }
}
