package com.nguyenbaolong.myapplication.feature.stats.presentation

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.graphics.Color as AndroidColor
import android.graphics.Paint as AndroidPaint
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.nguyenbaolong.myapplication.core.ui.AppIcons
import com.nguyenbaolong.myapplication.core.ui.EffortMascot
import com.nguyenbaolong.myapplication.core.ui.MascotMood
import com.nguyenbaolong.myapplication.feature.journal.data.local.ActivityCategory
import com.nguyenbaolong.myapplication.feature.today.presentation.getCompanionStage
import com.nguyenbaolong.myapplication.ui.theme.LocalAppStrings
import com.nguyenbaolong.myapplication.ui.theme.MascotOrange
import com.nguyenbaolong.myapplication.ui.theme.withTabularNumbers
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class SummaryCardMode(val label: String) {
    WEEKLY("This Week"),
    MONTHLY("This Month"),
    DAILY_RECEIPT("Daily Receipt")
}

/**
 * Weekly, Monthly & Daily Effort Receipt Generator & Offline Share Dialog.
 */
@Composable
fun ActivitySummaryModal(
    state: StatsUiState,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    var selectedMode by remember { mutableStateOf(SummaryCardMode.DAILY_RECEIPT) }
    var isExporting by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.92f)
                .padding(vertical = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Action Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }

                    Text(
                        text = strings.shareCard,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(Modifier.size(40.dp))
                }

                Spacer(Modifier.height(8.dp))

                // 3-Mode Selector: This Week | This Month | Daily Receipt
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        SummaryCardMode.entries.forEach { mode ->
                            val isSelected = selectedMode == mode
                            val modeLabel = when (mode) {
                                SummaryCardMode.WEEKLY -> strings.filterWeek
                                SummaryCardMode.MONTHLY -> strings.filterAll
                                SummaryCardMode.DAILY_RECEIPT -> strings.dailyReceipt
                            }
                            Surface(
                                onClick = { selectedMode = mode },
                                shape = RoundedCornerShape(9.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.surface else Color.Transparent,
                                border = if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = modeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Live Preview Card
                when (selectedMode) {
                    SummaryCardMode.DAILY_RECEIPT -> DailyReceiptPreviewCard(state = state)
                    SummaryCardMode.WEEKLY -> SummaryPreviewCard(state = state, isWeekly = true)
                    SummaryCardMode.MONTHLY -> SummaryPreviewCard(state = state, isWeekly = false)
                }

                Spacer(Modifier.height(20.dp))

                // Action Buttons: Save to Gallery & Share Offline
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (!isExporting) {
                                isExporting = true
                                try {
                                    val bitmap = buildBitmapForMode(state, selectedMode)
                                    val saved = saveBitmapToGallery(context, bitmap)
                                    if (saved) {
                                        Toast.makeText(context, "Saved to Pictures/EffortLogs!", Toast.LENGTH_LONG).show()
                                    } else {
                                        Toast.makeText(context, "Could not save image.", Toast.LENGTH_SHORT).show()
                                    }
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Save failed: ${e.message}", Toast.LENGTH_SHORT).show()
                                } finally {
                                    isExporting = false
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = AppIcons.Download,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Save Image", fontWeight = FontWeight.Bold)
                        }
                    }

                    Button(
                        onClick = {
                            if (!isExporting) {
                                isExporting = true
                                try {
                                    val bitmap = buildBitmapForMode(state, selectedMode)
                                    shareBitmap(context, bitmap)
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Share failed: ${e.message}", Toast.LENGTH_SHORT).show()
                                } finally {
                                    isExporting = false
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.onSurface),
                        modifier = Modifier
                            .weight(1.2f)
                            .height(48.dp)
                    ) {
                        Icon(
                            Icons.Default.Share,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Share Offline", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.surface)
                    }
                }
            }
        }
    }
}

private fun buildBitmapForMode(state: StatsUiState, mode: SummaryCardMode): Bitmap = when (mode) {
    SummaryCardMode.DAILY_RECEIPT -> generateDailyReceiptBitmap(state)
    SummaryCardMode.WEEKLY -> generateSummaryBitmap(state, isWeekly = true)
    SummaryCardMode.MONTHLY -> generateSummaryBitmap(state, isWeekly = false)
}

@Composable
private fun DailyReceiptPreviewCard(state: StatsUiState) {
    val today = LocalDate.now()
    val dateLabel = today.format(DateTimeFormatter.ofPattern("EEE, MMM dd yyyy", Locale.US))
    val receiptId = "EL-${today.format(DateTimeFormatter.BASIC_ISO_DATE)}"
    val stage = remember(state.companionXp) { getCompanionStage(state.companionXp) }
    val hours = state.totalMinutesToday / 60
    val mins = state.totalMinutesToday % 60

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFFFAF8F3),
        border = BorderStroke(1.dp, Color(0xFFD6D0C4)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            EffortMascot(
                stageNumber = stage.stageNumber,
                mood = MascotMood.HAPPY,
                size = 56.dp,
                interactive = false,
                showSpeechBubbleOnTap = false
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = "EFFORT LOGS",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp,
                letterSpacing = 2.sp,
                color = Color(0xFF18181B)
            )
            Text(
                text = "DAILY EFFORT RECEIPT • #$receiptId",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = Color(0xFF71717A)
            )
            Text(
                text = dateLabel.uppercase(Locale.US),
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = Color(0xFF71717A)
            )

            Spacer(Modifier.height(10.dp))
            Text(
                text = "----------------------------------------",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                maxLines = 1,
                color = Color(0xFFA1A1AA)
            )
            Spacer(Modifier.height(8.dp))

            // Itemized Today Efforts
            if (state.todayReceiptItems.isEmpty()) {
                Text(
                    text = "NO COMPLETED ITEMS YET TODAY",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = Color(0xFF71717A),
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    state.todayReceiptItems.take(6).forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "• ${item.title}",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = Color(0xFF18181B),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = item.rightMeta,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = Color(0xFF52525B)
                            )
                        }
                    }
                    if (state.todayReceiptItems.size > 6) {
                        Text(
                            text = "+ ${state.todayReceiptItems.size - 6} more items completed",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = Color(0xFF71717A)
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = "----------------------------------------",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                maxLines = 1,
                color = Color(0xFFA1A1AA)
            )
            Spacer(Modifier.height(8.dp))

            ReceiptTotalRow("TIME LOGGED", "${hours}h ${mins}m")
            ReceiptTotalRow("QUICK MOVES", "${state.todayQuickMovesCount}")
            ReceiptTotalRow("TOTAL XP", "${state.companionXp} XP")
            ReceiptTotalRow("BEST STREAK", "${state.bestStreakAcrossHabits} DAYS")

            Spacer(Modifier.height(12.dp))

            // Decorative barcode strip
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.height(24.dp)
            ) {
                val widths = listOf(2, 1, 3, 1, 2, 2, 1, 3, 1, 1, 2, 3, 1, 2, 1, 2, 3, 1, 2, 1, 3, 2)
                widths.forEach { w ->
                    Box(
                        modifier = Modifier
                            .width(w.dp)
                            .fillMaxHeight()
                            .background(Color(0xFF18181B))
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Text(
                text = "100% ON-DEVICE • WORTH EVERY MINUTE",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 0.8.sp,
                color = Color(0xFF52525B),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ReceiptTotalRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            color = Color(0xFF52525B)
        )
        Text(
            text = value,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = Color(0xFF18181B)
        )
    }
}

@Composable
private fun SummaryPreviewCard(
    state: StatsUiState,
    isWeekly: Boolean
) {
    val totalMins = if (isWeekly) state.totalMinutesThisWeek else state.totalMinutesThisMonth
    val hours = totalMins / 60
    val mins = totalMins % 60
    val taskPct = if (isWeekly) state.weekCompletionRate else state.todayCompletionRate
    val habitPct = state.habitConsistencyRate
    val bestStreak = state.bestStreakAcrossHabits

    val periodTitle = if (isWeekly) {
        "WEEKLY PERFORMANCE SUMMARY"
    } else {
        "MONTHLY PERFORMANCE SUMMARY"
    }

    val periodSubtitle = if (isWeekly) {
        LocalDate.now().format(DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.US))
    } else {
        LocalDate.now().format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US))
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF18181B),
        border = BorderStroke(1.dp, Color(0xFF27272A)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MascotOrange.copy(alpha = 0.22f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = AppIcons.Bolt,
                        contentDescription = null,
                        tint = MascotOrange,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "EFFORT LOGS",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.5.sp),
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFFED7AA)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = periodTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Text(
                text = periodSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFA1A1AA)
            )

            Spacer(Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SummaryStatTile(
                    icon = AppIcons.Done,
                    iconColor = Color(0xFF4ADE80),
                    value = "$taskPct%",
                    label = "Task Success",
                    modifier = Modifier.weight(1f)
                )
                SummaryStatTile(
                    icon = AppIcons.Habits,
                    iconColor = Color(0xFF818CF8),
                    value = "$habitPct%",
                    label = "Habit Consistency",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SummaryStatTile(
                    icon = AppIcons.Reminder,
                    iconColor = Color(0xFF60A5FA),
                    value = "${hours}h ${mins}m",
                    label = "Effort Logged",
                    modifier = Modifier.weight(1f)
                )
                SummaryStatTile(
                    icon = AppIcons.Streak,
                    iconColor = Color(0xFFFBBF24),
                    value = "${bestStreak}d",
                    label = "Top Streak",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = "100% On-Device Personal Effort Journal",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = Color(0xFF71717A)
            )
        }
    }
}

