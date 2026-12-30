package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.UserPrefs
import com.example.model.AyahItem
import com.example.model.MushafReadingTheme
import com.example.model.ReaderScrollMode
import com.example.model.Reciter
import com.example.player.AudioPlaybackState
import com.example.ui.MushafUiState
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.EmeraldNight
import com.example.ui.theme.EmeraldNightElevated
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkOnDark
import com.example.ui.theme.InkOnDarkMuted
import com.example.ui.theme.ParchmentBg
import com.example.ui.theme.ParchmentBorder
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SurahReaderScreen(
    state: MushafUiState,
    userPrefs: UserPrefs,
    audioState: AudioPlaybackState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onPlayFromAyah: (Int) -> Unit,
    onTogglePlayOrScroll: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSetScrollMode: (ReaderScrollMode) -> Unit,
    onStopAutoScroll: () -> Unit,
    onSelectReciter: (String) -> Unit,
    onSetScrollSpeed: (Float) -> Unit,
    onSetFontSize: (Float) -> Unit,
    onSetReadingTheme: (MushafReadingTheme) -> Unit,
    onBookmarkAyah: (Int) -> Unit,
    onConsumeScrollJump: () -> Unit,
    onClearAudioError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    var showReciterSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }

    val activeSurah = state.activeSurah
    val isThisSurahPlaying = activeSurah != null && audioState.surahNumber == activeSurah.info.number
    val activeAyahIndex = if (isThisSurahPlaying) audioState.currentAyahIndex else -1
    val selectedReciter = remember(userPrefs.selectedReciterId) {
        Reciter.ALL.firstOrNull { it.id == userPrefs.selectedReciterId } ?: Reciter.ALL.first()
    }

    // Theme surface colors for Mushaf reading modes
    val pageBg = when (userPrefs.readingTheme) {
        MushafReadingTheme.PARCHMENT -> ParchmentBg
        MushafReadingTheme.WHITE -> Color(0xFFFFFFFF)
        MushafReadingTheme.NIGHT -> EmeraldNight
    }
    val cardBg = when (userPrefs.readingTheme) {
        MushafReadingTheme.PARCHMENT -> Color(0xFFFDFBF6)
        MushafReadingTheme.WHITE -> Color(0xFFF8F9FA)
        MushafReadingTheme.NIGHT -> EmeraldNightElevated.copy(alpha = 0.72f)
    }
    val highlightBg = when (userPrefs.readingTheme) {
        MushafReadingTheme.PARCHMENT -> Color(0xFFF2E7C8)
        MushafReadingTheme.WHITE -> Color(0xFFE3F2EB)
        MushafReadingTheme.NIGHT -> Color(0xFF194538)
    }
    val textPrimary = when (userPrefs.readingTheme) {
        MushafReadingTheme.NIGHT -> InkOnDark
        else -> InkDark
    }
    val textSecondary = when (userPrefs.readingTheme) {
        MushafReadingTheme.NIGHT -> InkOnDarkMuted
        else -> InkMuted
    }
    val borderCol = when (userPrefs.readingTheme) {
        MushafReadingTheme.NIGHT -> Color(0xFF234D40)
        else -> ParchmentBorder
    }
    val accentCol = when (userPrefs.readingTheme) {
        MushafReadingTheme.NIGHT -> BrassGoldBright
        else -> EmeraldPrimary
    }

    // Pause auto-scroll gracefully if user drags the text manually
    val manualDragDetector = remember(state.isAutoScrolling) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && state.isAutoScrolling) {
                    onStopAutoScroll()
                }
                return Offset.Zero
            }
        }
    }

    // Initial jump to bookmarked / last-read ayah
    LaunchedEffect(activeSurah?.info?.number, activeSurah?.ayahs?.size, state.hasPendingScrollJump) {
        if (state.hasPendingScrollJump && activeSurah != null && activeSurah.ayahs.isNotEmpty()) {
            val targetIdx = (state.initialScrollAyah).coerceIn(1, activeSurah.ayahs.size)
            listState.animateScrollToItem(index = targetIdx, scrollOffset = -80)
            onConsumeScrollJump()
        }
    }

    // AUDIO SYNC: Smoothly scroll the recited ayah UP into comfortable reading view as audio advances
    LaunchedEffect(activeSurah?.info?.number, activeAyahIndex, state.scrollMode) {
        if (state.scrollMode == ReaderScrollMode.AUDIO_SYNC &&
            activeSurah != null &&
            activeAyahIndex in activeSurah.ayahs.indices
        ) {
            val itemIndex = activeAyahIndex + 1 // header is index 0
            val offsetPx = with(density) { (-90).dp.roundToPx() }
            listState.animateScrollToItem(index = itemIndex, scrollOffset = offsetPx)
        }
    }

    // CONTINUOUS ASCENDING TEXT (Teleprompter): Smooth frame-by-frame upward text glide
    LaunchedEffect(state.isAutoScrolling, state.scrollMode, userPrefs.scrollSpeed) {
        if (state.scrollMode == ReaderScrollMode.AUTO_SCROLL && state.isAutoScrolling) {
            var lastNanos = 0L
            val basePxPerSec = with(density) { 46.dp.toPx() }
            while (isActive) {
                val deltaPx = withFrameNanos { frameNanos ->
                    if (lastNanos == 0L) {
                        lastNanos = frameNanos
                        0f
                    } else {
                        val dtSec = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.08f)
                        lastNanos = frameNanos
                        basePxPerSec * userPrefs.scrollSpeed * dtSec
                    }
                }
                if (deltaPx > 0f) {
                    if (!listState.canScrollForward) {
                        onStopAutoScroll()
                        break
                    }
                    listState.scrollBy(deltaPx)
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(pageBg),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top App Bar
            Surface(
                color = pageBg,
                tonalElevation = 1.dp,
                shadowElevation = 2.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("reader_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "رجوع",
                                tint = textPrimary,
                            )
                        }
                        Column {
                            Text(
                                text = activeSurah?.info?.nameAr?.let { "سورة $it" } ?: "المصحف الشريف",
                                fontFamily = AmiriFontFamily,
                                fontSize = 23.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = selectedReciter.nameAr,
                                style = MaterialTheme.typography.labelSmall,
                                color = textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { showReciterSheet = true },
                            modifier = Modifier.testTag("reader_reciter_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RecordVoiceOver,
                                contentDescription = "اختيار القارئ",
                                tint = accentCol,
                            )
                        }
                        IconButton(
                            onClick = { showSettingsSheet = true },
                            modifier = Modifier.testTag("reader_settings_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TextFields,
                                contentDescription = "إعدادات العرض والخط",
                                tint = textPrimary,
                            )
                        }
                    }
                }
            }

            // Optional error banner for audio
            if (audioState.errorMessage != null) {
                Surface(
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = audioState.errorMessage,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = onClearAudioError) {
                            Text("حسناً")
                        }
                    }
                }
            }

            // Main Mushaf scrollable content
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter,
            ) {
                when {
                    state.isLoadingSurah && (activeSurah == null || activeSurah.ayahs.isEmpty()) -> {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator(color = accentCol)
                            Text(
                                text = "جارٍ تحميل آيات السورة…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = textSecondary,
                            )
                        }
                    }

                    state.surahError != null && (activeSurah == null || activeSurah.ayahs.isEmpty()) -> {
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Text(
                                text = state.surahError,
                                style = MaterialTheme.typography.bodyLarge,
                                color = textPrimary,
                                textAlign = TextAlign.Center,
                            )
                            Button(
                                onClick = onRetry,
                                modifier = Modifier.testTag("reader_retry_button"),
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("إعادة المحاولة")
                            }
                        }
                    }

                    activeSurah != null -> {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 680.dp)
                                .nestedScroll(manualDragDetector)
                                .testTag("mushaf_reader_list"),
                            contentPadding = PaddingValues(
                                start = 14.dp,
                                end = 14.dp,
                                top = 12.dp,
                                bottom = 220.dp, // generous tail room so the last verses can ascend fully
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            // Index 0: Ornamental Surah Banner Header
                            item(key = "surah_header") {
                                SurahOrnamentalHeader(
                                    surahName = activeSurah.info.nameAr,
                                    isMakki = activeSurah.info.isMakki,
                                    ayahCount = activeSurah.info.numberOfAyahs,
                                    showBismillah = activeSurah.info.number != 1 && activeSurah.info.number != 9,
                                    isNight = userPrefs.readingTheme == MushafReadingTheme.NIGHT,
                                )
                            }

                            // Ayahs (Index 1..N)
                            itemsIndexed(
                                items = activeSurah.ayahs,
                                key = { _, ayah -> ayah.globalNumber },
                            ) { idx, ayah ->
                                val isActiveAyah = isThisSurahPlaying && idx == activeAyahIndex
                                val isBookmarked = userPrefs.bookmarkSurah == activeSurah.info.number &&
                                    userPrefs.bookmarkAyah == ayah.numberInSurah

                                AyahReadingCard(
                                    ayah = ayah,
                                    fontSizeSp = userPrefs.fontSizeSp,
                                    isActive = isActiveAyah,
                                    isPlaying = isActiveAyah && audioState.isPlaying,
                                    isBuffering = isActiveAyah && audioState.isBuffering,
                                    isBookmarked = isBookmarked,
                                    cardBg = cardBg,
                                    highlightBg = highlightBg,
                                    borderColor = borderCol,
                                    textColor = textPrimary,
                                    secondaryTextColor = textSecondary,
                                    accentColor = accentCol,
                                    onTapPlay = { onPlayFromAyah(idx) },
                                    onBookmark = { onBookmarkAyah(ayah.numberInSurah) },
                                )
                            }

                            // End of Surah Ornament
                            item(key = "surah_end") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = "صَدَقَ اللَّهُ الْعَظِيمُ",
                                        fontFamily = AmiriFontFamily,
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = accentCol,
                                    )
                                    TextButton(
                                        onClick = {
                                            scope.launch { listState.animateScrollToItem(0) }
                                        },
                                    ) {
                                        Icon(Icons.Rounded.VerticalAlignTop, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("العودة إلى بداية السورة")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Floating Bottom Control Dock (Audio Reciter Sync + Auto-Scroll Ascending Text)
        if (activeSurah != null && activeSurah.ayahs.isNotEmpty()) {
            FloatingReciterDock(
                scrollMode = state.scrollMode,
                isAutoScrolling = state.isAutoScrolling,
                scrollSpeed = userPrefs.scrollSpeed,
                isThisSurahPlaying = isThisSurahPlaying,
                audioState = audioState,
                reciterName = selectedReciter.nameAr,
                isNight = userPrefs.readingTheme == MushafReadingTheme.NIGHT,
                onSetScrollMode = onSetScrollMode,
                onTogglePlayOrScroll = onTogglePlayOrScroll,
                onSkipNext = onSkipNext,
                onSkipPrevious = onSkipPrevious,
                onSetScrollSpeed = onSetScrollSpeed,
                onOpenReciterSheet = { showReciterSheet = true },
                onScrollToTop = {
                    scope.launch { listState.animateScrollToItem(0) }
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            )
        }
    }

    if (showReciterSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showReciterSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            ReciterPickerContent(
                selectedReciterId = userPrefs.selectedReciterId,
                onSelect = { id ->
                    showReciterSheet = false
                    onSelectReciter(id)
                },
            )
        }
    }

    if (showSettingsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSettingsSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            ReaderDisplaySettingsContent(
                fontSizeSp = userPrefs.fontSizeSp,
                readingTheme = userPrefs.readingTheme,
                scrollSpeed = userPrefs.scrollSpeed,
                onFontSizeChange = onSetFontSize,
                onThemeChange = onSetReadingTheme,
                onScrollSpeedChange = onSetScrollSpeed,
            )
        }
    }
}

