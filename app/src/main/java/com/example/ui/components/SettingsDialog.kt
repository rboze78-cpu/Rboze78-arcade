package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeMute
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.audio.HapticIntensity
import com.example.audio.MusicTrack
import com.example.model.TimeOfDayTheme
import com.example.model.WeatherCycleMode
import com.example.ui.graphics3d.AmbientLightingSystem
import com.example.ui.theme.BurrowDirtDark
import com.example.ui.theme.BurrowDirtLight
import com.example.ui.theme.BurrowHole
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MeadowDarkGreen
import com.example.ui.theme.MeadowGrassGreen

/**
 * Full Game Settings Screen featuring toggles for background music,
 * sound effects, and haptic feedback intensity with interactive previews.
 */
@Composable
fun SettingsDialog(
    isMusicEnabled: Boolean,
    musicVolume: Float,
    currentTrack: MusicTrack,
    isSoundEnabled: Boolean,
    soundVolume: Float,
    isHapticsEnabled: Boolean,
    hapticIntensity: HapticIntensity,
    onToggleMusic: () -> Unit,
    onChangeMusicVolume: (Float) -> Unit,
    onSelectMusicTrack: (MusicTrack) -> Unit,
    onToggleSound: () -> Unit,
    onChangeSoundVolume: (Float) -> Unit,
    onTestSound: () -> Unit,
    onToggleHaptics: () -> Unit,
    onChangeHapticIntensity: (HapticIntensity) -> Unit,
    onTestHaptics: () -> Unit,
    onOpenRules: () -> Unit,
    onStartTutorial: (() -> Unit)? = null,
    onOpenDeveloperPayoutGuide: (() -> Unit)? = null,
    onOpenGeminiChat: (() -> Unit)? = null,
    onOpenVideoStudio: (() -> Unit)? = null,
    is3DGraphicsEnabled: Boolean = true,
    onToggle3DGraphics: () -> Unit = {},
    weatherCycleMode: WeatherCycleMode = WeatherCycleMode.AUTO_CYCLE,
    currentWeatherTheme: TimeOfDayTheme = TimeOfDayTheme.MORNING,
    onSelectWeatherCycleMode: (WeatherCycleMode) -> Unit = {},
    onSelectWeatherTheme: (TimeOfDayTheme) -> Unit = {},
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = BurrowDirtDark),
            border = androidx.compose.foundation.BorderStroke(2.dp, GoldAccent.copy(alpha = 0.8f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 700.dp)
                .testTag("game_settings_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp)
            ) {
                // Header with Settings Icon and Title
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = BurrowDirtLight,
                            border = androidx.compose.foundation.BorderStroke(1.5.dp, GoldAccent),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = "Settings",
                                    tint = GoldAccent,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "GAME SETTINGS",
                                color = GoldAccent,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = "Music, Sound Effects & Haptics",
                                color = Color(0xFFA5D6A7),
                                fontSize = 11.sp
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("close_settings_dialog")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0x33000000),
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 1. Background Music Card
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = BurrowHole.copy(alpha = 0.9f)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_music_section")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        // Master Toggle Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isMusicEnabled) Color(0x334CAF50) else Color(0x22FFFFFF),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (isMusicEnabled) Icons.Default.MusicNote else Icons.Default.MusicOff,
                                            contentDescription = null,
                                            tint = if (isMusicEnabled) GoldAccent else Color.Gray,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Background Music",
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (isMusicEnabled) "Active soundtracks" else "Music muted",
                                        color = if (isMusicEnabled) Color(0xFFA5D6A7) else Color.Gray,
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            Switch(
                                checked = isMusicEnabled,
                                onCheckedChange = { onToggleMusic() },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = GoldAccent,
                                    checkedTrackColor = Color(0xFF2E7D32)
                                ),
                                modifier = Modifier.testTag("music_toggle_switch")
                            )
                        }

                        AnimatedVisibility(visible = isMusicEnabled) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Spacer(modifier = Modifier.height(12.dp))

                                // Music Volume Slider
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (musicVolume > 0f) Icons.Default.VolumeUp else Icons.Default.VolumeMute,
                                        contentDescription = "Music Volume",
                                        tint = GoldAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Slider(
                                        value = musicVolume,
                                        onValueChange = { onChangeMusicVolume(it) },
                                        valueRange = 0f..1f,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("music_volume_slider"),
                                        colors = SliderDefaults.colors(
                                            thumbColor = GoldAccent,
                                            activeTrackColor = GoldAccent,
                                            inactiveTrackColor = Color(0x33FFFFFF)
                                        )
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "${(musicVolume * 100).toInt()}%",
                                        color = GoldAccent,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.width(38.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = "Select Adaptive Soundtrack:",
                                    color = Color(0xFFC8E6C9),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                listOf(
                                    MusicTrack.MENU,
                                    MusicTrack.GAMEPLAY,
                                    MusicTrack.VICTORY
                                ).forEach { track ->
                                    val isSelected = currentTrack == track
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 3.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (isSelected) Color(0x442E7D32)
                                                else Color(0x1AFFFFFF)
                                            )
                                            .border(
                                                width = if (isSelected) 1.5.dp else 1.dp,
                                                color = if (isSelected) GoldAccent else Color(0x22FFFFFF),
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .clickable { onSelectMusicTrack(track) }
                                            .padding(horizontal = 10.dp, vertical = 7.dp)
                                            .testTag("music_track_${track.name.lowercase()}"),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(track.iconEmoji, fontSize = 16.sp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = track.title,
                                                color = if (isSelected) GoldAccent else Color.White,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = track.description,
                                                color = Color(0xFFA5D6A7),
                                                fontSize = 10.sp
                                            )
                                        }
                                        if (isSelected) {
                                            Text(
                                                text = "▶ PLAYING",
                                                color = GoldAccent,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Black
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 2. Sound Effects Card
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = BurrowHole.copy(alpha = 0.9f)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MeadowGrassGreen.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_sound_section")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        // Master Sound Toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isSoundEnabled) Color(0x334CAF50) else Color(0x22FFFFFF),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (isSoundEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeMute,
                                            contentDescription = null,
                                            tint = if (isSoundEnabled) MeadowGrassGreen else Color.Gray,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Sound Effects",
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Whacks, combo pitches & explosions",
                                        color = Color(0xFFA5D6A7),
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            Switch(
                                checked = isSoundEnabled,
                                onCheckedChange = { onToggleSound() },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MeadowGrassGreen,
                                    checkedTrackColor = Color(0xFF2E7D32)
                                ),
                                modifier = Modifier.testTag("sound_toggle_switch")
                            )
                        }

                        AnimatedVisibility(visible = isSoundEnabled) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Spacer(modifier = Modifier.height(12.dp))

                                // Sound Volume Slider
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (soundVolume > 0f) Icons.Default.VolumeUp else Icons.Default.VolumeMute,
                                        contentDescription = "SFX Volume",
                                        tint = MeadowGrassGreen,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Slider(
                                        value = soundVolume,
                                        onValueChange = { onChangeSoundVolume(it) },
                                        valueRange = 0f..1f,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("sound_volume_slider"),
                                        colors = SliderDefaults.colors(
                                            thumbColor = MeadowGrassGreen,
                                            activeTrackColor = MeadowGrassGreen,
                                            inactiveTrackColor = Color(0x33FFFFFF)
                                        )
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "${(soundVolume * 100).toInt()}%",
                                        color = MeadowGrassGreen,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.width(38.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Button(
                                    onClick = onTestSound,
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0x332E7D32)),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, MeadowGrassGreen),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("test_sound_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.VolumeUp,
                                        contentDescription = "Test Sound",
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "TEST SOUND EFFECT",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 3. Haptic Feedback & Intensity Section
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = BurrowHole.copy(alpha = 0.9f)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_haptics_section")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        // Master Haptic Toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isHapticsEnabled) Color(0x334CAF50) else Color(0x22FFFFFF),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Vibration,
                                            contentDescription = null,
                                            tint = if (isHapticsEnabled) GoldAccent else Color.Gray,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Haptic Feedback",
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (isHapticsEnabled) "Tactile clicks & impacts" else "Vibrations off",
                                        color = if (isHapticsEnabled) Color(0xFFA5D6A7) else Color.Gray,
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            Switch(
                                checked = isHapticsEnabled,
                                onCheckedChange = { onToggleHaptics() },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = GoldAccent,
                                    checkedTrackColor = Color(0xFF2E7D32)
                                ),
                                modifier = Modifier.testTag("haptics_toggle_switch")
                            )
                        }

                        AnimatedVisibility(visible = isHapticsEnabled) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Spacer(modifier = Modifier.height(12.dp))

                                Text(
                                    text = "Feedback Intensity:",
                                    color = Color(0xFFC8E6C9),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                // 3-Intensity Level Selector Row
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    HapticIntensity.values().forEach { intensity ->
                                        val isSelected = hapticIntensity == intensity
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isSelected) Color(0x442E7D32) else Color(0x1AFFFFFF),
                                            border = androidx.compose.foundation.BorderStroke(
                                                width = if (isSelected) 1.5.dp else 1.dp,
                                                color = if (isSelected) GoldAccent else Color(0x22FFFFFF)
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { onChangeHapticIntensity(intensity) }
                                                .testTag("haptic_intensity_${intensity.name.lowercase()}")
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text(text = intensity.icon, fontSize = 18.sp)
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = intensity.label,
                                                    color = if (isSelected) GoldAccent else Color.White,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = intensity.description,
                                                    color = if (isSelected) Color(0xFFA5D6A7) else Color.Gray,
                                                    fontSize = 8.sp,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Button(
                                    onClick = onTestHaptics,
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0x33FFB300)),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, GoldAccent),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("test_haptics_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Vibration,
                                        contentDescription = "Test Haptic",
                                        tint = GoldAccent,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "TEST ${hapticIntensity.label.uppercase()} PULSE",
                                        color = GoldAccent,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 3D Arcade Perspective & Depth Toggle Card
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = BurrowHole.copy(alpha = 0.9f)),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (is3DGraphicsEnabled) GoldAccent.copy(alpha = 0.7f) else MeadowGrassGreen.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_3d_section")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (is3DGraphicsEnabled) Color(0x33FFB300) else Color(0x22FFFFFF),
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("🧊", fontSize = 17.sp)
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "3D Depth & Perspective",
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (is3DGraphicsEnabled) {
                                        "Tilted 3D table, card flips & volumetric moles"
                                    } else {
                                        "Flat camera with 3D shaded vector art"
                                    },
                                    color = if (is3DGraphicsEnabled) GoldAccent.copy(alpha = 0.85f) else Color.Gray,
                                    fontSize = 10.5.sp
                                )
                            }
                        }

                        Switch(
                            checked = is3DGraphicsEnabled,
                            onCheckedChange = { onToggle3DGraphics() },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = BurrowDirtDark,
                                checkedTrackColor = GoldAccent
                            ),
                            modifier = Modifier.testTag("settings_3d_toggle")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Sky & Weather Theme Card (Auto-cycle or Manual Time-of-Day Override)
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = BurrowHole.copy(alpha = 0.9f)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_weather_section")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        val isAutoCycle = weatherCycleMode == WeatherCycleMode.AUTO_CYCLE
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isAutoCycle) Color(0x334CAF50) else Color(0x33FFB300),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(currentWeatherTheme.iconEmoji, fontSize = 18.sp)
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    val lighting = AmbientLightingSystem.forWeatherTheme(currentWeatherTheme)
                                    Text(
                                        text = "Sky & Weather Theme",
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (isAutoCycle) {
                                            "Auto-cycling • ${currentWeatherTheme.weatherEffectLabel}"
                                        } else {
                                            "Locked: ${currentWeatherTheme.weatherEffectLabel}"
                                        },
                                        color = GoldAccent.copy(alpha = 0.9f),
                                        fontSize = 10.5.sp
                                    )
                                    Text(
                                        text = "3D Light: ${lighting.lightingLabel}",
                                        color = lighting.keyLightColor.copy(alpha = 0.95f),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.testTag("settings_ambient_lighting_label")
                                    )
                                }
                            }

                            Switch(
                                checked = isAutoCycle,
                                onCheckedChange = { checked ->
                                    onSelectWeatherCycleMode(
                                        if (checked) WeatherCycleMode.AUTO_CYCLE else WeatherCycleMode.MANUAL
                                    )
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = GoldAccent,
                                    checkedTrackColor = Color(0xFF2E7D32)
                                ),
                                modifier = Modifier.testTag("settings_weather_auto_switch")
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = if (isAutoCycle) {
                                "Auto-Cycle active (tap a theme below to lock):"
                            } else {
                                "Manual Override (tap Auto-Cycle to resume):"
                            },
                            color = Color(0xFFC8E6C9),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        val allThemes = TimeOfDayTheme.entries
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (rowIndex in 0 until 2) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    for (colIndex in 0 until 2) {
                                        val theme = allThemes[rowIndex * 2 + colIndex]
                                        val isSelected = currentWeatherTheme == theme
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isSelected) Color(0x442E7D32) else Color(0x1AFFFFFF),
                                            border = androidx.compose.foundation.BorderStroke(
                                                width = if (isSelected) 1.5.dp else 1.dp,
                                                color = if (isSelected) GoldAccent else Color(0x22FFFFFF)
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { onSelectWeatherTheme(theme) }
                                                .testTag("weather_theme_${theme.name.lowercase()}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(theme.iconEmoji, fontSize = 18.sp)
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = theme.title,
                                                        color = if (isSelected) GoldAccent else Color.White,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = theme.weatherEffectLabel,
                                                        color = if (isSelected) Color(0xFFA5D6A7) else Color(0xFF9E9E9E),
                                                        fontSize = 9.5.sp,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Video Animator Studio Card
                if (onOpenVideoStudio != null) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF17331E)),
                        border = androidx.compose.foundation.BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.8f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onDismiss()
                                onOpenVideoStudio()
                            }
                            .testTag("settings_open_video_studio_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(0x33FFB300))
                                        .border(1.dp, GoldAccent, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MovieCreation,
                                        contentDescription = "Video Animator Studio",
                                        tint = GoldAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Video Animator Studio",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Animate photos & game art into MP4 video",
                                        fontSize = 10.5.sp,
                                        color = Color(0xFFA5D6A7)
                                    )
                                }
                            }
                            Text(
                                text = "OPEN →",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                color = GoldAccent
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }

                // Ask Digsby AI (Gemini Chatbot)
                if (onOpenGeminiChat != null) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF14301C)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, GoldAccent.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onDismiss()
                                onOpenGeminiChat()
                            }
                            .testTag("settings_open_gemini_chat_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Brush.radialGradient(listOf(GoldAccent, MeadowDarkGreen)))
                                        .border(1.dp, GoldAccent, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("🧙‍♂️", fontSize = 18.sp)
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Ask Digsby AI Strategist",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Powered by Gemini 3.8 Flash • Strategies & Boss Tips",
                                        fontSize = 10.5.sp,
                                        color = GoldAccent.copy(alpha = 0.85f)
                                    )
                                }
                            }
                            Text("💬", fontSize = 16.sp)
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }

                // Developer Bank & Payout Setup Guide
                if (onOpenDeveloperPayoutGuide != null) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenDeveloperPayoutGuide() }
                            .testTag("open_developer_payout_guide_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF0284C7).copy(alpha = 0.25f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AccountBalance,
                                        contentDescription = null,
                                        tint = Color(0xFF38BDF8),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Developer Bank & Payout Setup",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Google Play Merchant linking & SKUs",
                                        fontSize = 10.5.sp,
                                        color = Color(0xFF94A3B8)
                                    )
                                }
                            }
                            Text(
                                text = "GUIDE →",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF38BDF8)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                if (onStartTutorial != null) {
                    Button(
                        onClick = {
                            onDismiss()
                            onStartTutorial()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0x3300E5FF)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF00E5FF)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_tutorial_button")
                    ) {
                        Text(
                            text = "REPLAY GUIDED TUTORIAL 🎓",
                            color = Color(0xFF80D8FF),
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                // 4. Quick Help & Done Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            onDismiss()
                            onOpenRules()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0x33FFFFFF)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settings_rules_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.HelpOutline,
                            contentDescription = "Rules",
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "HOW TO PLAY",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }

                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settings_save_button")
                    ) {
                        Text(
                            text = "SAVE & CLOSE",
                            color = BurrowDirtDark,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}
