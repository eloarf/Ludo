package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.database.PlayerProfileEntity
import com.example.data.preferences.AnimationIntensity
import com.example.data.preferences.UserPreferences
import com.example.game.model.AIDifficulty
import com.example.game.model.ChaosFrequency
import com.example.ui.components.ArcadeBackground
import com.example.ui.components.ArcadeCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.ScreenTopBar
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LimeGreen
import com.example.ui.theme.NeonPink
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    profile: PlayerProfileEntity,
    preferences: UserPreferences,
    onUpdateDisplayName: (String) -> Unit,
    onSetSoundEnabled: (Boolean) -> Unit,
    onSetMusicEnabled: (Boolean) -> Unit,
    onSetSfxVolume: (Float) -> Unit,
    onSetMusicVolume: (Float) -> Unit,
    onSetHapticsEnabled: (Boolean) -> Unit,
    onSetCommentaryEnabled: (Boolean) -> Unit,
    onSetAnimationIntensity: (AnimationIntensity) -> Unit,
    onSetDefaultAiDifficulty: (AIDifficulty) -> Unit,
    onSetDefaultPlayerCount: (Int) -> Unit,
    onSetDefaultChaosFrequency: (ChaosFrequency) -> Unit,
    onResetProgress: () -> Unit,
    onBack: () -> Unit
) {
    var nameInput by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var showResetDialog by remember { mutableStateOf(false) }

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
                    subtitle = "Audio, animations & game defaults",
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

                    ArcadeCard {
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
                        SettingSwitchRow("Arcade Music Loop", preferences.musicEnabled, onSetMusicEnabled)
                        if (preferences.musicEnabled) {
                            VolumeSliderRow(
                                label = "Music Volume",
                                value = preferences.musicVolume,
                                accentColor = ElectricBlue,
                                onValueChange = onSetMusicVolume
                            )
                        }
                        SettingSwitchRow("Haptic Feedback", preferences.hapticsEnabled, onSetHapticsEnabled)
                        SettingSwitchRow("Match Commentary", preferences.commentaryEnabled, onSetCommentaryEnabled)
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
    accentColor: androidx.compose.ui.graphics.Color,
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

