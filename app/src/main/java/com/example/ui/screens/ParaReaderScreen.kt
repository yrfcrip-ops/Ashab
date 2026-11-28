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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ParaAyahItem
import com.example.model.QuranReciters
import com.example.ui.components.BismillahBanner
import com.example.ui.components.ShareVerseBottomSheet
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.arabicVerseTextStyle
import com.example.ui.theme.englishTranslationTextStyle
import com.example.ui.theme.hindiTranslationTextStyle
import com.example.ui.viewmodel.ParaReaderUiState
import com.example.util.ShareHelper
import com.example.util.ShareVersePayload

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParaReaderScreen(
    uiState: ParaReaderUiState,
    paraNumber: Int,
    onBack: () -> Unit,
    onNavigatePara: (Int) -> Unit,
    onPlayVerse: (ParaAyahItem) -> Unit,
    onReciterChange: (String) -> Unit,
    onShowHindiChange: (Boolean) -> Unit,
    onShowEnglishChange: (Boolean) -> Unit,
    onArabicFontSizeChange: (Float) -> Unit,
    onTranslationFontSizeChange: (Float) -> Unit,
    onAutoPlayNextChange: (Boolean) -> Unit,
    onShowSnackbar: (String) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current
    var showReaderOptions by remember { mutableStateOf(false) }
    var verseToShare by remember { mutableStateOf<ShareVersePayload?>(null) }

    LaunchedEffect(uiState.audioState.globalAyahNumber) {
        val activeGlobal = uiState.audioState.globalAyahNumber
        if (activeGlobal > 0 && uiState.ayahs.isNotEmpty()) {
            val idx = uiState.ayahs.indexOfFirst { it.ayah.globalNumber == activeGlobal }
            if (idx >= 0) {
                listState.animateScrollToItem(idx)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            title = {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Para $paraNumber • ${uiState.para?.englishName.orEmpty()}",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (uiState.para != null) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = uiState.para.arabicName,
                                fontFamily = AmiriFontFamily,
                                fontSize = 18.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (uiState.para != null) {
                        Text(
                            text = "${uiState.para.startRef} – ${uiState.para.endRef}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            },
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("para_reader_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Paras"
                    )
                }
            },
            actions = {
                if (uiState.para != null) {
                    IconButton(
                        onClick = {
                            ShareHelper.shareText(
                                context = context,
                                chooserTitle = "Share Para ${uiState.para.number}",
                                text = ShareHelper.formatParaSummary(uiState.para)
                            )
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("para_reader_share")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Share Para"
                        )
                    }
                }
                IconButton(
                    onClick = { showReaderOptions = true },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("para_reader_options_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = "Reading & audio options"
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        )

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            when {
                uiState.isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Loading Para $paraNumber (Arabic, हिन्दी & English)…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                uiState.errorMessage != null && uiState.ayahs.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = uiState.errorMessage,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(onClick = onRetry) {
                                Text(stringResource(R.string.retry))
                            }
                        }
                    }
                }

                else -> {
                    val copiedText = stringResource(R.string.copied_to_clipboard)
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        itemsIndexed(
                            items = uiState.ayahs,
                            key = { _, item -> item.ayah.globalNumber }
                        ) { index, item ->
                            val prevSurahNum = if (index > 0) uiState.ayahs[index - 1].ayah.surahNumber else -1
                            val isSurahStart = item.ayah.surahNumber != prevSurahNum
                            val showBismillah = item.ayah.numberInSurah == 1 &&
                                item.ayah.surahNumber != 1 &&
                                item.ayah.surahNumber != 9

                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                if (isSurahStart) {
                                    ParaSurahDividerCard(
                                        surahNumber = item.ayah.surahNumber,
                                        surahEnglishName = item.surahEnglishName,
                                        surahArabicName = item.surahArabicName
                                    )
                                }
                                if (showBismillah) {
                                    BismillahBanner()
                                }

                                val isThisVerseActive = uiState.audioState.isActive &&
                                    uiState.audioState.globalAyahNumber == item.ayah.globalNumber
                                val isPlayingThis = isThisVerseActive && uiState.audioState.isPlaying
                                val isLoadingThis = isThisVerseActive && uiState.audioState.isLoading

                                ParaVerseCard(
                                    item = item,
                                    isHighlighted = isThisVerseActive,
                                    isPlaying = isPlayingThis,
                                    isBuffering = isLoadingThis,
                                    showHindi = uiState.preferences.showHindi,
                                    showEnglish = uiState.preferences.showEnglish,
                                    arabicFontSizeSp = uiState.preferences.arabicFontSizeSp,
                                    translationFontSizeSp = uiState.preferences.translationFontSizeSp,
                                    onPlayClick = { onPlayVerse(item) },
                                    onCopyAudioLink = {
                                        clipboardManager.setText(AnnotatedString(item.ayah.audioUrl))
                                        onShowSnackbar(copiedText)
                                    },
                                    onShareVerse = {
                                        verseToShare = ShareVersePayload(
                                            surahName = item.surahEnglishName,
                                            surahNumber = item.ayah.surahNumber,
                                            ayahNumber = item.ayah.numberInSurah,
                                            arabicText = item.ayah.arabicText,
                                            hindiText = item.ayah.hindiText,
                                            englishText = item.ayah.englishText,
                                            audioUrl = item.ayah.audioUrl
                                        )
                                    }
                                )
                            }
                        }

                        item(key = "para_nav_footer") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (paraNumber > 1) {
                                    OutlinedButton(
                                        onClick = { onNavigatePara(paraNumber - 1) },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("previous_para_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Para ${paraNumber - 1}")
                                    }
                                }
                                if (paraNumber < 30) {
                                    Button(
                                        onClick = { onNavigatePara(paraNumber + 1) },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("next_para_button")
                                    ) {
                                        Text("Para ${paraNumber + 1}")
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "para_bottom_spacer") {
                            Spacer(modifier = Modifier.height(84.dp))
                        }
                    }
                }
            }
        }
    }

    if (showReaderOptions) {
        ModalBottomSheet(onDismissRequest = { showReaderOptions = false }) {
            ParaReaderOptionsSheet(
                reciterId = uiState.preferences.reciterId,
                showHindi = uiState.preferences.showHindi,
                showEnglish = uiState.preferences.showEnglish,
                arabicFontSizeSp = uiState.preferences.arabicFontSizeSp,
                translationFontSizeSp = uiState.preferences.translationFontSizeSp,
                autoPlayNext = uiState.preferences.autoPlayNextAyah,
                onReciterChange = onReciterChange,
                onShowHindiChange = onShowHindiChange,
                onShowEnglishChange = onShowEnglishChange,
                onArabicFontSizeChange = onArabicFontSizeChange,
                onTranslationFontSizeChange = onTranslationFontSizeChange,
                onAutoPlayNextChange = onAutoPlayNextChange
            )
        }
    }

    if (verseToShare != null) {
        ShareVerseBottomSheet(
            payload = verseToShare!!,
            onDismiss = { verseToShare = null },
            onCopied = onShowSnackbar
        )
    }
}

