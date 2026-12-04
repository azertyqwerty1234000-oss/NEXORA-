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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Hd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CatalogItem
import com.example.data.model.CatalogUniverse
import com.example.data.model.MediaEpisode
import com.example.data.model.WatchProgress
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DetailScreen(
    item: CatalogItem?,
    isFavorite: Boolean,
    progressByPlaybackId: Map<String, WatchProgress>,
    onBack: () -> Unit,
    onWatch: (mediaId: String, episodeId: String?) -> Unit,
    onToggleFavorite: (CatalogItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (item == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(ObsidianBlack),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Œuvre introuvable", style = MaterialTheme.typography.titleLarge)
                Button(onClick = onBack) { Text("Retour") }
            }
        }
        return
    }

    val seasons = item.seasonNumbers()
    val defaultSeason = seasons.firstOrNull() ?: 1
    var selectedSeason by rememberSaveable(item.id) { mutableIntStateOf(defaultSeason) }
    val activeSeason = if (seasons.contains(selectedSeason)) selectedSeason else defaultSeason
    val visibleEpisodes = if (seasons.isNotEmpty()) item.episodesForSeason(activeSeason) else item.episodes

    val defaultEpisodeId = item.episodes.firstOrNull()?.id
    val primaryProgress = progressByPlaybackId[item.primaryPlaybackId(defaultEpisodeId)]
    val canResume = primaryProgress != null && !primaryProgress.completed && primaryProgress.positionMs > 2000L

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .navigationBarsPadding(),
        contentPadding = PaddingValues(bottom = 32.dp),
    ) {
        item(key = "detail_hero") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
            ) {
                MediaPosterImage(
                    posterUrl = item.posterUrl,
                    fallbackRes = item.heroBackdropRes ?: item.fallbackPosterRes,
                    contentDescription = "Bannière de ${item.title}",
                    modifier = Modifier.fillMaxSize(),
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    ObsidianBlack.copy(alpha = 0.68f),
                                    Color.Transparent,
                                    ObsidianBlack,
                                )
                            )
                        )
                )

                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(16.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(ObsidianBlack.copy(alpha = 0.72f))
                        .testTag("detail_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Retour",
                        tint = Color.White,
                    )
                }
            }
        }

        item(key = "detail_info") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (item.universe == CatalogUniverse.ANIME || item.universe == CatalogUniverse.DRAMA) {
                        MetadataPill(text = item.universe.labelFr, accent = true)
                    } else {
                        MetadataPill(text = item.mediaType.labelFr, accent = true)
                    }
                    item.dramaOrigin?.let { MetadataPill(text = "${it.labelFr} • ${it.countryFr}", accent = true) }
                    MetadataPill(text = "${item.releaseYear}")
                    MetadataPill(text = item.genre.labelFr)
                    item.secondaryGenre?.let { MetadataPill(text = it.labelFr) }
                    MetadataPill(text = "${item.durationMinutes} min")
                    MetadataPill(text = item.language)
                    item.availableVersions.forEach { version ->
                        MetadataPill(text = version.labelFr)
                    }
                }

                // Technical & licensing capabilities
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (item.hasMultiQuality) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Rounded.Hd, contentDescription = null, tint = MauveGlow, modifier = Modifier.size(16.dp))
                            Text("Multi-qualité", style = MaterialTheme.typography.labelSmall, color = MauveSoft)
                        }
                    }
                    if (item.hasSubtitles) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Rounded.ClosedCaption, contentDescription = null, tint = MauveGlow, modifier = Modifier.size(16.dp))
                            Text("Sous-titres", style = MaterialTheme.typography.labelSmall, color = MauveSoft)
                        }
                    }
                }

                // Primary Watch / Resume + Favorite Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Button(
                        onClick = { onWatch(item.id, defaultEpisodeId) },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricViolet,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("detail_watch_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (canResume) "Reprendre à ${formatTimestamp(primaryProgress.positionMs)}" else "Regarder",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }

                    OutlinedButton(
                        onClick = { onToggleFavorite(item) },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = ObsidianElevated,
                            contentColor = if (isFavorite) MauveGlow else MaterialTheme.colorScheme.onBackground,
                        ),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isFavorite) MauveGlow else ObsidianOutline,
                        ),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("detail_favorite_button")
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = if (isFavorite) "Dans vos favoris" else "Ajouter aux favoris",
                        )
                    }
                }

                if (canResume) {
                    LinearProgressIndicator(
                        progress = { primaryProgress.progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp),
                        color = ElectricViolet,
                        trackColor = ObsidianOutline,
                        strokeCap = StrokeCap.Round,
                    )
                }

                Text(
                    text = item.description,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                // Verified Source & License Card
                Surface(
                    color = ObsidianSurfaceVariant,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ObsidianOutline.copy(alpha = 0.7f), MaterialTheme.shapes.medium)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = null,
                            tint = MauveGlow,
                            modifier = Modifier.size(22.dp),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = item.licenseLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Source vérifiée : ${item.sourceAttribution}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        if (item.episodes.isNotEmpty()) {
            item(key = "episodes_header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (seasons.size > 1) {
                                "Saisons & Épisodes (${item.episodes.size})"
                            } else {
                                "Épisodes (${item.episodes.size})"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        if (seasons.size > 1) {
                            Text(
                                text = "${seasons.size} saisons",
                                style = MaterialTheme.typography.labelMedium,
                                color = MauveSoft,
                            )
                        }
                    }

                    if (seasons.size > 1) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(seasons, key = { it }) { seasonNum ->
                                val selected = seasonNum == activeSeason
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedSeason = seasonNum },
                                    label = {
                                        Text(
                                            text = "Saison $seasonNum",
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
                                    modifier = Modifier.testTag("season_chip_$seasonNum"),
                                )
                            }
                        }
                    }
                }
            }

            items(visibleEpisodes, key = { it.id }) { episode ->
                EpisodeRowCard(
                    episode = episode,
                    progress = progressByPlaybackId[episode.id],
                    onPlayEpisode = { onWatch(item.id, episode.id) },
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun EpisodeRowCard(
    episode: MediaEpisode,
    progress: WatchProgress?,
    onPlayEpisode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = ObsidianSurfaceVariant,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, ObsidianOutline.copy(alpha = 0.65f), MaterialTheme.shapes.medium)
            .clickable(onClick = onPlayEpisode)
            .testTag("episode_row_${episode.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "S0${episode.seasonNumber} · Épisode ${episode.episodeNumber}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MauveGlow,
                    )
                    Text(
                        text = episode.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "${episode.durationMinutes} min",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(ElectricViolet),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Lire ${episode.title}",
                            tint = Color.White,
                        )
                    }
                }
            }

            Text(
                text = episode.synopsis,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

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