@Composable
private fun SummaryStatTile(
    icon: ImageVector,
    iconColor: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF27272A),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.withTabularNumbers(),
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFA1A1AA),
                maxLines = 1
            )
        }
    }
}

/**
 * Generates a crisp 1080×1350 minimalist thermal-receipt Canvas Bitmap for Daily Effort Receipt.
 * Features serrated zigzag top/bottom edges, Effy mascot stamp, monospace itemized lines,
 * totals block, decorative barcode, and "100% ON-DEVICE • WORTH EVERY MINUTE" footer.
 */
fun generateDailyReceiptBitmap(state: StatsUiState): Bitmap {
    val width = 1080
    val height = 1350
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    // Warm stone editorial backdrop
    canvas.drawColor(AndroidColor.parseColor("#E7E3DC"))

    val left = 110f
    val right = width - 110f
    val top = 80f
    val bottom = height - 80f
    val toothW = 28f
    val toothH = 16f

    // Build serrated zigzag thermal receipt paper path
    val paperPath = Path().apply {
        moveTo(left, top + toothH)
        var x = left
        while (x < right) {
            val mid = (x + toothW / 2f).coerceAtMost(right)
            val next = (x + toothW).coerceAtMost(right)
            lineTo(mid, top)
            lineTo(next, top + toothH)
            x += toothW
        }
        lineTo(right, bottom - toothH)
        x = right
        while (x > left) {
            val mid = (x - toothW / 2f).coerceAtLeast(left)
            val next = (x - toothW).coerceAtLeast(left)
            lineTo(mid, bottom)
            lineTo(next, bottom - toothH)
            x -= toothW
        }
        close()
    }

    // Subtle paper drop shadow
    val shadowPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(28, 24, 24, 27)
    }
    canvas.save()
    canvas.translate(0f, 10f)
    canvas.drawPath(paperPath, shadowPaint)
    canvas.restore()

    // Warm thermal paper fill
    val paperPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#FAF8F3")
    }
    canvas.drawPath(paperPath, paperPaint)

    // Vector Effy Mascot Stamp at top center
    drawCanvasMascotStamp(canvas, width / 2f, 195f, 44f)

    val titlePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#18181B")
        textSize = 44f
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        textAlign = AndroidPaint.Align.CENTER
    }
    val subPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#71717A")
        textSize = 24f
        typeface = Typeface.MONOSPACE
        textAlign = AndroidPaint.Align.CENTER
    }
    val today = LocalDate.now()
    val receiptId = "EL-${today.format(DateTimeFormatter.BASIC_ISO_DATE)}"
    val dateStr = today.format(DateTimeFormatter.ofPattern("EEE, MMM dd yyyy", Locale.US)).uppercase(Locale.US)

    canvas.drawText("EFFORT LOGS", width / 2f, 290f, titlePaint)
    canvas.drawText("DAILY EFFORT RECEIPT  #$receiptId", width / 2f, 330f, subPaint)
    canvas.drawText(dateStr, width / 2f, 364f, subPaint)

    // Dashed horizontal divider helper
    val dashPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#A1A1AA")
        strokeWidth = 3f
        pathEffect = DashPathEffect(floatArrayOf(12f, 10f), 0f)
    }
    val contentLeft = left + 56f
    val contentRight = right - 56f
    canvas.drawLine(contentLeft, 398f, contentRight, 398f, dashPaint)

    // Itemized Monospace Lines
    val itemLeftPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#18181B")
        textSize = 27f
        typeface = Typeface.MONOSPACE
        textAlign = AndroidPaint.Align.LEFT
    }
    val itemRightPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#52525B")
        textSize = 27f
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        textAlign = AndroidPaint.Align.RIGHT
    }

    var y = 452f
    if (state.todayReceiptItems.isEmpty()) {
        canvas.drawText("NO COMPLETED EFFORTS YET TODAY", width / 2f, y + 40f, subPaint)
        y += 110f
    } else {
        val visibleItems = state.todayReceiptItems.take(9)
        visibleItems.forEach { item ->
            val trimmed = if (item.title.length > 26) item.title.take(25) + "…" else item.title
            canvas.drawText("• $trimmed", contentLeft, y, itemLeftPaint)
            canvas.drawText(item.rightMeta, contentRight, y, itemRightPaint)
            y += 46f
        }
        if (state.todayReceiptItems.size > 9) {
            canvas.drawText(
                "+ ${state.todayReceiptItems.size - 9} MORE ITEMS COMPLETED",
                contentLeft,
                y,
                AndroidPaint(subPaint).apply { textAlign = AndroidPaint.Align.LEFT }
            )
            y += 42f
        }
    }

    val totalsTop = maxOf(y + 18f, 895f)
    canvas.drawLine(contentLeft, totalsTop, contentRight, totalsTop, dashPaint)

    val hours = state.totalMinutesToday / 60
    val mins = state.totalMinutesToday % 60
    val totalRows = listOf(
        "TIME LOGGED TODAY" to "${hours}h ${mins}m",
        "QUICK MOVES" to "${state.todayQuickMovesCount}",
        "COMPANION XP" to "${state.companionXp} XP",
        "BEST HABIT STREAK" to "${state.bestStreakAcrossHabits} DAYS"
    )

    var ty = totalsTop + 52f
    totalRows.forEach { (label, value) ->
        canvas.drawText(label, contentLeft, ty, itemRightPaint.apply { textAlign = AndroidPaint.Align.LEFT; color = AndroidColor.parseColor("#52525B") })
        canvas.drawText(value, contentRight, ty, itemRightPaint.apply { textAlign = AndroidPaint.Align.RIGHT; color = AndroidColor.parseColor("#18181B") })
        ty += 44f
    }

    // Decorative Barcode
    val barPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#18181B")
    }
    val barPattern = listOf(6, 3, 9, 3, 6, 6, 3, 9, 3, 3, 6, 9, 3, 6, 3, 6, 9, 3, 6, 3, 9, 6, 3, 6, 9, 3, 6)
    val totalBarW = barPattern.sum() + (barPattern.size - 1) * 5
    var bx = (width - totalBarW) / 2f
    val barTop = 1130f
    val barBottom = 1192f
    barPattern.forEach { bw ->
        canvas.drawRect(bx, barTop, bx + bw, barBottom, barPaint)
        bx += bw + 5f
    }

    // Footer tagline
    val footerPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#52525B")
        textSize = 24f
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        textAlign = AndroidPaint.Align.CENTER
    }
    canvas.drawText("100% ON-DEVICE • WORTH EVERY MINUTE", width / 2f, 1236f, footerPaint)

    return bitmap
}

