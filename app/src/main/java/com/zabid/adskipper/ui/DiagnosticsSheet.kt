package com.zabid.adskipper.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zabid.adskipper.data.ServiceRuntimeState
import com.zabid.adskipper.model.DiagnosticEvent
import com.zabid.adskipper.ui.components.LiquidPillButton
import com.zabid.adskipper.ui.theme.LiquidColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiagnosticsSheet(
    runtime: ServiceRuntimeState,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val timeFormatter = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xF00B1226),
        contentColor = LiquidColors.TextPrimary,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Live Activity Log",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = LiquidColors.TextPrimary
                    )
                    Text(
                        text = "Last 20 YouTube detection & action events",
                        fontSize = 12.sp,
                        color = LiquidColors.TextSecondary
                    )
                }
                LiquidPillButton(
                    text = "Clear",
                    icon = Icons.Rounded.DeleteSweep,
                    accentColor = LiquidColors.VioletGlow,
                    onClick = onClear
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusChip(
                    label = if (runtime.isServiceConnected) "Service Live" else "Service Offline",
                    color = if (runtime.isServiceConnected) LiquidColors.EmeraldActive else LiquidColors.AmberWarn
                )
                StatusChip(
                    label = if (runtime.isMutedByUs) "Audio Muted (Ad)" else "Audio Normal",
                    color = if (runtime.isMutedByUs) LiquidColors.CyanGlow else LiquidColors.SlatePaused
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (runtime.recentEvents.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(20.dp))
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No events yet. Open YouTube to see live detections.",
                        fontSize = 13.sp,
                        color = LiquidColors.TextSecondary
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(runtime.recentEvents) { event ->
                        DiagnosticEventRow(event = event, formatter = timeFormatter)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusChip(label: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = color
        )
    }
}

@Composable
private fun DiagnosticEventRow(
    event: DiagnosticEvent,
    formatter: SimpleDateFormat
) {
    val badgeColor = when (event.category) {
        "SKIP" -> LiquidColors.CyanGlow
        "AD" -> LiquidColors.VioletGlow
        "AUDIO" -> LiquidColors.EmeraldActive
        "SHORTS" -> LiquidColors.RoseAccent
        else -> LiquidColors.AmberWarn
    }
    val formattedTime = remember(event.timestampMs) {
        formatter.format(Date(event.timestampMs))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(badgeColor.copy(alpha = 0.20f))
                .padding(horizontal = 7.dp, vertical = 3.dp)
        ) {
            Text(
                text = event.category,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = badgeColor
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = event.message,
            fontSize = 13.sp,
            color = LiquidColors.TextPrimary,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = formattedTime,
            fontSize = 11.sp,
            color = LiquidColors.TextMuted
        )
    }
}
