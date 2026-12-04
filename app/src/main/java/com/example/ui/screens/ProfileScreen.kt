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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.DataSaverOn
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.auth.SecureSessionStore
import com.example.auth.signOut
import com.example.data.model.PreferredLanguage
import com.example.data.model.StreamingQuality
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.MauveGlow
import com.example.ui.theme.MauveSoft
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    profileState: UiState<UserProfile?>,
    providerName: String,
    favoritesCount: Int,
    historyCount: Int,
    onUpdatePreferences: (
        preferredLanguage: PreferredLanguage,
        preferredQuality: StreamingQuality,
        subtitlesDefault: Boolean,
        autoplayNext: Boolean,
        dataSaverMode: Boolean,
    ) -> Unit,
    onSignedOut: () -> Unit,
    modifier: Modifier = Modifier,
    sessionStore: SecureSessionStore? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val resolvedSessionStore = sessionStore ?: remember(context) { SecureSessionStore(context) }
    var showSignOutDialog by remember { mutableStateOf(false) }
    var isSigningOut by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item(key = "profile_header") {
            Text(
                text = "Profil & Préférences",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        when (profileState) {
            is UiState.Loading -> {
                item(key = "profile_loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = ElectricViolet)
                    }
                }
            }
            is UiState.Error -> {
                item(key = "profile_error") {
                    Surface(
                        color = ErrorCrimson.copy(alpha = 0.14f),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = profileState.message,
                            color = ErrorCrimson,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            }
            is UiState.Success -> {
                val profile = profileState.data
                val currentLang = PreferredLanguage.fromWire(profile?.preferredLanguage)
                val currentQuality = StreamingQuality.fromWire(profile?.preferredQuality)
                val subtitlesDefault = profile?.subtitlesDefault ?: true
                val autoplayNext = profile?.autoplayNext ?: true
                val dataSaverMode = profile?.dataSaverMode ?: false

                item(key = "user_card") {
                    Surface(
                        color = ObsidianSurfaceVariant,
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, ObsidianOutline, MaterialTheme.shapes.large)
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            val photo = profile?.photoUrl
                            if (!photo.isNullOrBlank()) {
                                AsyncImage(
                                    model = photo,
                                    contentDescription = "Photo de profil",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .border(2.dp, MauveGlow, CircleShape),
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(ElectricViolet.copy(alpha = 0.25f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountCircle,
                                        contentDescription = null,
                                        tint = MauveGlow,
                                        modifier = Modifier.size(40.dp),
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = profile?.displayName?.ifBlank { "Cinéphile Nexora" } ?: "Cinéphile Nexora",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                val email = profile?.email
                                if (!email.isNullOrBlank()) {
                                    Text(
                                        text = email,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(
                                        text = "$favoritesCount favori${if (favoritesCount > 1) "s" else ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MauveSoft,
                                    )
                                    Text(
                                        text = "$historyCount lu${if (historyCount > 1) "s" else ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MauveSoft,
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "quality_prefs") {
                    PreferenceSectionCard(title = "Qualité vidéo par défaut") {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            StreamingQuality.entries.forEach { quality ->
                                val selected = currentQuality == quality
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        onUpdatePreferences(
                                            currentLang,
                                            quality,
                                            subtitlesDefault,
                                            autoplayNext,
                                            quality == StreamingQuality.LOW_DATA || dataSaverMode,
                                        )
                                    },
                                    label = { Text(quality.labelFr, style = MaterialTheme.typography.labelMedium) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = ObsidianElevated,
                                        selectedContainerColor = ElectricViolet,
                                        selectedLabelColor = Color.White,
                                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                )
                            }
                        }
                    }
                }

                item(key = "language_prefs") {
                    PreferenceSectionCard(title = "Langue préférée") {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PreferredLanguage.entries.forEach { lang ->
                                val selected = currentLang == lang
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        onUpdatePreferences(
                                            lang,
                                            currentQuality,
                                            subtitlesDefault,
                                            autoplayNext,
                                            dataSaverMode,
                                        )
                                    },
                                    label = { Text(lang.labelFr, style = MaterialTheme.typography.labelMedium) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = ObsidianElevated,
                                        selectedContainerColor = ElectricViolet,
                                        selectedLabelColor = Color.White,
                                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                )
                            }
                        }
                    }
                }

                item(key = "playback_switches") {
                    PreferenceSectionCard(title = "Lecture & Réseau") {
                        PreferenceToggleRow(
                            icon = Icons.Rounded.Subtitles,
                            title = "Sous-titres par défaut",
                            subtitle = "Activer automatiquement les pistes disponibles",
                            checked = subtitlesDefault,
                            onCheckedChange = { checked ->
                                onUpdatePreferences(currentLang, currentQuality, checked, autoplayNext, dataSaverMode)
                            },
                            testTag = "pref_subtitles_switch",
                        )
                        PreferenceToggleRow(
                            icon = Icons.Rounded.DataSaverOn,
                            title = "Optimisation connexion lente",
                            subtitle = "Plafonne le débit et réduit la précharge sur réseau faible",
                            checked = dataSaverMode,
                            onCheckedChange = { checked ->
                                onUpdatePreferences(
                                    currentLang,
                                    if (checked) StreamingQuality.LOW_DATA else currentQuality,
                                    subtitlesDefault,
                                    autoplayNext,
                                    checked,
                                )
                            },
                            testTag = "pref_datasaver_switch",
                        )
                    }
                }
            }
        }

        item(key = "provider_info") {
            Surface(
                color = ObsidianSurfaceVariant,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ObsidianOutline.copy(alpha = 0.65f), MaterialTheme.shapes.medium)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Hub, contentDescription = null, tint = MauveGlow)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Fournisseur actif : $providerName",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Architecture modulaire prête pour l'intégration de partenaires de diffusion autorisés.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        item(key = "sign_out_action") {
            OutlinedButton(
                onClick = { showSignOutDialog = true },
                enabled = !isSigningOut,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorCrimson),
                border = androidx.compose.foundation.BorderStroke(1.dp, ErrorCrimson.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isSigningOut) "Déconnexion…" else "Se déconnecter",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { if (!isSigningOut) showSignOutDialog = false },
            containerColor = ObsidianSurface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = {
                Text(
                    text = "Se déconnecter de Nexora ?",
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                Text(
                    text = "Votre session sera fermée sur cet appareil jusqu'à votre prochaine connexion. Vos favoris et votre historique restent sauvegardés sur votre compte Google.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        isSigningOut = true
                        showSignOutDialog = false
                        signOut(
                            credentialManager = credentialManager,
                            sessionStore = resolvedSessionStore,
                            scope = scope,
                            onSignOutComplete = {
                                isSigningOut = false
                                onSignedOut()
                            },
                        )
                    },
                    enabled = !isSigningOut,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ErrorCrimson,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier.testTag("confirm_sign_out_button"),
                ) {
                    Text("Se déconnecter")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showSignOutDialog = false },
                    enabled = !isSigningOut,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MauveSoft,
                    ),
                    modifier = Modifier.testTag("cancel_sign_out_button"),
                ) {
                    Text("Annuler")
                }
            },
        )
    }
}

@Composable
private fun PreferenceSectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Surface(
        color = ObsidianSurfaceVariant,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ObsidianOutline.copy(alpha = 0.65f), MaterialTheme.shapes.medium)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            content()
        }
    }
}

@Composable
private fun PreferenceToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = MauveGlow, modifier = Modifier.size(22.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = ElectricViolet,
                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                uncheckedTrackColor = ObsidianElevated,
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}