/** Draws a crisp vector Effy mascot stamp onto Android Canvas for the thermal receipt. */
private fun drawCanvasMascotStamp(canvas: Canvas, cx: Float, cy: Float, r: Float) {
    val orangePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.parseColor("#F97316") }
    val creamPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.parseColor("#FFF7ED") }
    val inkPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.parseColor("#18181B") }
    val beakPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.parseColor("#FBBF24") }
    val leafPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.parseColor("#16A34A") }

    // Sprout stem & leaf
    canvas.drawCircle(cx - r * 0.18f, cy - r * 1.04f, r * 0.16f, leafPaint)
    canvas.drawCircle(cx + r * 0.18f, cy - r * 1.06f, r * 0.16f, leafPaint)
    // Body
    canvas.drawOval(RectF(cx - r * 0.92f, cy - r * 0.86f, cx + r * 0.92f, cy + r * 0.86f), orangePaint)
    // Cream face mask & belly
    canvas.drawCircle(cx - r * 0.26f, cy - r * 0.14f, r * 0.42f, creamPaint)
    canvas.drawCircle(cx + r * 0.26f, cy - r * 0.14f, r * 0.42f, creamPaint)
    canvas.drawOval(RectF(cx - r * 0.60f, cy - r * 0.08f, cx + r * 0.60f, cy + r * 0.78f), creamPaint)
    // Eyes
    canvas.drawCircle(cx - r * 0.28f, cy - r * 0.16f, r * 0.14f, inkPaint)
    canvas.drawCircle(cx + r * 0.28f, cy - r * 0.16f, r * 0.14f, inkPaint)
    // Beak
    val beak = Path().apply {
        moveTo(cx, cy - r * 0.10f)
        lineTo(cx - r * 0.14f, cy + r * 0.04f)
        lineTo(cx + r * 0.14f, cy + r * 0.04f)
        close()
    }
    canvas.drawPath(beak, beakPaint)
}

