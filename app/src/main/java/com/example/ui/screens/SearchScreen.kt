package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CatalogItem
import com.example.data.model.MediaGenre
import com.example.data.model.MediaType
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MediaPosterImage
import com.example.ui.components.MetadataPill
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.MauveGlow
import com.example.ui.theme.MauveSoft
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.viewmodel.SearchFilterState

@Composable
fun SearchScreen(
    filterState: SearchFilterState,
    results: List<CatalogItem>,
    availableYears: List<Int>,
    favoriteIds: Set<String>,
    onQueryChange: (String) -> Unit,
    onSelectType: (MediaType?) -> Unit,
    onSelectGenre: (MediaGenre?) -> Unit,
    onSelectYear: (Int?) -> Unit,
    onClearFilters: () -> Unit,
    onOpenDetails: (String) -> Unit,
    onWatch: (String, String?) -> Unit,
    onToggleFavorite: (CatalogItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasActiveFilters = filterState.query.isNotBlank() ||
        filterState.selectedType != null ||
        filterState.selectedGenre != null ||
        filterState.selectedYear != null

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding()
    ) {
        // Header & Search Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Explorer le catalogue",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                if (hasActiveFilters) {
                    TextButton(
                        onClick = onClearFilters,
                        modifier = Modifier.testTag("clear_search_filters_button")
                    ) {
                        Text("Réinitialiser", color = MauveGlow)
                    }
                }
            }

            OutlinedTextField(
                value = filterState.query,
                onValueChange = onQueryChange,
                singleLine = true,
                placeholder = {
                    Text("Titre, genre ou mot-clé…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MauveGlow,
                    )
                },
                trailingIcon = {
                    if (filterState.query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Clear,
                                contentDescription = "Effacer la recherche",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = ObsidianSurfaceVariant,
                    unfocusedContainerColor = ObsidianSurfaceVariant,
                    focusedBorderColor = ElectricViolet,
                    unfocusedBorderColor = ObsidianOutline,
                    focusedTextColor = MaterialTheme.colorScheme.onBackground,
                    unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
                    cursorColor = MauveGlow,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_query_input")
            )
        }

        // Filters
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Type filter: All / Movies / Series
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    NexoraFilterChip(
                        label = "Tous",
                        selected = filterState.selectedType == null,
                        onClick = { onSelectType(null) },
                    )
                }
                items(MediaType.entries) { type ->
                    NexoraFilterChip(
                        label = if (type == MediaType.MOVIE) "Films" else "Séries",
                        selected = filterState.selectedType == type,
                        onClick = {
                            onSelectType(if (filterState.selectedType == type) null else type)
                        },
                    )
                }
                items(MediaGenre.entries) { genre ->
                    NexoraFilterChip(
                        label = genre.labelFr,
                        selected = filterState.selectedGenre == genre,
                        onClick = {
                            onSelectGenre(if (filterState.selectedGenre == genre) null else genre)
                        },
                    )
                }
            }

            // Year filter row
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    NexoraFilterChip(
                        label = "Toutes années",
                        selected = filterState.selectedYear == null,
                        onClick = { onSelectYear(null) },
                    )
                }
                items(availableYears) { year ->
                    NexoraFilterChip(
                        label = "$year",
                        selected = filterState.selectedYear == year,
                        onClick = {
                            onSelectYear(if (filterState.selectedYear == year) null else year)
                        },
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "${results.size} œuvre${if (results.size > 1) "s" else ""} disponible${if (results.size > 1) "s" else ""}",
            style = MaterialTheme.typography.labelMedium,
            color = MauveSoft,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
        )

        if (results.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                contentAlignment = Alignment.Center,
            ) {
                EmptyStateCard(
                    icon = Icons.Rounded.SearchOff,
                    title = "Aucun résultat trouvé",
                    subtitle = "Essayez un autre titre, genre ou réinitialisez les filtres de recherche.",
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(results, key = { it.id }) { item ->
                    SearchResultCard(
                        item = item,
                        isFavorite = favoriteIds.contains(item.id),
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
private fun NexoraFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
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
    )
}

@Composable
private fun SearchResultCard(
    item: CatalogItem,
    isFavorite: Boolean,
    onOpenDetails: () -> Unit,
    onWatch: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    Surface(
        color = ObsidianSurfaceVariant,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ObsidianOutline.copy(alpha = 0.65f), MaterialTheme.shapes.medium)
            .clickable(onClick = onOpenDetails)
            .testTag("search_result_${item.id}")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MediaPosterImage(
                posterUrl = item.posterUrl,
                fallbackRes = item.fallbackPosterRes,
                contentDescription = "Affiche de ${item.title}",
                modifier = Modifier
                    .size(width = 76.dp, height = 110.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .aspectRatio(2f / 3f),
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MetadataPill(text = item.mediaType.labelFr, accent = true)
                    MetadataPill(text = "${item.releaseYear}")
                }

                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    text = "${item.genre.labelFr} • ${item.durationMinutes} min • ${item.language}",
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
                verticalArrangement = Arrangement.spacedBy(6.dp),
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
    }
}