@Composable
private fun SurahOrnamentalHeader(
    surahName: String,
    isMakki: Boolean,
    ayahCount: Int,
    showBismillah: Boolean,
    isNight: Boolean,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_mushaf_header_1798441383058)
    } else {
        null
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Card(
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, if (isNight) BrassGoldBright.copy(alpha = 0.4f) else BrassGold.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 6.2f),
                contentAlignment = Alignment.Center,
            ) {
                AsyncImage(
                    model = R.drawable.img_mushaf_header_1798441383058,
                    contentDescription = "إطار السورة المزخرف",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                if (isNight) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(EmeraldDeep.copy(alpha = 0.80f)),
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "سُورَةُ $surahName",
                        fontFamily = AmiriFontFamily,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isNight) BrassGoldBright else EmeraldDeep,
                    )
                    Text(
                        text = "${if (isMakki) "مَكِّيَّةٌ" else "مَدَنِيَّةٌ"}  •  $ayahCount آيَةً",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isNight) Color.White.copy(alpha = 0.85f) else InkMuted,
                    )
                }
            }
        }

        if (showBismillah) {
            Text(
                text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                fontFamily = AmiriFontFamily,
                fontSize = 27.sp,
                fontWeight = FontWeight.Bold,
                color = if (isNight) BrassGoldBright else EmeraldDeep,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun AyahReadingCard(
    ayah: AyahItem,
    fontSizeSp: Float,
    isActive: Boolean,
    isPlaying: Boolean,
    isBuffering: Boolean,
    isBookmarked: Boolean,
    cardBg: Color,
    highlightBg: Color,
    borderColor: Color,
    textColor: Color,
    secondaryTextColor: Color,
    accentColor: Color,
    onTapPlay: () -> Unit,
    onBookmark: () -> Unit,
) {
    val animatedBg by animateColorAsState(
        targetValue = if (isActive) highlightBg else cardBg,
        animationSpec = tween(durationMillis = 320),
        label = "ayah_highlight",
    )
    val animatedBorder by animateColorAsState(
        targetValue = if (isActive) BrassGold else borderColor,
        animationSpec = tween(durationMillis = 320),
        label = "ayah_border",
    )

    Card(
        onClick = onTapPlay,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = animatedBg),
        border = BorderStroke(if (isActive) 2.dp else 1.dp, animatedBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isActive) 4.dp else 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ayah_card_${ayah.numberInSurah}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Top subtle verse badge + actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isActive) BrassGold else accentColor.copy(alpha = 0.14f),
                        modifier = Modifier.size(30.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = ayah.numberInSurah.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isActive) InkDark else accentColor,
                            )
                        }
                    }

                    if (isActive) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = EmeraldPrimary,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (isBuffering) {
                                    CircularProgressIndicator(
                                        color = BrassGoldBright,
                                        strokeWidth = 1.5.dp,
                                        modifier = Modifier.size(12.dp),
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.Pause,
                                        contentDescription = null,
                                        tint = BrassGoldBright,
                                        modifier = Modifier.size(13.dp),
                                    )
                                }
                                Text(
                                    text = if (isBuffering) "جارٍ التحميل" else if (isPlaying) "يُتلى الآن" else "متوقف",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "ج ${ayah.juz} • ص ${ayah.page}",
                            style = MaterialTheme.typography.labelSmall,
                            color = secondaryTextColor.copy(alpha = 0.75f),
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBookmark) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = "حفظ علامة مرجعية",
                            tint = if (isBookmarked) BrassGold else secondaryTextColor,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(onClick = onTapPlay) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "الاستماع من هذه الآية",
                            tint = if (isActive) BrassGold else accentColor,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }

            // Quranic Verse in authentic Amiri calligraphy font
            Text(
                text = "${ayah.text} ﴿${ayah.numberInSurah}﴾",
                fontFamily = AmiriFontFamily,
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp * 1.92f).sp,
                color = textColor,
                textAlign = TextAlign.Right,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun FloatingReciterDock(
    scrollMode: ReaderScrollMode,
    isAutoScrolling: Boolean,
    scrollSpeed: Float,
    isThisSurahPlaying: Boolean,
    audioState: AudioPlaybackState,
    reciterName: String,
    isNight: Boolean,
    onSetScrollMode: (ReaderScrollMode) -> Unit,
    onTogglePlayOrScroll: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSetScrollSpeed: (Float) -> Unit,
    onOpenReciterSheet: () -> Unit,
    onScrollToTop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dockBg = if (isNight) Color(0xFF0E2D24) else EmeraldDeep

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = dockBg,
        shadowElevation = 10.dp,
        border = BorderStroke(1.dp, BrassGoldBright.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Mode Switcher Pills: Reciter Audio Sync vs Continuous Auto-Scroll
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.1f))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ReaderScrollMode.entries.forEach { mode ->
                    val selected = scrollMode == mode
                    Surface(
                        onClick = { onSetScrollMode(mode) },
                        shape = RoundedCornerShape(11.dp),
                        color = if (selected) BrassGoldBright else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mode_${mode.name.lowercase()}"),
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = mode.labelAr,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) InkDark else Color.White.copy(alpha = 0.85f),
                            )
                        }
                    }
                }
            }

            if (scrollMode == ReaderScrollMode.AUDIO_SYNC) {
                // Live ayah progress indicator
                val progress = if (isThisSurahPlaying && audioState.durationMs > 0) {
                    (audioState.positionMs.toFloat() / audioState.durationMs.toFloat()).coerceIn(0f, 1f)
                } else 0f

                LinearProgressIndicator(
                    progress = { progress },
                    color = BrassGoldBright,
                    trackColor = Color.White.copy(alpha = 0.2f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(50)),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    // Reciter chip
                    Surface(
                        onClick = onOpenReciterSheet,
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.12f),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dock_reciter_chip"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RecordVoiceOver,
                                contentDescription = null,
                                tint = BrassGoldBright,
                                modifier = Modifier.size(16.dp),
                            )
                            Column {
                                Text(
                                    text = reciterName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (isThisSurahPlaying && audioState.currentAyahNumber > 0) {
                                    Text(
                                        text = "الآية ${audioState.currentAyahNumber} / ${audioState.totalAyahs}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BrassGoldBright,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // Playback controls
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onSkipPrevious,
                            modifier = Modifier.testTag("dock_prev_ayah"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = "الآية السابقة",
                                tint = Color.White,
                            )
                        }
                        Surface(
                            onClick = onTogglePlayOrScroll,
                            shape = CircleShape,
                            color = BrassGoldBright,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("dock_play_pause_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (isThisSurahPlaying && audioState.isBuffering) {
                                    CircularProgressIndicator(
                                        color = InkDark,
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier.size(22.dp),
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (isThisSurahPlaying && audioState.isPlaying) {
                                            Icons.Rounded.Pause
                                        } else {
                                            Icons.Rounded.PlayArrow
                                        },
                                        contentDescription = "تشغيل أو إيقاف التلاوة",
                                        tint = InkDark,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = onSkipNext,
                            modifier = Modifier.testTag("dock_next_ayah"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipPrevious,
                                contentDescription = "الآية التالية",
                                tint = Color.White,
                            )
                        }
                    }
                }
            } else {
                // Continuous Auto-Scroll Teleprompter Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        onClick = onTogglePlayOrScroll,
                        shape = CircleShape,
                        color = BrassGoldBright,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("dock_autoscroll_toggle"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isAutoScrolling) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isAutoScrolling) "إيقاف الصعود" else "بدء الصعود",
                                tint = InkDark,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = if (isAutoScrolling) "النص يصعد تلقائياً…" else "سرعة صعود النص",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.9f),
                            )
                            Text(
                                text = String.format(Locale.US, "%.1fx", scrollSpeed),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = BrassGoldBright,
                            )
                        }
                        Slider(
                            value = scrollSpeed,
                            onValueChange = onSetScrollSpeed,
                            valueRange = 0.4f..3.0f,
                            colors = SliderDefaults.colors(
                                thumbColor = BrassGoldBright,
                                activeTrackColor = BrassGoldBright,
                                inactiveTrackColor = Color.White.copy(alpha = 0.25f),
                            ),
                            modifier = Modifier.height(28.dp),
                        )
                    }

                    IconButton(
                        onClick = onScrollToTop,
                        modifier = Modifier.testTag("dock_scroll_top"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Replay,
                            contentDescription = "العودة لأول السورة",
                            tint = Color.White,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReciterPickerContent(
    selectedReciterId: String,
    onSelect: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "اختر القارئ",
            style = MaterialTheme.typography.titleLarge,
        )
        Text(
            text = "تُعرض الآية المتلوة وتصعد الشاشة تلقائياً مع صوت القارئ.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        HorizontalDivider()
        Reciter.ALL.forEach { reciter ->
            val selected = reciter.id == selectedReciterId
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (selected) MaterialTheme.colorScheme.primaryContainer
                        else Color.Transparent,
                    )
                    .clickable { onSelect(reciter.id) }
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = reciter.nameAr,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    )
                    Text(
                        text = "${reciter.styleAr} • ${reciter.countryAr}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "مختار",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun ReaderDisplaySettingsContent(
    fontSizeSp: Float,
    readingTheme: MushafReadingTheme,
    scrollSpeed: Float,
    onFontSizeChange: (Float) -> Unit,
    onThemeChange: (MushafReadingTheme) -> Unit,
    onScrollSpeedChange: (Float) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = "إعدادات القراءة والمصحف",
            style = MaterialTheme.typography.titleLarge,
        )

        // Font size slider
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("حجم خط الآيات", style = MaterialTheme.typography.titleSmall)
                Text("${fontSizeSp.toInt()} sp", style = MaterialTheme.typography.labelMedium)
            }
            Slider(
                value = fontSizeSp,
                onValueChange = onFontSizeChange,
                valueRange = 18f..40f,
            )
            // Live preview snippet
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                    fontFamily = AmiriFontFamily,
                    fontSize = fontSizeSp.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        // Scroll speed slider
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("سرعة صعود النص التلقائي", style = MaterialTheme.typography.titleSmall)
                Text(String.format(Locale.US, "%.1fx", scrollSpeed), style = MaterialTheme.typography.labelMedium)
            }
            Slider(
                value = scrollSpeed,
                onValueChange = onScrollSpeedChange,
                valueRange = 0.4f..3.0f,
            )
        }

        // Theme mode selector
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("خلفية المصحف", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MushafReadingTheme.entries.forEach { theme ->
                    val selected = theme == readingTheme
                    val swatchColor = when (theme) {
                        MushafReadingTheme.PARCHMENT -> ParchmentBg
                        MushafReadingTheme.WHITE -> Color.White
                        MushafReadingTheme.NIGHT -> EmeraldNight
                    }
                    Surface(
                        onClick = { onThemeChange(theme) },
                        shape = RoundedCornerShape(14.dp),
                        color = swatchColor,
                        border = BorderStroke(
                            width = if (selected) 2.5.dp else 1.dp,
                            color = if (selected) BrassGold else MaterialTheme.colorScheme.outline,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 54.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = theme.labelAr,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (theme == MushafReadingTheme.NIGHT) Color.White else InkDark,
                            )
                        }
                    }
                }
            }
        }
    }
}
