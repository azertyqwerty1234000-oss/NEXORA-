package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Theaters
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AudioVersionTag
import com.example.data.model.CatalogItem
import com.example.data.model.CatalogSection
import com.example.data.model.DramaOrigin
import com.example.data.model.MediaGenre
import com.example.data.model.WatchProgress
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MediaPosterImage
import com.example.ui.components.MetadataPill
import com.example.ui.components.RubriqueTab
import com.example.ui.components.TopRubriqueBar
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.MauveGlow
import com.example.ui.theme.MauveSoft
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurfaceVariant

@Composable
fun NexoraAnimeScreen(
    animeItems: List<CatalogItem>,
    favoriteIds: Set<String>,
    progressByPlaybackId: Map<String, WatchProgress>,
    onSelectRubrique: (RubriqueTab) -> Unit,
    onOpenDetails: (String) -> Unit,
    onWatch: (mediaId: String, episodeId: String?) -> Unit,
    onToggleFavorite: (CatalogItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val animeCategories = remember {
        listOf(
            MediaGenre.ACTION,
            MediaGenre.ADVENTURE,
            MediaGenre.FANTASY,
            MediaGenre.ISEKAI,
            MediaGenre.ROMANCE,
            MediaGenre.THRILLER,
        )
    }
    var selectedGenre by rememberSaveable { mutableStateOf<MediaGenre?>(null) }
    var selectedVersion by rememberSaveable { mutableStateOf<AudioVersionTag?>(null) }

    val filteredItems = remember(animeItems, selectedGenre, selectedVersion) {
        animeItems.filter { item ->
            val genreOk = selectedGenre == null ||
                item.genre == selectedGenre ||
                item.secondaryGenre == selectedGenre
            val versionOk = when (selectedVersion) {
                null -> true
                AudioVersionTag.VO -> item.availableVersions.contains(AudioVersionTag.VO) ||
                    item.availableVersions.contains(AudioVersionTag.MUET) ||
                    item.availableVersions.contains(AudioVersionTag.VOST)
                else -> item.availableVersions.contains(selectedVersion)
            }
            genreOk && versionOk
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding()
    ) {
        TopRubriqueBar(
            selectedTab = RubriqueTab.ANIME,
            onSelectTab = onSelectRubrique,
            modifier = Modifier.padding(top = 6.dp),
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "anime_hero_card") {
                UniverseHeaderCard(
                    badge = "ESPACE DÉDIÉ",
                    title = "NEXORA ANIME",
                    subtitle = "Animation japonaise, sagas par saisons, fiches détaillées et versions VF / VOSTFR lorsqu'elles sont disponibles.",
                    icon = Icons.Rounded.AutoAwesome,
                )
            }

            item(key = "anime_genre_filters") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            UniverseFilterChip(
                                label = "Toutes catégories",
                                selected = selectedGenre == null,
                                onClick = { selectedGenre = null },
                                testTag = "anime_genre_all",
                            )
                        }
                        items(animeCategories, key = { it.name }) { genre ->
                            UniverseFilterChip(
                                label = genre.labelFr,
                                selected = selectedGenre == genre,
                                onClick = {
                                    selectedGenre = if (selectedGenre == genre) null else genre
                                },
                                testTag = "anime_genre_${genre.name.lowercase()}",
                            )
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            UniverseFilterChip(
                                label = "Toutes versions",
                                selected = selectedVersion == null,
                                onClick = { selectedVersion = null },
                                testTag = "anime_version_all",
                            )
                        }
                        item {
                            UniverseFilterChip(
                                label = "VF",
                                selected = selectedVersion == AudioVersionTag.VF,
                                onClick = {
                                    selectedVersion = if (selectedVersion == AudioVersionTag.VF) null else AudioVersionTag.VF
                                },
                                testTag = "anime_version_vf",
                            )
                        }
                        item {
                            UniverseFilterChip(
                                label = "VOSTFR",
                                selected = selectedVersion == AudioVersionTag.VOSTFR,
                                onClick = {
                                    selectedVersion = if (selectedVersion == AudioVersionTag.VOSTFR) null else AudioVersionTag.VOSTFR
                                },
                                testTag = "anime_version_vostfr",
                            )
                        }
                        item {
                            UniverseFilterChip(
                                label = "VO / Original",
                                selected = selectedVersion == AudioVersionTag.VO,
                                onClick = {
                                    selectedVersion = if (selectedVersion == AudioVersionTag.VO) null else AudioVersionTag.VO
                                },
                                testTag = "anime_version_vo",
                            )
                        }
                    }
                }
            }

            item(key = "anime_count") {
                Text(
                    text = "${filteredItems.size} animé${if (filteredItems.size > 1) "s" else ""} vérifié${if (filteredItems.size > 1) "s" else ""}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MauveSoft,
                )
            }

            if (filteredItems.isEmpty()) {
                item(key = "anime_empty") {
                    EmptyStateCard(
                        icon = Icons.Rounded.AutoAwesome,
                        title = "Aucun animé disponible pour ce filtre",
                        subtitle = "Aucune source autorisée et fonctionnelle ne correspond encore à ce filtre. Essayez une autre catégorie ou version.",
                    )
                }
            } else {
                items(filteredItems, key = { it.id }) { item ->
                    CatalogDetailListCard(
                        item = item,
                        isFavorite = favoriteIds.contains(item.id),
                        progress = progressByPlaybackId[item.primaryPlaybackId()],
                        onOpenDetails = { onOpenDetails(item.id) },
                        onWatch = { onWatch(item.id, item.episodes.firstOrNull()?.id) },
                        onToggleFavorite = { onToggleFavorite(item) },
                    )
                }
            }
        }
    }
}