/**
 * Generates a crisp 1080×1350 bitmap for Weekly / Monthly Performance Summary.
 */
fun generateSummaryBitmap(state: StatsUiState, isWeekly: Boolean): Bitmap {
    val width = 1080
    val height = 1350
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val bgPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG)
    bgPaint.shader = LinearGradient(
        0f, 0f, width.toFloat(), height.toFloat(),
        intArrayOf(
            AndroidColor.parseColor("#18181B"),
            AndroidColor.parseColor("#27272A"),
            AndroidColor.parseColor("#18181B")
        ),
        null,
        Shader.TileMode.CLAMP
    )
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

    val badgePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#F97316")
    }
    canvas.drawRoundRect(RectF(width / 2f - 170f, 90f, width / 2f + 170f, 150f), 30f, 30f, badgePaint)

    val badgeTextPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.WHITE
        textSize = 28f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = AndroidPaint.Align.CENTER
    }
    canvas.drawText("EFFORT LOGS", width / 2f, 130f, badgeTextPaint)

    val titlePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.WHITE
        textSize = 52f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = AndroidPaint.Align.CENTER
    }
    val subPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#A1A1AA")
        textSize = 32f
        textAlign = AndroidPaint.Align.CENTER
    }

    val title = if (isWeekly) "WEEKLY PERFORMANCE" else "MONTHLY PERFORMANCE"
    val sub = if (isWeekly) {
        LocalDate.now().format(DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.US))
    } else {
        LocalDate.now().format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US))
    }
    canvas.drawText(title, width / 2f, 235f, titlePaint)
    canvas.drawText(sub, width / 2f, 288f, subPaint)

    val taskPct = if (isWeekly) state.weekCompletionRate else state.todayCompletionRate
    val habitPct = state.habitConsistencyRate
    val totalMins = if (isWeekly) state.totalMinutesThisWeek else state.totalMinutesThisMonth
    val hours = totalMins / 60
    val mins = totalMins % 60
    val streak = state.bestStreakAcrossHabits

    drawMetricBlock(canvas, 100f, 360f, 420f, 220f, "TASK SUCCESS", "$taskPct%", "Completed on schedule")
    drawMetricBlock(canvas, 560f, 360f, 420f, 220f, "HABIT CONSISTENCY", "$habitPct%", "Weekly target rate")
    drawMetricBlock(canvas, 100f, 620f, 420f, 220f, "EFFORT LOGGED", "${hours}h ${mins}m", "Focused activity time")
    drawMetricBlock(canvas, 560f, 620f, 420f, 220f, "TOP STREAK", "${streak}d", "Longest unbroken chain")

    val catBoxPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#27272A")
    }
    canvas.drawRoundRect(RectF(100f, 890f, width - 100f, 1140f), 32f, 32f, catBoxPaint)

    val catHeaderPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#A1A1AA")
        textSize = 26f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    canvas.drawText("TOP ACTIVITY HIGHLIGHTS", 145f, 945f, catHeaderPaint)

    val activeCats = if (isWeekly) state.categoryStats else state.categoryStatsMonth
    var yOffset = 1005f
    val rowPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.WHITE
        textSize = 30f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    if (activeCats.isEmpty()) {
        canvas.drawText("• Ready to log your next effort!", 145f, yOffset, rowPaint)
    } else {
        activeCats.take(3).forEach { stat ->
            val label = when (stat.category) {
                ActivityCategory.FITNESS -> "Fitness & Sports"
                ActivityCategory.STUDY -> "Study & Learning"
                ActivityCategory.WORK -> "Deep Work & Projects"
                ActivityCategory.PERSONAL -> "Personal & Wellness"
                ActivityCategory.OTHER -> "Other Activities"
            }
            canvas.drawText("• $label — ${stat.totalMinutes} mins", 145f, yOffset, rowPaint)
            yOffset += 46f
        }
    }

    val footerPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#71717A")
        textSize = 26f
        textAlign = AndroidPaint.Align.CENTER
    }
    canvas.drawText("100% On-Device Personal Effort Journal", width / 2f, 1260f, footerPaint)

    return bitmap
}

