package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AgentStatus
import com.example.ui.theme.StatusAnalyzing
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning

@Composable
fun StatusBadge(
    status: AgentStatus,
    modifier: Modifier = Modifier
) {
    val (bgColor, textColor, text, icon) = when (status) {
        AgentStatus.IDLE ->
            Tuple4(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant, "جاهز", Icons.Default.CheckCircle)
        AgentStatus.ANALYZING ->
            Tuple4(StatusAnalyzing.copy(alpha = 0.15f), StatusAnalyzing, "قيد التحليل", Icons.Default.Psychology)
        AgentStatus.AWAITING_CONFIRMATION ->
            Tuple4(StatusWarning.copy(alpha = 0.15f), StatusWarning, "بانتظار التأكيد", Icons.Default.HourglassTop)
        AgentStatus.EXECUTING ->
            Tuple4(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), MaterialTheme.colorScheme.primary, "قيد التنفيذ", Icons.Default.PlayCircle)
        AgentStatus.COMPLETED ->
            Tuple4(StatusSuccess.copy(alpha = 0.15f), StatusSuccess, "اكتمل بنجاح", Icons.Default.CheckCircle)
        AgentStatus.FAILED ->
            Tuple4(StatusError.copy(alpha = 0.15f), StatusError, "فشل التنفيذ", Icons.Default.Warning)
        AgentStatus.CANCELLED ->
            Tuple4(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant, "ملغي", Icons.Default.Cancel)
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = text,
            tint = textColor,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = text,
            color = textColor,
            fontSize = 11.sp,
            style = MaterialTheme.typography.labelSmall
        )
    }
}

private data class Tuple4<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
