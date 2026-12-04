package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.model.CatalogItem
import com.example.data.model.CatalogSection
import com.example.data.model.WatchProgress
import com.example.ui.components.CategoryCarouselRow
import com.example.ui.components.ContinueWatchingCard
import com.example.ui.components.MetadataPill
import com.example.ui.components.NexoraLogo
import com.example.ui.components.RubriqueTab
import com.example.ui.components.TopRubriqueBar
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.MauveGlow
import com.example.ui.theme.MauveSoft
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.viewmodel.ContinueWatchingEntry

@Composable
fun HomeScreen(
    featuredItem: CatalogItem?,
    continueWatching: List<ContinueWatchingEntry>,
    sections: List<Pair<CatalogSection, List<CatalogItem>>>,
    favoriteIds: Set<String>,
    progressByPlaybackId: Map<String, WatchProgress>,
    onOpenDetails: (String) -> Unit,
    onWatch: (mediaId: String, episodeId: String?) -> Unit,
    onToggleFavorite: (CatalogItem) -> Unit,
    onSelectRubrique: (RubriqueTab) -> Unit = {},
    onSeeAllSection: (CatalogSection) -> Unit = {},
    onSeeAllContinueWatching: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val beforeContinueSections = sections.filter { it.first != CatalogSection.DOCUMENTARY }
    val documentarySection = sections.firstOrNull { it.first == CatalogSection.DOCUMENTARY }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        // 1. Grande bannière À la une (avec barre de navigation rapide par rubrique)
        if (featuredItem != null) {
            item(key = "hero_banner") {
                val heroProgress = progressByPlaybackId[featuredItem.primaryPlaybackId()]
                FeaturedHeroBanner(
                    item = featuredItem,
                    isFavorite = favoriteIds.contains(featuredItem.id),
                    hasResume = heroProgress != null && !heroProgress.completed && heroProgress.positionMs > 2000L,
                    onWatchClick = { onWatch(featuredItem.id, featuredItem.episodes.firstOrNull()?.id) },
                    onDetailsClick = { onOpenDetails(featuredItem.id) },
                    onToggleFavorite = { onToggleFavorite(featuredItem) },
                    onSelectRubrique = onSelectRubrique,
                )
            }
        } else {
            item(key = "top_rubrique_bar") {
                TopRubriqueBar(
                    selectedTab = RubriqueTab.HOME,
                    onSelectTab = onSelectRubrique,
                    modifier = Modifier.statusBarsPadding(),
                )
            }
        }

        // 2. Films populaires -> 3. Séries populaires -> 4. NEXORA ANIME -> 5. NEXORA DRAMA -> 6. Nouveautés
        items(beforeContinueSections, key = { it.first.name }) { (section, items) ->
            CategoryCarouselRow(
                title = section.titleFr,
                items = items,
                favoriteIds = favoriteIds,
                onItemClick = { item -> onOpenDetails(item.id) },
                onToggleFavorite = onToggleFavorite,
                onSeeAllClick = { onSeeAllSection(section) },
            )
        }

        // 7. Continuer à regarder
        item(key = "continue_watching_section") {
            AnimatedVisibility(visible = true, enter = fadeIn()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Continuer à regarder",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        TextButton(
                            onClick = onSeeAllContinueWatching,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("see_all_continuer_a_regarder")
                        ) {
                            Text(
                                text = "Voir tout",
                                style = MaterialTheme.typography.labelLarge,
                                color = MauveGlow,
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Voir tout l'historique",
                                tint = MauveGlow,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    if (continueWatching.isNotEmpty()) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            items(continueWatching, key = { it.progress.mediaId }) { entry ->
                                ContinueWatchingCard(
                                    entry = entry,
                                    onResumeClick = {
                                        onWatch(entry.item.id, entry.episode?.id)
                                    },
                                    onOpenDetails = {
                                        onOpenDetails(entry.item.id)
                                    },
                                )
                            }
                        }
                    } else {
                        Surface(
                            color = ObsidianSurfaceVariant,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .border(1.dp, ObsidianOutline.copy(alpha = 0.6f), MaterialTheme.shapes.medium)
                                .clickable(onClick = onSeeAllContinueWatching)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.History,
                                    contentDescription = null,
                                    tint = MauveGlow,
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "Aucune lecture en cours",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "Lancez un film, un animé ou un drama pour reprendre ici à la seconde près.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 8. Documentaires
        if (documentarySection != null) {
            item(key = documentarySection.first.name) {
                CategoryCarouselRow(
                    title = documentarySection.first.titleFr,
                    items = documentarySection.second,
                    favoriteIds = favoriteIds,
                    onItemClick = { item -> onOpenDetails(item.id) },
                    onToggleFavorite = onToggleFavorite,
                    onSeeAllClick = { onSeeAllSection(documentarySection.first) },
                )
            }
        }
    }
}

@Composable
private fun FeaturedHeroBanner(
    item: CatalogItem,
    isFavorite: Boolean,
    hasResume: Boolean,
    onWatchClick: () -> Unit,
    onDetailsClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSelectRubrique: (RubriqueTab) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(520.dp)
    ) {
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(item.heroBackdropRes ?: item.fallbackPosterRes)
                .crossfade(true)
                .build(),
            contentDescription = "Film à la une : ${item.title}",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Cinematic top + bottom gradient scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ObsidianBlack.copy(alpha = 0.82f),
                            Color.Transparent,
                            ObsidianBlack.copy(alpha = 0.65f),
                            ObsidianBlack,
                        )
                    )
                )
        )

        // Top Bar Logo + Quick Rubrique Strip
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NexoraLogo(showSlogan = true)
                Surface(
                    color = ObsidianElevated.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.border(1.dp, MauveGlow.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = null,
                            tint = MauveGlow,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "Libre de droits",
                            style = MaterialTheme.typography.labelSmall,
                            color = MauveSoft,
                        )
                    }
                }
            }

            TopRubriqueBar(
                selectedTab = RubriqueTab.HOME,
                onSelectTab = onSelectRubrique,
            )
        }

        // Bottom Hero Info & CTAs
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MetadataPill(text = "À LA UNE", accent = true)
                MetadataPill(text = item.genre.labelFr)
                MetadataPill(text = "${item.releaseYear}")
                MetadataPill(text = "${item.durationMinutes} min")
            }

            Text(
                text = item.title,
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Text(
                text = item.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onWatchClick,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricViolet,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("hero_watch_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (hasResume) "Reprendre" else "Regarder",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                OutlinedButton(
                    onClick = onDetailsClick,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ObsidianElevated.copy(alpha = 0.72f),
                        contentColor = MaterialTheme.colorScheme.onBackground,
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.dp, ObsidianOutline),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("hero_details_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "Fiche", style = MaterialTheme.typography.labelLarge)
                }

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(ObsidianElevated.copy(alpha = 0.78f))
                        .border(1.dp, ObsidianOutline, RoundedCornerShape(14.dp))
                        .testTag("hero_favorite_button")
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = if (isFavorite) "Retirer des favoris" else "Ajouter aux favoris",
                        tint = if (isFavorite) MauveGlow else Color.White,
                    )
                }
            }
        }
    }
}
