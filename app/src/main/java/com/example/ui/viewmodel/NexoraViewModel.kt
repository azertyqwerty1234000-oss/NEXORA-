package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.catalog.CatalogProvider
import com.example.data.firebase.NexoraUserRepository
import com.example.data.model.CatalogItem
import com.example.data.model.CatalogSection
import com.example.data.model.CatalogUniverse
import com.example.data.model.FavoriteMedia
import com.example.data.model.MediaEpisode
import com.example.data.model.MediaGenre
import com.example.data.model.MediaType
import com.example.data.model.PreferredLanguage
import com.example.data.model.StreamingQuality
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.WatchProgress
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ContinueWatchingEntry(
    val item: CatalogItem,
    val episode: MediaEpisode?,
    val progress: WatchProgress,
)

data class SearchFilterState(
    val query: String = "",
    val selectedType: MediaType? = null,
    val selectedGenre: MediaGenre? = null,
    val selectedYear: Int? = null,
)

class NexoraViewModel(
    private val repository: NexoraUserRepository,
    private val catalogProvider: CatalogProvider,
    val currentUserId: String,
    private val initialDisplayName: String,
    private val initialEmail: String?,
    private val initialPhotoUrl: String?,
) : ViewModel() {

    private companion object {
        const val TAG = "NexoraVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }

    val providerName: String = catalogProvider.providerName
    val allCatalogItems: List<CatalogItem> = catalogProvider.getCatalogItems()
    val featuredItem: CatalogItem? = catalogProvider.getFeaturedItem()
    val availableYears: List<Int> = allCatalogItems.map { it.releaseYear }.distinct().sortedDescending()

    private val homeSectionOrder = listOf(
        CatalogSection.POPULAR_MOVIES,
        CatalogSection.POPULAR_SERIES,
        CatalogSection.NEXORA_ANIME,
        CatalogSection.NEXORA_DRAMA,
        CatalogSection.NEW_RELEASES,
        CatalogSection.DOCUMENTARY,
    )

    val sections: List<Pair<CatalogSection, List<CatalogItem>>> = homeSectionOrder.mapNotNull { section ->
        val list = catalogProvider.getItemsForSection(section)
        if (list.isEmpty()) null else section to list
    }

    fun itemsForSection(section: CatalogSection): List<CatalogItem> =
        catalogProvider.getItemsForSection(section)

    fun itemsForUniverse(universe: CatalogUniverse): List<CatalogItem> =
        catalogProvider.getItemsForUniverse(universe)

    private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessages = _toastMessages.asSharedFlow()

    private val _searchFilter = MutableStateFlow(SearchFilterState())
    val searchFilter: StateFlow<SearchFilterState> = _searchFilter.asStateFlow()

    val searchResults: StateFlow<List<CatalogItem>> = _searchFilter.map { filter ->
        val q = filter.query.trim().lowercase()
        allCatalogItems.filter { item ->
            val matchesQuery = q.isEmpty() ||
                item.title.lowercase().contains(q) ||
                item.description.lowercase().contains(q) ||
                item.genre.labelFr.lowercase().contains(q) ||
                (item.secondaryGenre?.labelFr?.lowercase()?.contains(q) == true) ||
                item.episodes.any { it.title.lowercase().contains(q) }

            val matchesType = filter.selectedType == null || item.mediaType == filter.selectedType
            val matchesGenre = filter.selectedGenre == null ||
                item.genre == filter.selectedGenre ||
                item.secondaryGenre == filter.selectedGenre
            val matchesYear = filter.selectedYear == null || item.releaseYear == filter.selectedYear

            matchesQuery && matchesType && matchesGenre && matchesYear
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = allCatalogItems
    )

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Erreur lors de l'observation du profil", rootError)
            emit(UiState.Error(rootError.message ?: "Impossible de charger le profil."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val favoritesState: StateFlow<UiState<List<FavoriteMedia>>> = repository.observeFavorites(currentUserId)
        .map<List<FavoriteMedia>, UiState<List<FavoriteMedia>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Erreur lors de l'observation des favoris", rootError)
            emit(UiState.Error(rootError.message ?: "Impossible de charger les favoris."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val watchProgressState: StateFlow<UiState<List<WatchProgress>>> = repository.observeWatchProgress(currentUserId)
        .map<List<WatchProgress>, UiState<List<WatchProgress>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Erreur lors de l'observation de l'historique", rootError)
            emit(UiState.Error(rootError.message ?: "Impossible de charger l'historique."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val favoriteIds: StateFlow<Set<String>> = favoritesState.map { state ->
        when (state) {
            is UiState.Success -> state.data.map { it.mediaId }.toSet()
            else -> emptySet()
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptySet()
    )

    val continueWatching: StateFlow<List<ContinueWatchingEntry>> = watchProgressState.map { state ->
        if (state !is UiState.Success) return@map emptyList()
        state.data
            .filter { !it.completed && it.positionMs > 2000L }
            .mapNotNull { progress ->
                val resolved = catalogProvider.findByPlaybackId(progress.mediaId) ?: return@mapNotNull null
                ContinueWatchingEntry(
                    item = resolved.first,
                    episode = resolved.second,
                    progress = progress,
                )
            }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    val watchHistoryEntries: StateFlow<List<ContinueWatchingEntry>> = watchProgressState.map { state ->
        if (state !is UiState.Success) return@map emptyList()
        state.data.mapNotNull { progress ->
            val resolved = catalogProvider.findByPlaybackId(progress.mediaId) ?: return@mapNotNull null
            ContinueWatchingEntry(
                item = resolved.first,
                episode = resolved.second,
                progress = progress,
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    val progressByPlaybackId: StateFlow<Map<String, WatchProgress>> = watchProgressState.map { state ->
        if (state !is UiState.Success) emptyMap()
        else state.data.associateBy { it.mediaId }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyMap()
    )

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(
                displayName = initialDisplayName,
                email = initialEmail,
                photoUrl = initialPhotoUrl,
            )
        }
    }

    fun findCatalogItem(mediaId: String): CatalogItem? = catalogProvider.findById(mediaId)

    fun updateSearchQuery(query: String) {
        _searchFilter.value = _searchFilter.value.copy(query = query)
    }

    fun selectTypeFilter(type: MediaType?) {
        _searchFilter.value = _searchFilter.value.copy(selectedType = type)
    }

    fun selectGenreFilter(genre: MediaGenre?) {
        _searchFilter.value = _searchFilter.value.copy(selectedGenre = genre)
    }

    fun selectYearFilter(year: Int?) {
        _searchFilter.value = _searchFilter.value.copy(selectedYear = year)
    }

    fun clearSearchFilters() {
        _searchFilter.value = SearchFilterState()
    }

    fun toggleFavorite(item: CatalogItem) {
        viewModelScope.launch {
            repository.toggleFavorite(item).fold(
                onSuccess = { added ->
                    _toastMessages.tryEmit(
                        if (added) "« ${item.title} » ajouté aux favoris"
                        else "« ${item.title} » retiré des favoris"
                    )
                },
                onFailure = { error ->
                    _toastMessages.tryEmit(error.localizedMessage ?: "Erreur lors de la mise à jour des favoris")
                }
            )
        }
    }

    fun saveWatchProgress(
        playbackId: String,
        title: String,
        mediaType: MediaType,
        positionMs: Long,
        durationMs: Long,
        completed: Boolean,
    ) {
        viewModelScope.launch {
            repository.saveWatchProgress(
                playbackId = playbackId,
                title = title,
                mediaTypeWire = mediaType.wireValue,
                positionMs = positionMs,
                durationMs = durationMs,
                completed = completed,
            )
        }
    }

    fun removeHistoryItem(playbackId: String) {
        viewModelScope.launch {
            repository.removeWatchProgress(playbackId).fold(
                onSuccess = { _toastMessages.tryEmit("Retiré de l'historique") },
                onFailure = { err -> _toastMessages.tryEmit(err.localizedMessage ?: "Impossible de supprimer") }
            )
        }
    }

    fun updatePreferences(
        preferredLanguage: PreferredLanguage,
        preferredQuality: StreamingQuality,
        subtitlesDefault: Boolean,
        autoplayNext: Boolean,
        dataSaverMode: Boolean,
    ) {
        viewModelScope.launch {
            repository.updatePreferences(
                preferredLanguage = preferredLanguage,
                preferredQuality = preferredQuality,
                subtitlesDefault = subtitlesDefault,
                autoplayNext = autoplayNext,
                dataSaverMode = dataSaverMode,
            ).fold(
                onSuccess = { _toastMessages.tryEmit("Préférences enregistrées") },
                onFailure = { err -> _toastMessages.tryEmit(err.localizedMessage ?: "Erreur d'enregistrement") }
            )
        }
    }
}