@Composable
fun NexoraDramaScreen(
    dramaItems: List<CatalogItem>,
    favoriteIds: Set<String>,
    progressByPlaybackId: Map<String, WatchProgress>,
    onSelectRubrique: (RubriqueTab) -> Unit,
    onOpenDetails: (String) -> Unit,
    onWatch: (mediaId: String, episodeId: String?) -> Unit,
    onToggleFavorite: (CatalogItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dramaGenres = remember {
        listOf(
            MediaGenre.ROMANCE,
            MediaGenre.ACTION,
            MediaGenre.HISTORICAL,
            MediaGenre.FANTASY,
            MediaGenre.THRILLER,
        )
    }
    var selectedOrigin by rememberSaveable { mutableStateOf<DramaOrigin?>(null) }
    var selectedGenre by rememberSaveable { mutableStateOf<MediaGenre?>(null) }

    val filteredItems = remember(dramaItems, selectedOrigin, selectedGenre) {
        dramaItems.filter { item ->
            val originOk = selectedOrigin == null || item.dramaOrigin == selectedOrigin
            val genreOk = selectedGenre == null ||
                item.genre == selectedGenre ||
                item.secondaryGenre == selectedGenre
            originOk && genreOk
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding()
    ) {
        TopRubriqueBar(
            selectedTab = RubriqueTab.DRAMA,
            onSelectTab = onSelectRubrique,
            modifier = Modifier.padding(top = 6.dp),
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "drama_hero_card") {
                UniverseHeaderCard(
                    badge = "CINÉMA ASIATIQUE",
                    title = "NEXORA DRAMA",
                    subtitle = "K-Dramas coréens, C-Dramas chinois et J-Dramas japonais organisés par origines, genres, saisons et épisodes.",
                    icon = Icons.Rounded.Theaters,
                )
            }

            item(key = "drama_filters") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            UniverseFilterChip(
                                label = "Tous pays",
                                selected = selectedOrigin == null,
                                onClick = { selectedOrigin = null },
                                testTag = "drama_origin_all",
                            )
                        }
                        items(DramaOrigin.entries, key = { it.name }) { origin ->
                            UniverseFilterChip(
                                label = "${origin.labelFr} (${origin.countryFr})",
                                selected = selectedOrigin == origin,
                                onClick = {
                                    selectedOrigin = if (selectedOrigin == origin) null else origin
                                },
                                testTag = "drama_origin_${origin.name.lowercase()}",
                            )
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            UniverseFilterChip(
                                label = "Tous genres",
                                selected = selectedGenre == null,
                                onClick = { selectedGenre = null },
                                testTag = "drama_genre_all",
                            )
                        }
                        items(dramaGenres, key = { it.name }) { genre ->
                            UniverseFilterChip(
                                label = genre.labelFr,
                                selected = selectedGenre == genre,
                                onClick = {
                                    selectedGenre = if (selectedGenre == genre) null else genre
                                },
                                testTag = "drama_genre_${genre.name.lowercase()}",
                            )
                        }
                    }
                }
            }

            item(key = "drama_count") {
                Text(
                    text = "${filteredItems.size} drama${if (filteredItems.size > 1) "s" else ""} disponible${if (filteredItems.size > 1) "s" else ""}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MauveSoft,
                )
            }

            if (filteredItems.isEmpty()) {
                item(key = "drama_empty") {
                    EmptyStateCard(
                        icon = Icons.Rounded.Theaters,
                        title = "Aucun drama disponible pour ce filtre",
                        subtitle = "Aucune source autorisée ne correspond encore à cette sélection. Essayez un autre pays ou genre.",
                    )
                }
            } else {
                items(filteredItems, key = { it.id }) { item ->
                    CatalogDetailListCard(
                        item = item,
                        isFavorite = favoriteIds.contains(item.id),
                        progress = progressByPlaybackId[item.primaryPlaybackId()],
                        onOpenDetails = { onOpenDetails(item.id) },
                        onWatch = { onWatch(item.id, item.episodes.firstOrNull()?.id) },
                        onToggleFavorite = { onToggleFavorite(item) },
                    )
                }
            }
        }
    }
}

