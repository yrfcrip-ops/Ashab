package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.PrayerOptions
import com.example.model.QuranReciters
import com.example.ui.components.InviteAppBottomSheet
import com.example.ui.components.ShareVerseBottomSheet
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.arabicVerseTextStyle
import com.example.ui.theme.englishTranslationTextStyle
import com.example.ui.theme.hindiTranslationTextStyle
import com.example.ui.viewmodel.SettingsUiState
import com.example.util.ShareHelper
import com.example.util.ShareVersePayload

@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onReciterSelected: (String) -> Unit,
    onPlaySample: (String) -> Unit,
    onShowHindiChange: (Boolean) -> Unit,
    onShowEnglishChange: (Boolean) -> Unit,
    onArabicFontSizeChange: (Float) -> Unit,
    onTranslationFontSizeChange: (Float) -> Unit,
    onAutoPlayNextChange: (Boolean) -> Unit,
    onPrayerMethodChange: (Int) -> Unit,
    onPrayerSchoolChange: (Int) -> Unit,
    onThemeModeChange: (Int) -> Unit,
    onShowSnackbar: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs = uiState.preferences
    val context = LocalContext.current
    var showInviteSheet by remember { mutableStateOf(false) }
    var shareBismillahPayload by remember { mutableStateOf<ShareVersePayload?>(null) }
    val bismillahArabic = stringResource(R.string.bismillah_arabic)
    val bismillahHindi = stringResource(R.string.bismillah_hindi)
    val bismillahEnglish = stringResource(R.string.bismillah_english)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 780.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Live Typography Preview
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "LIVE VERSE PREVIEW",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.bismillah_arabic),
                            style = arabicVerseTextStyle(prefs.arabicFontSizeSp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (prefs.showHindi) {
                            Text(
                                text = stringResource(R.string.bismillah_hindi),
                                style = hindiTranslationTextStyle(prefs.translationFontSizeSp)
                            )
                        }
                        if (prefs.showEnglish) {
                            Text(
                                text = stringResource(R.string.bismillah_english),
                                style = englishTranslationTextStyle(prefs.translationFontSizeSp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Translations & Typography
            item {
                SettingsSectionCard(title = "Reading & Translations") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Hindi Translation (हिन्दी)", style = MaterialTheme.typography.bodyLarge)
                        Switch(
                            checked = prefs.showHindi,
                            onCheckedChange = onShowHindiChange,
                            modifier = Modifier.testTag("settings_hindi_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("English Translation", style = MaterialTheme.typography.bodyLarge)
                        Switch(
                            checked = prefs.showEnglish,
                            onCheckedChange = onShowEnglishChange,
                            modifier = Modifier.testTag("settings_english_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Auto-play next verse in Surah", style = MaterialTheme.typography.bodyLarge)
                        Switch(
                            checked = prefs.autoPlayNextAyah,
                            onCheckedChange = onAutoPlayNextChange,
                            modifier = Modifier.testTag("settings_autoplay_switch")
                        )
                    }

                    Column {
                        Text(
                            text = "Arabic Font Size: ${prefs.arabicFontSizeSp.toInt()} sp",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Slider(
                            value = prefs.arabicFontSizeSp,
                            onValueChange = onArabicFontSizeChange,
                            valueRange = 22f..40f
                        )
                    }

                    Column {
                        Text(
                            text = "Translation Font Size: ${prefs.translationFontSizeSp.toInt()} sp",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Slider(
                            value = prefs.translationFontSizeSp,
                            onValueChange = onTranslationFontSizeChange,
                            valueRange = 13f..20f
                        )
                    }
                }
            }

            // Audio Reciter
            item {
                SettingsSectionCard(title = "Quran Reciter (Qari)") {
                    QuranReciters.all.forEach { reciter ->
                        val isSelected = reciter.id == prefs.reciterId
                        val isPlayingSample = uiState.audioState.isActive &&
                            uiState.audioState.isPlaying &&
                            uiState.audioState.audioUrl.contains(reciter.id)

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onReciterSelected(reciter.id) }
                                .testTag("settings_reciter_${reciter.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isSelected) {
                                        Icons.Filled.CheckCircle
                                    } else {
                                        Icons.Filled.RadioButtonUnchecked
                                    },
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = reciter.name,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                    Text(
                                        text = "${reciter.arabicName} • ${reciter.style}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { onPlaySample(reciter.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = if (isPlayingSample) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = "Preview ${reciter.name}",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Prayer Time Preferences
            item {
                SettingsSectionCard(title = "Namaz Calculation") {
                    Text(
                        text = "Juristic School (Asr)",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PrayerOptions.schools.forEach { school ->
                            FilterChip(
                                selected = prefs.prayerSchoolId == school.id,
                                onClick = { onPrayerSchoolChange(school.id) },
                                label = {
                                    Text(if (school.id == 1) "Hanafi" else "Standard (Shafi)")
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Calculation Authority",
                        style = MaterialTheme.typography.labelLarge
                    )
                    PrayerOptions.methods.forEach { method ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onPrayerMethodChange(method.id) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = prefs.prayerMethodId == method.id,
                                onClick = { onPrayerMethodChange(method.id) }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(method.name, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    method.regionNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Theme
            item {
                SettingsSectionCard(title = "Appearance") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0 to "System", 1 to "Light Parchment", 2 to "Dark Obsidian").forEach { (mode, label) ->
                            FilterChip(
                                selected = prefs.themeMode == mode,
                                onClick = { onThemeModeChange(mode) },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }

            // Share & Invite
            item {
                SettingsSectionCard(title = stringResource(R.string.share_and_invite)) {
                    Text(
                        text = "Share Noor Quran with family and friends so they can read all 114 Surahs, 30 Paras, listen to audio recitations, and check Namaz times.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { showInviteSheet = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("settings_invite_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CardGiftcard,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Invite Friends & Family")
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                ShareHelper.shareText(
                                    context = context,
                                    chooserTitle = "Share Noor Quran",
                                    text = ShareHelper.formatAppShareMessage()
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("settings_share_app_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.share_app))
                        }

                        OutlinedButton(
                            onClick = {
                                shareBismillahPayload = ShareVersePayload(
                                    surahName = "Al-Faatiha",
                                    surahNumber = 1,
                                    ayahNumber = 1,
                                    arabicText = bismillahArabic,
                                    hindiText = bismillahHindi,
                                    englishText = bismillahEnglish,
                                    audioUrl = QuranReciters.buildAudioUrl(prefs.reciterId, 1)
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("settings_share_bismillah_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MenuBook,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Bismillah")
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(84.dp))
            }
        }
    }

    if (showInviteSheet) {
        InviteAppBottomSheet(
            onDismiss = { showInviteSheet = false },
            onCopied = onShowSnackbar
        )
    }

    if (shareBismillahPayload != null) {
        ShareVerseBottomSheet(
            payload = shareBismillahPayload!!,
            onDismiss = { shareBismillahPayload = null },
            onCopied = onShowSnackbar
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}