private fun drawMetricBlock(
    canvas: Canvas,
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    label: String,
    value: String,
    subtitle: String
) {
    val boxPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#27272A")
    }
    canvas.drawRoundRect(RectF(x, y, x + w, y + h), 32f, 32f, boxPaint)

    val labelPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#A1A1AA")
        textSize = 22f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = AndroidPaint.Align.CENTER
    }
    val valuePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.WHITE
        textSize = 68f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = AndroidPaint.Align.CENTER
    }
    val subPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#71717A")
        textSize = 20f
        textAlign = AndroidPaint.Align.CENTER
    }

    val cx = x + w / 2f
    canvas.drawText(label, cx, y + 52f, labelPaint)
    canvas.drawText(value, cx, y + 140f, valuePaint)
    canvas.drawText(subtitle, cx, y + 188f, subPaint)
}

/** Saves generated bitmap to device gallery under Pictures/EffortLogs. */
fun saveBitmapToGallery(context: Context, bitmap: Bitmap): Boolean {
    val filename = "EffortLogs_Summary_${System.currentTimeMillis()}.png"
    val contentValues = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
        put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/EffortLogs")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
    }
    val resolver = context.contentResolver
    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues) ?: return false
    resolver.openOutputStream(uri)?.use { out ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        contentValues.clear()
        contentValues.put(MediaStore.MediaColumns.IS_PENDING, 0)
        resolver.update(uri, contentValues, null, null)
    }
    return true
}

/** Shares generated bitmap offline via Android's native Intent.ACTION_SEND + FileProvider. */
fun shareBitmap(context: Context, bitmap: Bitmap) {
    val cachePath = File(context.cacheDir, "images")
    cachePath.mkdirs()
    val file = File(cachePath, "effort_summary_share.png")
    FileOutputStream(file).use { stream ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
    }

    val authority = "${context.packageName}.fileprovider"
    val uri = FileProvider.getUriForFile(context, authority, file)

    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, "My EffortLogs Daily Summary")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(shareIntent, "Share Effort Summary"))
}