@Composable
fun CatalogCollectionScreen(
    title: String,
    subtitle: String,
    items: List<CatalogItem>,
    favoriteIds: Set<String>,
    progressByPlaybackId: Map<String, WatchProgress>,
    selectedRubrique: RubriqueTab? = null,
    onSelectRubrique: (RubriqueTab) -> Unit = {},
    onBack: (() -> Unit)? = null,
    onOpenDetails: (String) -> Unit,
    onWatch: (mediaId: String, episodeId: String?) -> Unit,
    onToggleFavorite: (CatalogItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val availableGenres = remember(items) {
        items.flatMap { listOfNotNull(it.genre, it.secondaryGenre) }.distinct()
    }
    var selectedGenre by rememberSaveable(title) { mutableStateOf<MediaGenre?>(null) }

    val filteredItems = remember(items, selectedGenre) {
        if (selectedGenre == null) items
        else items.filter { it.genre == selectedGenre || it.secondaryGenre == selectedGenre }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding()
    ) {
        if (selectedRubrique != null) {
            TopRubriqueBar(
                selectedTab = selectedRubrique,
                onSelectTab = onSelectRubrique,
                modifier = Modifier.padding(top = 6.dp),
            )
        } else if (onBack != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Retour",
                        tint = Color.White,
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "collection_header") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (selectedRubrique != null || onBack == null) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (availableGenres.size > 1) {
                item(key = "collection_genres") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            UniverseFilterChip(
                                label = "Tous",
                                selected = selectedGenre == null,
                                onClick = { selectedGenre = null },
                            )
                        }
                        items(availableGenres, key = { it.name }) { genre ->
                            UniverseFilterChip(
                                label = genre.labelFr,
                                selected = selectedGenre == genre,
                                onClick = {
                                    selectedGenre = if (selectedGenre == genre) null else genre
                                },
                            )
                        }
                    }
                }
            }

            item(key = "collection_count") {
                Text(
                    text = "${filteredItems.size} œuvre${if (filteredItems.size > 1) "s" else ""} disponible${if (filteredItems.size > 1) "s" else ""}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MauveSoft,
                )
            }

            if (filteredItems.isEmpty()) {
                item(key = "collection_empty") {
                    EmptyStateCard(
                        icon = Icons.Rounded.Movie,
                        title = "Aucun titre disponible",
                        subtitle = "Essayez un autre filtre pour explorer le catalogue.",
                    )
                }
            } else {
                items(filteredItems, key = { it.id }) { item ->
                    CatalogDetailListCard(
                        item = item,
                        isFavorite = favoriteIds.contains(item.id),
                        progress = progressByPlaybackId[item.primaryPlaybackId()],
                        onOpenDetails = { onOpenDetails(item.id) },
                        onWatch = { onWatch(item.id, item.episodes.firstOrNull()?.id) },
                        onToggleFavorite = { onToggleFavorite(item) },
                    )
                }
            }
        }
    }
}

