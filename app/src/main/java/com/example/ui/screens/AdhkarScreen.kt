package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AdhkarData
import com.example.model.DhikrCategory
import com.example.model.DhikrItem
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary

@Composable
fun AdhkarScreen(
    totalTasbih: Int,
    onIncrementTotal: () -> Unit,
    onResetTotal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    var selectedCategory by remember { mutableStateOf(DhikrCategory.MORNING) }
    var tasbihSession by remember { mutableIntStateOf(0) }
    var tasbihTarget by remember { mutableIntStateOf(33) }
    val itemProgress = remember { mutableStateMapOf<String, Int>() }

    val filtered = remember(selectedCategory) {
        AdhkarData.ALL.filter { it.category == selectedCategory }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "الأذكار والمسبحة",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "حصن المسلم اليومي ومسبحة إلكترونية تفاعلية",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Interactive Digital Tasbih Card
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = EmeraldDeep),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text(
                                    text = "المسبحة الإلكترونية",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = BrassGoldBright,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "المجموع الكلي: $totalTasbih",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.8f),
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                listOf(33, 99, 100).forEach { target ->
                                    val selected = tasbihTarget == target
                                    Surface(
                                        onClick = { tasbihTarget = target },
                                        shape = RoundedCornerShape(50),
                                        color = if (selected) BrassGoldBright else Color.White.copy(alpha = 0.14f),
                                    ) {
                                        Text(
                                            text = target.toString(),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) EmeraldDeep else Color.White,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        tasbihSession = 0
                                        onResetTotal()
                                    },
                                    modifier = Modifier.testTag("tasbih_reset_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "تصفير المسبحة",
                                        tint = Color.White.copy(alpha = 0.85f),
                                    )
                                }
                            }
                        }

                        // Circular tactile tap counter
                        val progress = ((tasbihSession % tasbihTarget).toFloat() / tasbihTarget.toFloat())
                        Box(
                            modifier = Modifier
                                .size(144.dp)
                                .clip(CircleShape)
                                .clickable {
                                    tasbihSession++
                                    onIncrementTotal()
                                    val hitGoal = tasbihSession % tasbihTarget == 0
                                    haptics.performHapticFeedback(
                                        if (hitGoal) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove,
                                    )
                                }
                                .testTag("tasbih_tap_button"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val stroke = 8.dp.toPx()
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.15f),
                                    style = Stroke(width = stroke),
                                )
                                drawArc(
                                    color = BrassGoldBright,
                                    startAngle = -90f,
                                    sweepAngle = progress * 360f,
                                    useCenter = false,
                                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = tasbihSession.toString(),
                                    style = MaterialTheme.typography.displayMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "اضغط للتسبيح",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BrassGoldBright,
                                )
                            }
                        }
                    }
                }
            }

            // Category Filter Chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(DhikrCategory.entries) { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                            label = { Text(category.labelAr) },
                            modifier = Modifier.testTag("dhikr_cat_${category.name.lowercase()}"),
                        )
                    }
                }
            }

            // Adhkar Cards
            items(filtered, key = { it.id }) { item ->
                val count = itemProgress[item.id] ?: 0
                DhikrCard(
                    item = item,
                    currentCount = count,
                    onTap = {
                        if (count < item.targetCount) {
                            val next = count + 1
                            itemProgress[item.id] = next
                            onIncrementTotal()
                            haptics.performHapticFeedback(
                                if (next == item.targetCount) HapticFeedbackType.LongPress
                                else HapticFeedbackType.TextHandleMove,
                            )
                        }
                    },
                    onReset = { itemProgress[item.id] = 0 },
                )
            }
        }
    }
}

@Composable
private fun DhikrCard(
    item: DhikrItem,
    currentCount: Int,
    onTap: () -> Unit,
    onReset: () -> Unit,
) {
    val completed = currentCount >= item.targetCount
    val progress = (currentCount.toFloat() / item.targetCount.toFloat()).coerceIn(0f, 1f)

    Card(
        onClick = onTap,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (completed) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surface,
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (completed) EmeraldPrimary else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dhikr_card_${item.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = item.text,
                fontFamily = AmiriFontFamily,
                fontSize = 23.sp,
                lineHeight = 38.sp,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Right,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = item.benefit,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LinearProgressIndicator(
                progress = { progress },
                color = if (completed) EmeraldPrimary else BrassGold,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(50)),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (completed) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "مكتمل",
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(
                        text = "$currentCount / ${item.targetCount}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (completed) EmeraldPrimary else MaterialTheme.colorScheme.onSurface,
                    )
                }

                if (currentCount > 0) {
                    IconButton(onClick = onReset) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "إعادة",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}
