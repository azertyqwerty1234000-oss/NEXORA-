package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class StreamingQuality(val wireValue: String, val labelFr: String, val maxBitrateBps: Int) {
    AUTO("auto", "Automatique", Int.MAX_VALUE),
    HIGH("high", "Haute (1080p)", 8_000_000),
    MEDIUM("medium", "Équilibrée (720p)", 2_500_000),
    LOW_DATA("low_data", "Économie de données (480p)", 900_000);

    companion object {
        fun fromWire(value: String?): StreamingQuality =
            entries.firstOrNull { it.wireValue == value } ?: AUTO
    }
}

enum class PreferredLanguage(val wireValue: String, val labelFr: String) {
    FRENCH("fr", "Français"),
    ENGLISH("en", "Anglais"),
    ALL("all", "Toutes les langues");

    companion object {
        fun fromWire(value: String?): PreferredLanguage =
            entries.firstOrNull { it.wireValue == value } ?: FRENCH
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val preferredLanguage: String = PreferredLanguage.FRENCH.wireValue,
    val preferredQuality: String = StreamingQuality.AUTO.wireValue,
    val subtitlesDefault: Boolean = true,
    val autoplayNext: Boolean = true,
    val dataSaverMode: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FavoriteMedia(
    @DocumentId val mediaId: String = "",
    val userId: String = "",
    val title: String = "",
    val mediaType: String = MediaType.MOVIE.wireValue,
    val genre: String = "",
    val releaseYear: Long = 2000L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WatchProgress(
    @DocumentId val mediaId: String = "",
    val userId: String = "",
    val title: String = "",
    val mediaType: String = MediaType.MOVIE.wireValue,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val completed: Boolean = false,
    @ServerTimestamp val lastWatchedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val progressFraction: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