@Composable
fun ExploreHubScreen(
    onOpenRubrique: (RubriqueTab) -> Unit,
    onOpenSection: (CatalogSection) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenLibrary: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "hub_header") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Rubriques NEXORA",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Accédez directement aux univers Films, Séries, Anime, Drama et Documentaires.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item(key = "hub_films") {
            ExploreHubCard(
                icon = Icons.Rounded.Movie,
                title = "Films",
                subtitle = "Longs métrages, classiques libres de droits et cinéma indépendant",
                accent = true,
                onClick = { onOpenRubrique(RubriqueTab.FILMS) },
                testTag = "hub_films_card",
            )
        }
        item(key = "hub_series") {
            ExploreHubCard(
                icon = Icons.Rounded.Tv,
                title = "Séries",
                subtitle = "Séries anthologiques et feuilletons organisés par saisons et épisodes",
                accent = true,
                onClick = { onOpenRubrique(RubriqueTab.SERIES) },
                testTag = "hub_series_card",
            )
        }
        item(key = "hub_anime") {
            ExploreHubCard(
                icon = Icons.Rounded.AutoAwesome,
                title = "NEXORA ANIME",
                subtitle = "Animation japonaise, action, aventure, fantasy, romance et VO",
                accent = true,
                onClick = { onOpenRubrique(RubriqueTab.ANIME) },
                testTag = "hub_anime_card",
            )
        }
        item(key = "hub_drama") {
            ExploreHubCard(
                icon = Icons.Rounded.Theaters,
                title = "NEXORA DRAMA",
                subtitle = "K-Dramas coréens, C-Dramas chinois et J-Dramas japonais",
                accent = true,
                onClick = { onOpenRubrique(RubriqueTab.DRAMA) },
                testTag = "hub_drama_card",
            )
        }
        item(key = "hub_new") {
            ExploreHubCard(
                icon = Icons.Rounded.NewReleases,
                title = "Nouveautés",
                subtitle = "Derniers ajouts vérifiés du catalogue ouvert",
                accent = false,
                onClick = { onOpenSection(CatalogSection.NEW_RELEASES) },
                testTag = "hub_new_card",
            )
        }
        item(key = "hub_docs") {
            ExploreHubCard(
                icon = Icons.Rounded.Public,
                title = "Documentaires",
                subtitle = "Archives scientifiques, spatiales et flux de référence",
                accent = false,
                onClick = { onOpenSection(CatalogSection.DOCUMENTARY) },
                testTag = "hub_docs_card",
            )
        }
        item(key = "hub_search") {
            ExploreHubCard(
                icon = Icons.Rounded.Search,
                title = "Recherche avancée",
                subtitle = "Filtrer par titre, genre, année, film ou série",
                accent = false,
                onClick = onOpenSearch,
                testTag = "hub_search_card",
            )
        }
        item(key = "hub_library") {
            ExploreHubCard(
                icon = Icons.Rounded.Bookmarks,
                title = "Ma liste & Historique",
                subtitle = "Retrouvez vos favoris et reprenez vos lectures en cours",
                accent = false,
                onClick = onOpenLibrary,
                testTag = "hub_library_card",
            )
        }
    }
}

