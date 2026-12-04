package com.example.data.model

import androidx.annotation.DrawableRes

enum class MediaType(val wireValue: String, val labelFr: String) {
    MOVIE("movie", "Film"),
    SERIES("series", "Série"),
}

enum class MediaGenre(val labelFr: String) {
    ACTION("Action"),
    ADVENTURE("Aventure"),
    FANTASY("Fantastique"),
    ISEKAI("Isekai"),
    ROMANCE("Romance"),
    SCIFI("Science-Fiction"),
    THRILLER("Thriller"),
    HISTORICAL("Historique"),
    ANIMATION("Animation"),
    DOCUMENTARY("Documentaire"),
}

enum class CatalogUniverse(val labelFr: String, val subtitleFr: String) {
    FILMS("Films", "Longs métrages et classiques du cinéma"),
    SERIES("Séries", "Séries multi-saisons et feuilletons"),
    ANIME("NEXORA ANIME", "Animation japonaise et œuvres cultes"),
    DRAMA("NEXORA DRAMA", "K-Dramas, C-Dramas et J-Dramas"),
}

enum class DramaOrigin(val labelFr: String, val countryFr: String) {
    K_DRAMA("K-Drama", "Corée"),
    C_DRAMA("C-Drama", "Chine"),
    J_DRAMA("J-Drama", "Japon"),
}

enum class AudioVersionTag(val labelFr: String) {
    VF("VF"),
    VOSTFR("VOSTFR"),
    VO("VO"),
    VOST("VOST"),
    MUET("Muet"),
}

enum class CatalogSection(val titleFr: String) {
    POPULAR_MOVIES("Films populaires"),
    POPULAR_SERIES("Séries populaires"),
    NEXORA_ANIME("NEXORA ANIME"),
    NEXORA_DRAMA("NEXORA DRAMA"),
    NEW_RELEASES("Nouveautés"),
    DOCUMENTARY("Documentaires"),
    ACTION("Action & Aventure"),
    SCIFI("Science-Fiction"),
    ROMANCE("Romance"),
    ANIMATION("Animation"),
}

data class MediaEpisode(
    val id: String,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val title: String,
    val synopsis: String,
    val durationMinutes: Int,
    val streamUrl: String,
    val hasMultiQuality: Boolean = false,
    val hasSubtitles: Boolean = false,
)

data class CatalogItem(
    val id: String,
    val title: String,
    val description: String,
    val releaseYear: Int,
    val genre: MediaGenre,
    val secondaryGenre: MediaGenre? = null,
    val durationMinutes: Int,
    val language: String,
    val mediaType: MediaType,
    val streamUrl: String,
    val posterUrl: String?,
    @DrawableRes val fallbackPosterRes: Int,
    @DrawableRes val heroBackdropRes: Int? = null,
    val licenseLabel: String,
    val sourceAttribution: String,
    val hasMultiQuality: Boolean = false,
    val hasSubtitles: Boolean = false,
    val isFeatured: Boolean = false,
    val isPopular: Boolean = false,
    val isNewRelease: Boolean = false,
    val episodes: List<MediaEpisode> = emptyList(),
    val universe: CatalogUniverse = if (mediaType == MediaType.SERIES) CatalogUniverse.SERIES else CatalogUniverse.FILMS,
    val dramaOrigin: DramaOrigin? = null,
    val availableVersions: List<AudioVersionTag> = listOf(AudioVersionTag.VO),
) {
    fun primaryPlaybackId(episodeId: String? = null): String =
        episodeId ?: episodes.firstOrNull()?.id ?: id

    fun resolveStreamUrl(episodeId: String? = null): String =
        if (episodeId != null) {
            episodes.firstOrNull { it.id == episodeId }?.streamUrl ?: streamUrl
        } else {
            episodes.firstOrNull()?.streamUrl ?: streamUrl
        }

    fun resolveEpisode(episodeId: String? = null): MediaEpisode? =
        if (episodeId != null) episodes.firstOrNull { it.id == episodeId }
        else episodes.firstOrNull()

    fun seasonNumbers(): List<Int> =
        episodes.map { it.seasonNumber }.distinct().sorted()

    fun episodesForSeason(seasonNumber: Int): List<MediaEpisode> =
        episodes.filter { it.seasonNumber == seasonNumber }.sortedBy { it.episodeNumber }
}
