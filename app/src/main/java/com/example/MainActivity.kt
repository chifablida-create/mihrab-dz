package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.rounded.AccessTimeFilled
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.MihrabViewModel
import com.example.ui.screens.AdhkarScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MushafScreen
import com.example.ui.screens.QiblaScreen
import com.example.ui.screens.SurahReaderScreen
import com.example.ui.theme.MihrabTheme

private enum class MihrabTab(
    val route: String,
    val labelAr: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    PRAYERS("prayers", "المواقيت", Icons.Rounded.AccessTimeFilled, Icons.Outlined.AccessTime),
    MUSHAF("mushaf", "المصحف", Icons.AutoMirrored.Rounded.MenuBook, Icons.AutoMirrored.Outlined.MenuBook),
    QIBLA("qibla", "القبلة", Icons.Rounded.Explore, Icons.Outlined.Explore),
    ADHKAR("adhkar", "الأذكار", Icons.Rounded.TouchApp, Icons.Outlined.TouchApp),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MihrabTheme {
                // Force authentic Arabic RTL layout across the entire app
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    MihrabApp()
                }
            }
        }
    }
}

@Composable
private fun MihrabApp(viewModel: MihrabViewModel = viewModel()) {
    val homeState by viewModel.homeState.collectAsStateWithLifecycle()
    val mushafState by viewModel.mushafState.collectAsStateWithLifecycle()
    val audioState by viewModel.audioState.collectAsStateWithLifecycle()
    val adhanState by viewModel.adhanPlaybackState.collectAsStateWithLifecycle()
    val userPrefs by viewModel.userPrefs.collectAsStateWithLifecycle()
    val compassState by viewModel.compassState.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(MihrabTab.PRAYERS) }
    var isReaderOpen by remember { mutableStateOf(false) }

    if (isReaderOpen) {
        SurahReaderScreen(
            state = mushafState,
            userPrefs = userPrefs,
            audioState = audioState,
            onBack = {
                viewModel.stopAutoScroll()
                isReaderOpen = false
            },
            onRetry = {
                val surahNum = mushafState.activeSurah?.info?.number ?: userPrefs.lastSurahNumber
                viewModel.openSurah(surahNum, 1)
            },
            onPlayFromAyah = viewModel::playFromAyah,
            onTogglePlayOrScroll = viewModel::toggleAudioOrScroll,
            onSkipNext = viewModel.audioPlayer::skipNext,
            onSkipPrevious = viewModel.audioPlayer::skipPrevious,
            onSetScrollMode = viewModel::setScrollMode,
            onStopAutoScroll = viewModel::stopAutoScroll,
            onSelectReciter = viewModel::selectReciter,
            onSetScrollSpeed = viewModel::setScrollSpeed,
            onSetFontSize = viewModel::setFontSize,
            onSetReadingTheme = viewModel::setReadingTheme,
            onBookmarkAyah = viewModel::bookmarkAyah,
            onConsumeScrollJump = viewModel::consumePendingScrollJump,
            onClearAudioError = viewModel.audioPlayer::clearError,
        )
        return
    }

    if (currentTab != MihrabTab.PRAYERS) {
        BackHandler { currentTab = MihrabTab.PRAYERS }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        MihrabTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.labelAr,
                                    )
                                },
                                label = { Text(tab.labelAr) },
                                modifier = Modifier.testTag("nav_${tab.route}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        MihrabTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.labelAr,
                                    )
                                },
                                label = { Text(tab.labelAr) },
                                modifier = Modifier.testTag("rail_${tab.route}"),
                            )
                        }
                    }
                }

                when (currentTab) {
                    MihrabTab.PRAYERS -> HomeScreen(
                        state = homeState,
                        userPrefs = userPrefs,
                        adhanState = adhanState,
                        onPermissionResult = viewModel::onLocationPermissionResult,
                        onRefreshGps = viewModel::refreshGpsLocation,
                        onSelectManualCity = viewModel::selectManualCity,
                        onSearchGlobalCities = viewModel::searchGlobalCities,
                        onClearGlobalSearch = viewModel::clearGlobalSearch,
                        onDismissGpsStatus = viewModel::dismissGpsStatus,
                        onSetAdhanEnabled = viewModel::setAdhanEnabled,
                        onToggleAdhanPrayer = viewModel::toggleAdhanForPrayer,
                        onSelectMuezzin = viewModel::selectMuezzin,
                        onToggleTestAdhan = viewModel::toggleTestAdhan,
                        onStopAdhan = viewModel::stopAdhanAudio,
                        onOpenMushaf = { currentTab = MihrabTab.MUSHAF },
                        onResumeLastSurah = { surahNum, ayahNum ->
                            viewModel.openSurah(surahNum, ayahNum)
                            isReaderOpen = true
                        },
                        onOpenQibla = { currentTab = MihrabTab.QIBLA },
                        onOpenAdhkar = { currentTab = MihrabTab.ADHKAR },
                        modifier = Modifier.weight(1f),
                    )

                    MihrabTab.MUSHAF -> MushafScreen(
                        state = mushafState,
                        userPrefs = userPrefs,
                        audioState = audioState,
                        onSearchChange = viewModel::updateSearchQuery,
                        onOpenSurah = { surahNum, targetAyah ->
                            viewModel.openSurah(surahNum, targetAyah)
                            isReaderOpen = true
                        },
                        onToggleAudio = viewModel.audioPlayer::togglePlayPause,
                        modifier = Modifier.weight(1f),
                    )

                    MihrabTab.QIBLA -> QiblaScreen(
                        homeState = homeState,
                        compass = compassState,
                        onPermissionResult = viewModel::onLocationPermissionResult,
                        onRefreshGps = viewModel::refreshGpsLocation,
                        modifier = Modifier.weight(1f),
                    )

                    MihrabTab.ADHKAR -> AdhkarScreen(
                        totalTasbih = userPrefs.tasbihTotal,
                        onIncrementTotal = viewModel::incrementTasbihTotal,
                        onResetTotal = viewModel::resetTasbihTotal,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
