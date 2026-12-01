package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.MusicPlaybackStatus
import com.example.audio.MusicSourceKind
import com.example.data.database.PlayerProfileEntity
import com.example.data.preferences.AnimationIntensity
import com.example.data.preferences.UserPreferences
import com.example.game.model.AIDifficulty
import com.example.game.model.ChaosFrequency
import com.example.ui.components.ArcadeBackground
import com.example.ui.components.ArcadeCard
import com.example.ui.components.ArcadePillBadge
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.ScreenTopBar
import com.example.ui.theme.ArcadeNavyDeep
import com.example.ui.theme.ArcadeOrange
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.LimeGreen
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    profile: PlayerProfileEntity,
    preferences: UserPreferences,
    musicPlaybackStatus: MusicPlaybackStatus = MusicPlaybackStatus(),
    onUpdateDisplayName: (String) -> Unit,
    onSetSoundEnabled: (Boolean) -> Unit,
    onSetMusicEnabled: (Boolean) -> Unit,
    onSetSfxVolume: (Float) -> Unit,
    onSetMusicVolume: (Float) -> Unit,
    onSetCustomMusic: (uri: String, displayName: String) -> Unit = { _, _ -> },
    onClearCustomMusic: () -> Unit = {},
    onPreviewMusic: () -> Unit = {},
    onPauseMusic: () -> Unit = {},
    onStopPreviewIfActive: () -> Unit = {},
    onClearMusicFallbackNotice: () -> Unit = {},
    onSetHapticsEnabled: (Boolean) -> Unit,
    onSetAnimationIntensity: (AnimationIntensity) -> Unit,
    onSetDefaultAiDifficulty: (AIDifficulty) -> Unit,
    onSetDefaultPlayerCount: (Int) -> Unit,
    onSetDefaultChaosFrequency: (ChaosFrequency) -> Unit,
    onResetProgress: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var nameInput by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var showResetDialog by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            onStopPreviewIfActive()
        }
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { pickedUri: Uri? ->
        if (pickedUri != null) {
            scope.launch {
                val (persistOk, displayName) = withContext(Dispatchers.IO) {
                    val tookPermission = runCatching {
                        context.contentResolver.takePersistableUriPermission(
                            pickedUri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                        true
                    }.getOrDefault(false)
                    val resolvedName = resolveAudioDisplayName(context, pickedUri)
                    tookPermission to resolvedName
                }
                if (persistOk || pickedUri.toString().isNotBlank()) {
                    onClearMusicFallbackNotice()
                    onSetCustomMusic(pickedUri.toString(), displayName)
                }
            }
        }
    }

    ArcadeBackground(
        modifier = Modifier.fillMaxSize(),
        style = preferences.cosmetics.backgroundStyle,
        animationIntensity = preferences.animationIntensity
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(modifier = Modifier.widthIn(max = 640.dp)) {
                ScreenTopBar(
                    title = "Settings",
                    subtitle = "Audio, music import, animations & defaults",
                    onBack = onBack,
                    backIcon = Icons.AutoMirrored.Filled.ArrowBack
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ArcadeCard {
                        Text("Player Profile", style = MaterialTheme.typography.titleMedium, color = ElectricBlue)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = {
                                nameInput = it.take(18)
                                onUpdateDisplayName(it)
                            },
                            label = { Text("Display Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    ArcadeCard(borderColor = NeonPink.copy(alpha = 0.45f)) {
                        Text("Audio & Feedback", style = MaterialTheme.typography.titleMedium, color = NeonPink)
                        Spacer(Modifier.height(6.dp))
                        SettingSwitchRow("Sound Effects", preferences.soundEnabled, onSetSoundEnabled)
                        if (preferences.soundEnabled) {
                            VolumeSliderRow(
                                label = "SFX Volume",
                                value = preferences.sfxVolume,
                                accentColor = NeonPink,
                                onValueChange = onSetSfxVolume
                            )
                        }
                        SettingSwitchRow("Background Music", preferences.musicEnabled, onSetMusicEnabled)
                        VolumeSliderRow(
                            label = "Music Volume",
                            value = preferences.musicVolume,
                            accentColor = ElectricBlue,
                            onValueChange = onSetMusicVolume
                        )
                        SettingSwitchRow("Haptic Feedback", preferences.hapticsEnabled, onSetHapticsEnabled)
                    }

                    // Custom Background Music Importer Card
                    ArcadeCard(borderColor = ElectricBlue.copy(alpha = 0.6f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.MusicNote,
                                    contentDescription = "Custom Background Music",
                                    tint = ElectricBlue,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Custom Background Music",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ElectricBlue
                                )
                            }
                            val sourceBadge = when {
                                musicPlaybackStatus.activeSourceKind == MusicSourceKind.FALLBACK_DEFAULT -> "FALLBACK" to ArcadeOrange
                                preferences.customMusicUri != null -> "CUSTOM MP3" to LimeGreen
                                else -> "DEFAULT" to ElectricBlue
                            }
                            ArcadePillBadge(text = sourceBadge.first, color = sourceBadge.second)
                        }

                        Spacer(Modifier.height(8.dp))

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ArcadeNavyDeep,
                            border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AudioFile,
                                    contentDescription = null,
                                    tint = if (preferences.customMusicUri != null) LimeGreen else ElectricBlue,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = preferences.customMusicName ?: "Default Arcade Loop",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.testTag("selected_music_name")
                                    )
                                    val statusSubtitle = when {
                                        musicPlaybackStatus.isPreparing -> "Loading audio track..."
                                        musicPlaybackStatus.isPlaying && musicPlaybackStatus.isPreviewActive -> "Previewing track (looping)"
                                        musicPlaybackStatus.isPlaying -> "Playing (looping)"
                                        preferences.customMusicUri != null -> "Saved custom track ready"
                                        else -> "Built-in Ludo Chaos soundtrack"
                                    }
                                    Text(
                                        text = statusSubtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }

                        if (musicPlaybackStatus.fallbackNotice != null) {
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ArcadeOrange.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, ArcadeOrange.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Warning,
                                        contentDescription = null,
                                        tint = ArcadeOrange,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = musicPlaybackStatus.fallbackNotice,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = GoldCoin,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NeonGradientButton(
                                text = "CHOOSE MP3",
                                icon = Icons.Filled.AudioFile,
                                colors = listOf(ElectricBlue, NeonPurple),
                                onClick = {
                                    audioPickerLauncher.launch(arrayOf("audio/mpeg", "audio/mp3", "audio/*"))
                                },
                                modifier = Modifier.testTag("choose_mp3_button")
                            )

                            if (musicPlaybackStatus.isPlaying || musicPlaybackStatus.isPreparing) {
                                OutlinedButton(
                                    onClick = onPauseMusic,
                                    border = BorderStroke(1.dp, NeonPink),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("pause_music_button")
                                ) {
                                    Icon(Icons.Filled.Pause, contentDescription = "Pause Music", tint = NeonPink, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Pause", color = NeonPink, fontWeight = FontWeight.SemiBold)
                                }
                            } else {
                                OutlinedButton(
                                    onClick = onPreviewMusic,
                                    border = BorderStroke(1.dp, LimeGreen),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("preview_music_button")
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = "Preview Music", tint = LimeGreen, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Play / Preview", color = LimeGreen, fontWeight = FontWeight.SemiBold)
                                }
                            }

                            if (preferences.customMusicUri != null) {
                                OutlinedButton(
                                    onClick = {
                                        onClearMusicFallbackNotice()
                                        onClearCustomMusic()
                                    },
                                    border = BorderStroke(1.dp, GoldCoin.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("clear_custom_music_button")
                                ) {
                                    Icon(Icons.Filled.Restore, contentDescription = "Return to default arcade music", tint = GoldCoin, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Use Default", color = GoldCoin, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Export your music as an MP3, then choose it here. Your selection stays saved on this device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }

                    ArcadeCard {
                        Text("Animation Intensity", style = MaterialTheme.typography.titleMedium, color = ElectricBlue)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AnimationIntensity.entries.forEach { intensity ->
                                FilterChip(
                                    selected = preferences.animationIntensity == intensity,
                                    onClick = { onSetAnimationIntensity(intensity) },
                                    label = { Text(intensity.label) }
                                )
                            }
                        }
                    }

                    ArcadeCard {
                        Text("Default Match Preferences", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Spacer(Modifier.height(8.dp))
                        Text("AI Difficulty", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AIDifficulty.entries.forEach { diff ->
                                FilterChip(
                                    selected = preferences.defaultAiDifficulty == diff,
                                    onClick = { onSetDefaultAiDifficulty(diff) },
                                    label = { Text(diff.label) }
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Text("Default Players", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(2, 3, 4).forEach { cnt ->
                                FilterChip(
                                    selected = preferences.defaultPlayerCount == cnt,
                                    onClick = { onSetDefaultPlayerCount(cnt) },
                                    label = { Text("${cnt}P") }
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Text("Chaos Event Frequency", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ChaosFrequency.entries.forEach { freq ->
                                FilterChip(
                                    selected = preferences.defaultChaosFrequency == freq,
                                    onClick = { onSetDefaultChaosFrequency(freq) },
                                    label = { Text(freq.label) }
                                )
                            }
                        }
                    }

                    NeonGradientButton(
                        text = "RESET ALL PROGRESS",
                        icon = Icons.Filled.DeleteForever,
                        colors = listOf(CrimsonAlert, NeonPink),
                        onClick = { showResetDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset All Progress?") },
            text = { Text("This clears your XP, level, achievements, match history, and saved match.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetProgress()
                        showResetDialog = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = CrimsonAlert)
                ) {
                    Text("Reset")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

private fun resolveAudioDisplayName(context: Context, uri: Uri): String {
    runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) {
                    val name = cursor.getString(idx)
                    if (!name.isNullOrBlank()) return name
                }
            }
        }
    }
    return uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() } ?: "Custom MP3 Track"
}

@Composable
private fun SettingSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = TextPrimary,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun VolumeSliderRow(
    label: String,
    value: Float,
    accentColor: Color,
    onValueChange: (Float) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 8.dp, top = 2.dp, bottom = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Text(
                text = "${(value * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelMedium,
                color = accentColor
            )
        }
        Slider(
            value = value.coerceIn(0f, 1f),
            onValueChange = onValueChange,
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor,
                inactiveTrackColor = LimeGreen.copy(alpha = 0.16f)
            )
        )
    }
}