@Composable
private fun ParaSurahDividerCard(
    surahNumber: Int,
    surahEnglishName: String,
    surahArabicName: String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Surah $surahNumber • $surahEnglishName",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Text(
                text = surahArabicName,
                fontFamily = AmiriFontFamily,
                fontSize = 20.sp,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun ParaVerseCard(
    item: ParaAyahItem,
    isHighlighted: Boolean,
    isPlaying: Boolean,
    isBuffering: Boolean,
    showHindi: Boolean,
    showEnglish: Boolean,
    arabicFontSizeSp: Float,
    translationFontSizeSp: Float,
    onPlayClick: () -> Unit,
    onCopyAudioLink: () -> Unit,
    onShareVerse: () -> Unit
) {
    val ayah = item.ayah
    val containerColor = if (isHighlighted) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val borderColor = if (isHighlighted) {
        MaterialTheme.colorScheme.secondary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("para_verse_card_${ayah.globalNumber}"),
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = BorderStroke(if (isHighlighted) 1.5.dp else 1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${ayah.numberInSurah}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Text(
                        text = "${item.surahEnglishName} ${ayah.surahNumber}:${ayah.numberInSurah}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onShareVerse,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("para_share_verse_${ayah.globalNumber}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Share verse ${ayah.surahNumber}:${ayah.numberInSurah}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    IconButton(
                        onClick = onCopyAudioLink,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "Copy direct audio link",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isPlaying) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onPlayClick)
                            .testTag("para_play_verse_${ayah.globalNumber}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isBuffering) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            } else {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause verse" else "Play verse",
                                    tint = if (isPlaying) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isPlaying) "Pause" else "Listen",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isPlaying) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                }
                            )
                        }
                    }
                }
            }

            Text(
                text = ayah.arabicText,
                style = arabicVerseTextStyle(arabicFontSizeSp),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth()
            )

            if (showHindi && ayah.hindiText.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "हिन्दी अनुवाद",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = ayah.hindiText,
                        style = hindiTranslationTextStyle(translationFontSizeSp),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f)
                    )
                }
            }

            if (showEnglish && ayah.englishText.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "ENGLISH",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = ayah.englishText,
                        style = englishTranslationTextStyle(translationFontSizeSp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ParaReaderOptionsSheet(
    reciterId: String,
    showHindi: Boolean,
    showEnglish: Boolean,
    arabicFontSizeSp: Float,
    translationFontSizeSp: Float,
    autoPlayNext: Boolean,
    onReciterChange: (String) -> Unit,
    onShowHindiChange: (Boolean) -> Unit,
    onShowEnglishChange: (Boolean) -> Unit,
    onArabicFontSizeChange: (Float) -> Unit,
    onTranslationFontSizeChange: (Float) -> Unit,
    onAutoPlayNextChange: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Reading & Recitation Options",
            style = MaterialTheme.typography.titleLarge
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Show Hindi (हिन्दी) Translation", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = showHindi, onCheckedChange = onShowHindiChange)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Show English Translation", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = showEnglish, onCheckedChange = onShowEnglishChange)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Auto-play next verse", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = autoPlayNext, onCheckedChange = onAutoPlayNextChange)
        }

        Column {
            Text(
                text = "Arabic Text Size (${arabicFontSizeSp.toInt()} sp)",
                style = MaterialTheme.typography.labelLarge
            )
            Slider(
                value = arabicFontSizeSp,
                onValueChange = onArabicFontSizeChange,
                valueRange = 22f..40f
            )
        }

        Column {
            Text(
                text = "Translation Text Size (${translationFontSizeSp.toInt()} sp)",
                style = MaterialTheme.typography.labelLarge
            )
            Slider(
                value = translationFontSizeSp,
                onValueChange = onTranslationFontSizeChange,
                valueRange = 13f..20f
            )
        }

        Text(text = "Reciter", style = MaterialTheme.typography.labelLarge)

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            QuranReciters.all.forEach { reciter ->
                val selected = reciter.id == reciterId
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onReciterChange(reciter.id) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.RecordVoiceOver,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(reciter.name, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    reciter.style,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (selected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "Selected",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}
