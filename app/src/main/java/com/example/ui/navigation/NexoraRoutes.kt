package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute

@Serializable
data object FilmsRoute

@Serializable
data object SeriesRoute

@Serializable
data object AnimeRoute

@Serializable
data object DramaRoute

@Serializable
data object ExploreHubRoute

@Serializable
data class CollectionRoute(val sectionName: String)

@Serializable
data object SearchRoute

@Serializable
data class LibraryRoute(val initialTab: Int = 0)

@Serializable
data object ProfileRoute

@Serializable
data class DetailRoute(val mediaId: String)

@Serializable
data class PlayerRoute(
    val mediaId: String,
    val episodeId: String? = null,
)
