package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PrayerCalculator
import com.example.model.LocationSource
import com.example.sensors.CompassReading
import com.example.ui.HomeUiState
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldMedium
import com.example.ui.theme.EmeraldPrimary
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun QiblaScreen(
    homeState: HomeUiState,
    compass: CompassReading,
    onPermissionResult: (Boolean) -> Unit,
    onRefreshGps: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val qiblaBearing = homeState.qiblaBearingDegrees.toFloat()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { results ->
        val granted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        onPermissionResult(granted)
    }

    val diffRaw = ((qiblaBearing - compass.azimuthDegrees) % 360f + 540f) % 360f - 180f
    val isAligned = compass.hasSensor && abs(diffRaw) <= 5f

    var wasAligned by remember { mutableStateOf(false) }
    LaunchedEffect(isAligned) {
        if (isAligned && !wasAligned) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        wasAligned = isAligned
    }

    val dialRotation by animateFloatAsState(
        targetValue = if (compass.hasSensor) -compass.azimuthDegrees else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "compass_dial",
    )

    val alignmentTint by animateColorAsState(
        targetValue = if (isAligned) EmeraldMedium else BrassGold,
        label = "qibla_alignment_tint",
    )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.Start,
            ) {
                Text(
                    text = "اتجاه القبلة",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "${homeState.location.cityName} • المسافة إلى الكعبة ${homeState.distanceToKaabaKm.roundToInt()} كم",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Alignment Status Pill
            Surface(
                shape = RoundedCornerShape(50),
                color = if (isAligned) EmeraldPrimary else MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, alignmentTint.copy(alpha = 0.6f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (isAligned) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = BrassGoldBright,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(
                        text = when {
                            !compass.hasSensor -> "بوصلة الجهاز غير متوفرة — اتجاه القبلة ${qiblaBearing.roundToInt()}° من الشمال"
                            isAligned -> "أنت الآن متجه نحو القبلة المشرفة"
                            diffRaw > 0 -> "أدر الهاتف ${abs(diffRaw).roundToInt()}° لليمين"
                            else -> "أدر الهاتف ${abs(diffRaw).roundToInt()}° لليسار"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isAligned) Color.White else MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            // Luxury Brass & Emerald Compass Dial
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.86f)
                    .aspectRatio(1f),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = size.minDimension / 2f - 10.dp.toPx()

                    // Outer decorative brass ring
                    drawCircle(
                        color = if (isAligned) EmeraldMedium else BrassGold,
                        radius = radius,
                        center = center,
                        style = Stroke(width = if (isAligned) 7.dp.toPx() else 4.dp.toPx()),
                    )
                    // Deep emerald face
                    drawCircle(
                        color = EmeraldDeep,
                        radius = radius - 8.dp.toPx(),
                        center = center,
                    )
                    // Inner subtle brass ring
                    drawCircle(
                        color = BrassGoldBright.copy(alpha = 0.25f),
                        radius = radius * 0.72f,
                        center = center,
                        style = Stroke(width = 1.5.dp.toPx()),
                    )

                    // Fixed top indicator notch (phone pointing direction)
                    val notchPath = Path().apply {
                        moveTo(center.x, center.y - radius - 8.dp.toPx())
                        lineTo(center.x - 9.dp.toPx(), center.y - radius + 10.dp.toPx())
                        lineTo(center.x + 9.dp.toPx(), center.y - radius + 10.dp.toPx())
                        close()
                    }
                    drawPath(notchPath, color = BrassGoldBright)

                    // Rotating dial marks & Qibla arrow
                    rotate(degrees = dialRotation, pivot = center) {
                        for (deg in 0 until 360 step 15) {
                            val rad = (deg - 90) * PI / 180.0
                            val isMajor = deg % 90 == 0
                            val innerR = radius * if (isMajor) 0.78f else 0.87f
                            val outerR = radius * 0.93f
                            drawLine(
                                color = if (deg == 0) Color(0xFFE57373)
                                else if (isMajor) BrassGoldBright
                                else Color.White.copy(alpha = 0.35f),
                                start = Offset(
                                    center.x + (innerR * cos(rad)).toFloat(),
                                    center.y + (innerR * sin(rad)).toFloat(),
                                ),
                                end = Offset(
                                    center.x + (outerR * cos(rad)).toFloat(),
                                    center.y + (outerR * sin(rad)).toFloat(),
                                ),
                                strokeWidth = if (isMajor) 3.dp.toPx() else 1.5.dp.toPx(),
                            )
                        }

                        // Qibla needle locked to exact great-circle bearing from real GPS
                        rotate(degrees = qiblaBearing, pivot = center) {
                            val needlePath = Path().apply {
                                moveTo(center.x, center.y - radius * 0.72f)
                                lineTo(center.x - 13.dp.toPx(), center.y + 12.dp.toPx())
                                lineTo(center.x, center.y - 4.dp.toPx())
                                lineTo(center.x + 13.dp.toPx(), center.y + 12.dp.toPx())
                                close()
                            }
                            drawPath(
                                path = needlePath,
                                color = if (isAligned) Color(0xFF5CE1A8) else BrassGoldBright,
                            )

                            // Kaaba icon square at arrow tip
                            val kaabaCenter = Offset(center.x, center.y - radius * 0.76f)
                            drawRect(
                                color = Color(0xFF141414),
                                topLeft = Offset(kaabaCenter.x - 9.dp.toPx(), kaabaCenter.y - 9.dp.toPx()),
                                size = androidx.compose.ui.geometry.Size(18.dp.toPx(), 18.dp.toPx()),
                            )
                            drawRect(
                                color = BrassGoldBright,
                                topLeft = Offset(kaabaCenter.x - 9.dp.toPx(), kaabaCenter.y - 5.dp.toPx()),
                                size = androidx.compose.ui.geometry.Size(18.dp.toPx(), 3.dp.toPx()),
                            )
                        }
                    }

                    // Center pivot dot
                    drawCircle(color = BrassGoldBright, radius = 6.dp.toPx(), center = center)
                }

                // Subtle N marker overlay inside center bottom
                Column(
                    modifier = Modifier.align(Alignment.Center).padding(top = 86.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "${qiblaBearing.roundToInt()}°",
                        fontFamily = AmiriFontFamily,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = BrassGoldBright,
                    )
                    Text(
                        text = "زاوية القبلة",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f),
                    )
                }
            }

            // GPS Info Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GpsFixed,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = when (homeState.location.source) {
                                    LocationSource.GPS_LIVE -> "الموقع الحالي"
                                    LocationSource.GPS_LAST_KNOWN -> "آخر موقع محفوظ"
                                    LocationSource.MANUAL_CITY -> homeState.location.regionName.ifBlank { "الموقع المختار" }
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    Text(
                        text = PrayerCalculator.formatCoordinates(
                            homeState.location.latitude,
                            homeState.location.longitude,
                            decimals = 5,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Button(
                        onClick = {
                            if (homeState.locationPermissionGranted) {
                                onRefreshGps()
                            } else {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION,
                                    ),
                                )
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("qibla_refresh_gps_button"),
                    ) {
                        if (homeState.isLocatingGps) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp),
                            )
                        } else {
                            Icon(Icons.Rounded.MyLocation, contentDescription = null)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("تحديث الموقع")
                    }
                }
            }

            Text(
                text = "ضع الهاتف بشكل مستوٍ وأبعده عن المعادن والمغناطيس لضمان أعلى دقة للبوصلة.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
