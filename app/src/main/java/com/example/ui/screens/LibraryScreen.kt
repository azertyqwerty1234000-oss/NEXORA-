package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkRemove
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CatalogItem
import com.example.data.model.FavoriteMedia
import com.example.data.model.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MediaPosterImage
import com.example.ui.components.MetadataPill
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.MauveGlow
import com.example.ui.theme.MauveSoft
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.SuccessEmerald
import com.example.ui.viewmodel.ContinueWatchingEntry

@Composable
fun LibraryScreen(
    favoritesState: UiState<List<FavoriteMedia>>,
    historyEntries: List<ContinueWatchingEntry>,
    findCatalogItem: (String) -> CatalogItem?,
    onOpenDetails: (String) -> Unit,
    onWatch: (String, String?) -> Unit,
    onToggleFavorite: (CatalogItem) -> Unit,
    onRemoveHistoryItem: (String) -> Unit,
    modifier: Modifier = Modifier,
    initialTab: Int = 0,
) {
    var selectedTab by rememberSaveable(initialTab) { mutableIntStateOf(initialTab) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding()
    ) {
        Text(
            text = "Ma bibliothèque",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
        )

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = ObsidianBlack,
            contentColor = MauveGlow,
            indicator = { tabPositions ->
                if (selectedTab < tabPositions.size) {
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = ElectricViolet,
                    )
                }
            },
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Favoris") },
                modifier = Modifier.testTag("tab_favorites")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Historique") },
                modifier = Modifier.testTag("tab_history")
            )
        }

        if (selectedTab == 0) {
            when (favoritesState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = ElectricViolet)
                    }
                }
                is UiState.Error -> {
                    Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                        EmptyStateCard(
                            icon = Icons.Rounded.Bookmarks,
                            title = "Chargement impossible",
                            subtitle = favoritesState.message,
                        )
                    }
                }
                is UiState.Success -> {
                    val favorites = favoritesState.data
                    if (favorites.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                            EmptyStateCard(
                                icon = Icons.Rounded.Bookmarks,
                                title = "Aucun favori pour l'instant",
                                subtitle = "Ajoutez des films ou séries depuis l'accueil ou une fiche détaillée pour les retrouver ici.",
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(favorites, key = { it.mediaId }) { fav ->
                                val item = findCatalogItem(fav.mediaId)
                                if (item != null) {
                                    FavoriteListCard(
                                        item = item,
                                        onOpenDetails = { onOpenDetails(item.id) },
                                        onWatch = { onWatch(item.id, item.episodes.firstOrNull()?.id) },
                                        onRemove = { onToggleFavorite(item) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (historyEntries.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                    EmptyStateCard(
                        icon = Icons.Rounded.History,
                        title = "Historique vide",
                        subtitle = "Lancez un film ou un épisode pour suivre votre progression et reprendre votre lecture à tout moment.",
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(historyEntries, key = { it.progress.mediaId }) { entry ->
                        HistoryListCard(
                            entry = entry,
                            onWatch = { onWatch(entry.item.id, entry.episode?.id) },
                            onOpenDetails = { onOpenDetails(entry.item.id) },
                            onRemove = { onRemoveHistoryItem(entry.progress.mediaId) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoriteListCard(
    item: CatalogItem,
    onOpenDetails: () -> Unit,
    onWatch: () -> Unit,
    onRemove: () -> Unit,
) {
    Surface(
        color = ObsidianSurfaceVariant,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ObsidianOutline.copy(alpha = 0.65f), MaterialTheme.shapes.medium)
            .clickable(onClick = onOpenDetails)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MediaPosterImage(
                posterUrl = item.posterUrl,
                fallbackRes = item.fallbackPosterRes,
                contentDescription = item.title,
                modifier = Modifier
                    .size(width = 68.dp, height = 98.dp)
                    .clip(RoundedCornerShape(10.dp)),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${item.genre.labelFr} • ${item.releaseYear} • ${item.durationMinutes} min",
                    style = MaterialTheme.typography.labelSmall,
                    color = MauveSoft,
                )
                Text(
                    text = item.licenseLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(
                onClick = onWatch,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ElectricViolet)
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = "Regarder", tint = Color.White)
            }
            IconButton(
                onClick = onRemove,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianElevated)
            ) {
                Icon(Icons.Rounded.BookmarkRemove, contentDescription = "Retirer des favoris", tint = MauveGlow)
            }
        }
    }
}

@Composable
private fun HistoryListCard(
    entry: ContinueWatchingEntry,
    onWatch: () -> Unit,
    onOpenDetails: () -> Unit,
    onRemove: () -> Unit,
) {
    val item = entry.item
    val subtitle = if (entry.episode != null) {
        "S0${entry.episode.seasonNumber}E0${entry.episode.episodeNumber} · ${entry.episode.title}"
    } else {
        "${item.genre.labelFr} • ${item.releaseYear}"
    }

    Surface(
        color = ObsidianSurfaceVariant,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ObsidianOutline.copy(alpha = 0.65f), MaterialTheme.shapes.medium)
            .clickable(onClick = onOpenDetails)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MediaPosterImage(
                    posterUrl = item.posterUrl,
                    fallbackRes = item.heroBackdropRes ?: item.fallbackPosterRes,
                    contentDescription = item.title,
                    modifier = Modifier
                        .size(width = 88.dp, height = 58.dp)
                        .clip(RoundedCornerShape(10.dp)),
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (entry.progress.completed) {
                        MetadataPill(text = "Terminé", accent = false)
                    } else {
                        Text(
                            text = "Position : ${formatTimestamp(entry.progress.positionMs)} / ${formatTimestamp(entry.progress.durationMs)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MauveGlow,
                        )
                    }
                }
                IconButton(
                    onClick = onWatch,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ElectricViolet)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Lire", tint = Color.White)
                }
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianElevated)
                ) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Supprimer de l'historique",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            LinearProgressIndicator(
                progress = { if (entry.progress.completed) 1f else entry.progress.progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp),
                color = if (entry.progress.completed) SuccessEmerald else ElectricViolet,
                trackColor = ObsidianOutline,
                strokeCap = StrokeCap.Round,
            )
        }
    }
}
