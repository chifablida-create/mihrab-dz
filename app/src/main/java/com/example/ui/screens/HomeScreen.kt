package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WbCloudy
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.adhan.AdhanPlaybackState
import com.example.data.PrayerCalculator
import com.example.data.UserPrefs
import com.example.data.WorldCities
import com.example.model.AlgeriaCity
import com.example.model.LocationSource
import com.example.model.Muezzin
import com.example.model.PrayerKey
import com.example.model.PrayerTimeItem
import com.example.ui.HomeUiState
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldMedium
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: HomeUiState,
    userPrefs: UserPrefs,
    adhanState: AdhanPlaybackState,
    onPermissionResult: (Boolean) -> Unit,
    onRefreshGps: () -> Unit,
    onSelectManualCity: (AlgeriaCity) -> Unit,
    onSearchGlobalCities: (String) -> Unit,
    onClearGlobalSearch: () -> Unit,
    onDismissGpsStatus: () -> Unit,
    onSetAdhanEnabled: (Boolean) -> Unit,
    onToggleAdhanPrayer: (PrayerKey) -> Unit,
    onSelectMuezzin: (String) -> Unit,
    onToggleTestAdhan: () -> Unit,
    onStopAdhan: () -> Unit,
    onOpenMushaf: () -> Unit,
    onResumeLastSurah: (Int, Int) -> Unit,
    onOpenQibla: () -> Unit,
    onOpenAdhkar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showCitySheet by remember { mutableStateOf(false) }
    var showMuezzinSheet by remember { mutableStateOf(false) }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        onSetAdhanEnabled(granted || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU)
    }

    val handleToggleAdhan: (Boolean) -> Unit = { enable ->
        if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                onSetAdhanEnabled(true)
            } else {
                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            onSetAdhanEnabled(enable)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { results ->
        val granted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        onPermissionResult(granted)
    }

    val requestGps = {
        if (state.locationPermissionGranted) {
            onRefreshGps()
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 1. Top Brand & Location Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = "محراب DZ",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = state.schedule.hijriDateLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Surface(
                        onClick = { showCitySheet = true },
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.testTag("location_picker_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = if (state.location.source != LocationSource.MANUAL_CITY) {
                                    Icons.Rounded.GpsFixed
                                } else {
                                    Icons.Rounded.LocationOn
                                },
                                contentDescription = "الموقع الحالي",
                                tint = if (state.location.source != LocationSource.MANUAL_CITY) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    BrassGold
                                },
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = state.location.cityName,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // 2. Hero Card with Generated Mihrab Artwork + Next Prayer Countdown
            item {
                HeroPrayerCard(
                    state = state,
                    onRequestGps = requestGps,
                    onOpenQibla = onOpenQibla,
                )
            }

            // Live Adhan playing banner
            item {
                AnimatedVisibility(visible = adhanState.isPlaying || adhanState.isBuffering) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = EmeraldDeep,
                        border = BorderStroke(1.dp, BrassGoldBright),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("adhan_playing_banner"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                if (adhanState.isBuffering) {
                                    CircularProgressIndicator(
                                        color = BrassGoldBright,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(20.dp),
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.GraphicEq,
                                        contentDescription = null,
                                        tint = BrassGoldBright,
                                    )
                                }
                                Text(
                                    text = adhanState.activeLabel.ifBlank { "الأذان يُرفع الآن…" },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            TextButton(
                                onClick = onStopAdhan,
                                modifier = Modifier.testTag("stop_adhan_banner_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Stop,
                                    contentDescription = "إيقاف الأذان",
                                    tint = BrassGoldBright,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("إيقاف", color = BrassGoldBright, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // 3. GPS status / permission prompt banner
            item {
                AnimatedVisibility(visible = !state.locationPermissionGranted || state.gpsStatusMessage != null) {
                    GpsStatusBanner(
                        state = state,
                        onRequestGps = requestGps,
                        onOpenLocationSettings = {
                            try {
                                context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                            } catch (_: Exception) {
                            }
                        },
                        onDismiss = onDismissGpsStatus,
                    )
                }
            }

            // Automatic Adhan Control Card (per-country timezone)
            item {
                AutoAdhanCard(
                    adhanEnabled = userPrefs.adhanEnabled,
                    muezzin = Muezzin.byId(userPrefs.adhanMuezzinId),
                    timeZoneId = state.schedule.timeZoneId,
                    adhanState = adhanState,
                    onToggleEnabled = handleToggleAdhan,
                    onOpenMuezzinSheet = { showMuezzinSheet = true },
                    onToggleTestAdhan = onToggleTestAdhan,
                )
            }

            // 4. Quick access cards row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    QuickActionCard(
                        title = "المصحف",
                        subtitle = "سورة ${userPrefs.lastSurahName}",
                        icon = Icons.AutoMirrored.Rounded.MenuBook,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        onClick = { onResumeLastSurah(userPrefs.lastSurahNumber, userPrefs.lastAyahNumber) },
                        testTag = "quick_mushaf_card",
                        modifier = Modifier.weight(1f),
                    )
                    QuickActionCard(
                        title = "القبلة",
                        subtitle = "${state.qiblaBearingDegrees.toInt()}° ${PrayerCalculator.cardinalDirectionAr(state.qiblaBearingDegrees)}",
                        icon = Icons.Rounded.Explore,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        onClick = onOpenQibla,
                        testTag = "quick_qibla_card",
                        modifier = Modifier.weight(1f),
                    )
                    QuickActionCard(
                        title = "التسبيح",
                        subtitle = "${userPrefs.tasbihTotal} ذكر",
                        icon = Icons.Rounded.TouchApp,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        onClick = onOpenAdhkar,
                        testTag = "quick_adhkar_card",
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // 5. Section Header for Today's Prayer Schedule
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = "مواقيت الصلاة اليوم",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = state.schedule.dateLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Text(
                                text = "24h",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (state.schedule.fromNetwork) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                        ) {
                            Text(
                                text = if (state.schedule.fromNetwork) "محدّث مباشرة" else "حساب فلكي محلي",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (state.schedule.fromNetwork) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }

            // 6. All 6 Daily Prayer Rows (with per-prayer Adhan bell toggle)
            items(state.schedule.prayers, key = { it.key.name }) { item ->
                PrayerRowCard(
                    item = item,
                    adhanEnabledGlobal = userPrefs.adhanEnabled,
                    isPrayerAdhanEnabled = item.key.name in userPrefs.enabledAdhanPrayers,
                    onToggleAdhan = { onToggleAdhanPrayer(item.key) },
                )
            }

            // 7. Footer: Method & Coordinates + Resume Quran Banner
            item {
                Card(
                    onClick = onOpenMushaf,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_open_mushaf_banner"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "اقرأ واستمع بتصاعد النص",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "افتح المصحف الشريف مع تلاوة كبار القراء وصعود تلقائي سلس للآيات.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                    contentDescription = "فتح المصحف",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = state.schedule.methodName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GpsFixed,
                            contentDescription = "GPS",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = PrayerCalculator.formatCoordinates(
                                state.location.latitude,
                                state.location.longitude,
                            ) + state.location.accuracyMeters?.let { "  (±${it.toInt()}م)" }.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        )
                    }
                }
            }
        }
    }

    if (showCitySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = {
                showCitySheet = false
                onClearGlobalSearch()
            },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            AlgeriaCityPickerContent(
                selectedCityName = state.location.cityName,
                isLocatingGps = state.isLocatingGps,
                globalSearchResults = state.globalSearchResults,
                isSearchingCities = state.isSearchingCities,
                onSearchQueryChange = onSearchGlobalCities,
                onUseRealGps = {
                    showCitySheet = false
                    onClearGlobalSearch()
                    requestGps()
                },
                onSelectCity = { city ->
                    showCitySheet = false
                    onClearGlobalSearch()
                    onSelectManualCity(city)
                },
            )
        }
    }

    if (showMuezzinSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showMuezzinSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            MuezzinPickerContent(
                selectedMuezzinId = userPrefs.adhanMuezzinId,
                onSelect = { id ->
                    showMuezzinSheet = false
                    onSelectMuezzin(id)
                },
            )
        }
    }
}

@Composable
private fun HeroPrayerCard(
    state: HomeUiState,
    onRequestGps: () -> Unit,
    onOpenQibla: () -> Unit,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_mihrab_hero_1798441382561)
    } else {
        null
    }

    Card(
        shape = RoundedCornerShape(26.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9.8f),
        ) {
            AsyncImage(
                model = R.drawable.img_mihrab_hero_1798441382561,
                contentDescription = "محراب المسجد",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            // Deep emerald atmospheric scrim
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                EmeraldDeep.copy(alpha = 0.62f),
                                EmeraldDeep.copy(alpha = 0.48f),
                                EmeraldDeep.copy(alpha = 0.92f),
                            ),
                        ),
                    ),
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Top GPS live indicator + Refresh GPS button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Surface(
                        onClick = onRequestGps,
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.35f),
                        border = BorderStroke(
                            1.dp,
                            if (state.location.source != LocationSource.MANUAL_CITY) {
                                BrassGoldBright.copy(alpha = 0.75f)
                            } else {
                                Color.White.copy(alpha = 0.3f)
                            },
                        ),
                        modifier = Modifier.testTag("hero_gps_status_icon"),
                    ) {
                        Box(
                            modifier = Modifier.size(48.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (state.location.source != LocationSource.MANUAL_CITY) {
                                    Icons.Rounded.GpsFixed
                                } else {
                                    Icons.Rounded.LocationOn
                                },
                                contentDescription = "GPS",
                                tint = if (state.location.source != LocationSource.MANUAL_CITY) {
                                    BrassGoldBright
                                } else {
                                    Color.White
                                },
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.Black.copy(alpha = 0.42f),
                        border = BorderStroke(1.dp, BrassGoldBright.copy(alpha = 0.5f)),
                        modifier = Modifier.testTag("hero_live_clock_24h"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = state.currentTime24h,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFeatureSettings = "tnum",
                                ),
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "24h",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrassGoldBright,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onOpenQibla,
                            modifier = Modifier.testTag("hero_qibla_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Explore,
                                contentDescription = "اتجاه القبلة",
                                tint = BrassGoldBright,
                            )
                        }
                        IconButton(
                            onClick = onRequestGps,
                            modifier = Modifier.testTag("hero_gps_refresh_button"),
                        ) {
                            if (state.isLocatingGps) {
                                CircularProgressIndicator(
                                    color = BrassGoldBright,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp),
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.MyLocation,
                                    contentDescription = "تحديث موقع GPS",
                                    tint = Color.White,
                                )
                            }
                        }
                    }
                }

                // Bottom Next Prayer & Countdown
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = "الصلاة القادمة",
                            style = MaterialTheme.typography.labelMedium,
                            color = BrassGoldBright,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = state.nextPrayer?.key?.labelAr ?: "الفجر",
                                fontFamily = AmiriFontFamily,
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                            Text(
                                text = state.nextPrayer?.time24 ?: "--:--",
                                style = MaterialTheme.typography.titleLarge,
                                color = BrassGoldBright,
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "المتبقي",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.8f),
                        )
                        Text(
                            text = state.countdownText,
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GpsStatusBanner(
    state: HomeUiState,
    onRequestGps: () -> Unit,
    onOpenLocationSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.MyLocation,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = state.gpsStatusMessage
                    ?: "حدد موقعك لعرض مواقيت الصلاة واتجاه القبلة بدقة.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.weight(1f),
            )
            if (!state.locationPermissionGranted) {
                IconButton(
                    onClick = onRequestGps,
                    modifier = Modifier.testTag("enable_gps_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GpsFixed,
                        contentDescription = "GPS",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            } else if (state.gpsStatusMessage?.contains("متوقفة") == true) {
                TextButton(onClick = onOpenLocationSettings) {
                    Text("الإعدادات", fontWeight = FontWeight.Bold)
                }
            } else {
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "إغلاق",
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        modifier = modifier
            .heightIn(min = 96.dp)
            .testTag(testTag),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = contentColor,
                modifier = Modifier.size(24.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = contentColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PrayerRowCard(
    item: PrayerTimeItem,
    adhanEnabledGlobal: Boolean,
    isPrayerAdhanEnabled: Boolean,
    onToggleAdhan: () -> Unit,
) {
    val icon = when (item.key) {
        PrayerKey.FAJR -> Icons.Rounded.WbTwilight
        PrayerKey.SUNRISE -> Icons.Rounded.WbSunny
        PrayerKey.DHUHR -> Icons.Rounded.WbSunny
        PrayerKey.ASR -> Icons.Rounded.WbCloudy
        PrayerKey.MAGHRIB -> Icons.Rounded.WbTwilight
        PrayerKey.ISHA -> Icons.Rounded.Bedtime
    }

    val containerColor = if (item.isNext) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surface
    }
    val textColor = if (item.isNext) Color.White else MaterialTheme.colorScheme.onSurface
    val iconTint = if (item.isNext) BrassGoldBright else EmeraldMedium
    val bellActive = adhanEnabledGlobal && isPrayerAdhanEnabled

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = if (item.isNext) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (item.isNext) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.size(38.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = item.key.labelAr,
                            tint = iconTint,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Column {
                    Text(
                        text = item.key.labelAr,
                        style = MaterialTheme.typography.titleMedium,
                        color = textColor,
                        fontWeight = if (item.isNext) FontWeight.Bold else FontWeight.SemiBold,
                    )
                    if (item.isNext) {
                        Text(
                            text = "الصلاة القادمة",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrassGoldBright,
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = item.time24,
                    style = MaterialTheme.typography.titleLarge,
                    color = textColor,
                    fontWeight = FontWeight.Bold,
                )
                if (item.key.isObligatory) {
                    IconButton(
                        onClick = onToggleAdhan,
                        modifier = Modifier.testTag("adhan_bell_${item.key.name.lowercase()}"),
                    ) {
                        Icon(
                            imageVector = if (bellActive) {
                                Icons.Rounded.NotificationsActive
                            } else {
                                Icons.Rounded.NotificationsOff
                            },
                            contentDescription = if (bellActive) "إيقاف أذان ${item.key.labelAr}" else "تفعيل أذان ${item.key.labelAr}",
                            tint = when {
                                item.isNext && bellActive -> BrassGoldBright
                                item.isNext -> Color.White.copy(alpha = 0.45f)
                                bellActive -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                            },
                            modifier = Modifier.size(20.dp),
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(12.dp))
                }
            }
        }
    }
}

@Composable
private fun AutoAdhanCard(
    adhanEnabled: Boolean,
    muezzin: Muezzin,
    timeZoneId: String,
    adhanState: AdhanPlaybackState,
    onToggleEnabled: (Boolean) -> Unit,
    onOpenMuezzinSheet: () -> Unit,
    onToggleTestAdhan: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (adhanEnabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("auto_adhan_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (adhanEnabled) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (adhanEnabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                                contentDescription = "الأذان الآلي",
                                tint = if (adhanEnabled) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "الأذان الآلي",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "حسب توقيت: $timeZoneId",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Switch(
                    checked = adhanEnabled,
                    onCheckedChange = onToggleEnabled,
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier.testTag("auto_adhan_switch"),
                )
            }

            if (adhanEnabled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = onOpenMuezzinSheet,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("choose_muezzin_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VolumeUp,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = muezzin.nameAr,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Button(
                        onClick = onToggleTestAdhan,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (adhanState.isPlaying || adhanState.isBuffering) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                        ),
                        modifier = Modifier.testTag("test_adhan_button"),
                    ) {
                        Icon(
                            imageVector = if (adhanState.isPlaying || adhanState.isBuffering) {
                                Icons.Rounded.Stop
                            } else {
                                Icons.Rounded.PlayArrow
                            },
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            if (adhanState.isPlaying || adhanState.isBuffering) "إيقاف" else "تجربة",
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MuezzinPickerContent(
    selectedMuezzinId: String,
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
            text = "اختر صوت الأذان",
            style = MaterialTheme.typography.titleLarge,
        )
        HorizontalDivider()
        Muezzin.ALL.forEach { muezzin ->
            val selected = muezzin.id == selectedMuezzinId
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (selected) MaterialTheme.colorScheme.primaryContainer
                        else Color.Transparent,
                    )
                    .clickable { onSelect(muezzin.id) }
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = muezzin.nameAr,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    )
                    Text(
                        text = muezzin.originAr,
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
private fun AlgeriaCityPickerContent(
    selectedCityName: String,
    isLocatingGps: Boolean,
    globalSearchResults: List<AlgeriaCity>,
    isSearchingCities: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onUseRealGps: () -> Unit,
    onSelectCity: (AlgeriaCity) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val localFiltered = remember(query) {
        val q = query.trim()
        if (q.isEmpty()) WorldCities.ALL_WITH_ALGERIA
        else WorldCities.ALL_WITH_ALGERIA.filter {
            it.nameAr.contains(q) ||
                it.countryNameAr.contains(q) ||
                it.code.contains(q, ignoreCase = true)
        }
    }

    val combinedList = remember(localFiltered, globalSearchResults, query) {
        if (query.trim().length >= 2 && globalSearchResults.isNotEmpty()) {
            (globalSearchResults + localFiltered).distinctBy {
                "${it.nameAr}_${it.countryCode}"
            }
        } else {
            localFiltered
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "اختر المدينة أو الدولة",
            style = MaterialTheme.typography.titleLarge,
        )

        Button(
            onClick = onUseRealGps,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .testTag("sheet_use_real_gps_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
        ) {
            if (isLocatingGps) {
                CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp),
                )
            } else {
                Icon(Icons.Rounded.GpsFixed, contentDescription = null)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text("تحديد الموقع تلقائياً")
        }

        OutlinedTextField(
            value = query,
            onValueChange = {
                query = it
                onSearchQueryChange(it)
            },
            placeholder = { Text("ابحث عن أي مدينة أو دولة في العالم") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (isSearchingCities) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp),
                    )
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("city_search_input"),
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(combinedList, key = { "${it.countryCode}_${it.code}_${it.nameAr}_${it.latitude}" }) { city ->
                val isSelected = city.nameAr == selectedCityName
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primaryContainer
                            else Color.Transparent,
                        )
                        .clickable { onSelectCity(city) }
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Text(
                                text = city.code,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                        Column {
                            Text(
                                text = city.nameAr,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (city.countryNameAr.isNotBlank()) {
                                Text(
                                    text = city.countryNameAr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "محددة",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}