@Composable
private fun UniverseHeaderCard(
    badge: String,
    title: String,
    subtitle: String,
    icon: ImageVector,
) {
    Surface(
        color = ObsidianSurfaceVariant,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MauveGlow.copy(alpha = 0.45f), MaterialTheme.shapes.large)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            ElectricViolet.copy(alpha = 0.24f),
                            ObsidianSurfaceVariant,
                        )
                    )
                )
                .padding(18.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(ElectricViolet.copy(alpha = 0.28f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = MauveGlow, modifier = Modifier.size(26.dp))
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MauveGlow,
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun UniverseFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String? = null,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = ObsidianSurfaceVariant,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            selectedContainerColor = ElectricViolet,
            selectedLabelColor = Color.White,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = ObsidianOutline,
            selectedBorderColor = MauveGlow,
        ),
        modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CatalogDetailListCard(
    item: CatalogItem,
    isFavorite: Boolean,
    progress: WatchProgress?,
    onOpenDetails: () -> Unit,
    onWatch: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    val seasons = item.seasonNumbers()
    Surface(
        color = ObsidianSurfaceVariant,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ObsidianOutline.copy(alpha = 0.65f), MaterialTheme.shapes.medium)
            .clickable(onClick = onOpenDetails)
            .testTag("universe_card_${item.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MediaPosterImage(
                    posterUrl = item.posterUrl,
                    fallbackRes = item.fallbackPosterRes,
                    contentDescription = "Affiche de ${item.title}",
                    modifier = Modifier
                        .size(width = 80.dp, height = 114.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .aspectRatio(2f / 3f),
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        item.dramaOrigin?.let {
                            MetadataPill(text = it.labelFr, accent = true)
                        } ?: MetadataPill(
                            text = if (item.episodes.isNotEmpty()) "${seasons.size}S · ${item.episodes.size} ép." else item.mediaType.labelFr,
                            accent = true,
                        )
                        MetadataPill(text = "${item.releaseYear}")
                        item.availableVersions.firstOrNull()?.let { version ->
                            MetadataPill(text = version.labelFr)
                        }
                    }

                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Text(
                        text = buildString {
                            append(item.genre.labelFr)
                            item.secondaryGenre?.let { append(" · ${it.labelFr}") }
                            append(" • ${item.durationMinutes} min")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MauveSoft,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Text(
                        text = item.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    IconButton(
                        onClick = onWatch,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ElectricViolet)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Regarder ${item.title}",
                            tint = Color.White,
                        )
                    }
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ObsidianElevated)
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = if (isFavorite) "Retirer des favoris" else "Ajouter aux favoris",
                            tint = if (isFavorite) MauveGlow else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (progress != null && progress.positionMs > 2000L) {
                LinearProgressIndicator(
                    progress = { if (progress.completed) 1f else progress.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp),
                    color = ElectricViolet,
                    trackColor = ObsidianOutline,
                    strokeCap = StrokeCap.Round,
                )
            }
        }
    }
}

@Composable
private fun ExploreHubCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        color = ObsidianSurfaceVariant,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (accent) MauveGlow.copy(alpha = 0.45f) else ObsidianOutline.copy(alpha = 0.65f),
                MaterialTheme.shapes.medium,
            )
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (accent) ElectricViolet.copy(alpha = 0.24f) else ObsidianElevated),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (accent) MauveGlow else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MauveGlow,
            )
        }
    }
}
