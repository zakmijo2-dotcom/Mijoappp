package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DeviceAction
import com.example.model.StepExecutionStatus
import com.example.model.StepResult
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess

@Composable
fun StepItemCard(
    stepIndex: Int,
    action: DeviceAction,
    stepResult: StepResult?,
    isCurrentExecuting: Boolean,
    modifier: Modifier = Modifier
) {
    val status = stepResult?.status ?: if (isCurrentExecuting) StepExecutionStatus.RUNNING else StepExecutionStatus.PENDING

    val (actionTitle, actionDetail, actionIcon) = when (action) {
        is DeviceAction.OpenApp ->
            Triple("فتح تطبيق", action.packageName, Icons.Default.Apps)
        is DeviceAction.ClickText ->
            Triple("الضغط على عنصر", "\"${action.text}\"", Icons.Default.Mouse)
        is DeviceAction.TypeText ->
            Triple("كتابة نص", "\"${action.text}\"", Icons.Default.Edit)
        is DeviceAction.Swipe ->
            Triple("تمرير على الشاشة", "الاتجاه: ${action.direction}", Icons.Default.KeyboardArrowDown)
        is DeviceAction.PressBack ->
            Triple("رجوع للخلف", "الرجوع للشاشة السابقة", Icons.AutoMirrored.Filled.ArrowBack)
        is DeviceAction.TakeScreenshot ->
            Triple("التقاط لقطة شاشة", "حفظ صورة شاشة الجهاز", Icons.Default.CameraAlt)
        is DeviceAction.OpenSettings ->
            Triple("فتح الإعدادات", action.settingsAction, Icons.Default.Settings)
        is DeviceAction.AskConfirmation ->
            Triple("طلب تأكيد أمني", action.reason, Icons.Default.Security)
    }

    val borderColor = when (status) {
        StepExecutionStatus.RUNNING -> MaterialTheme.colorScheme.primary
        StepExecutionStatus.SUCCESS -> StatusSuccess.copy(alpha = 0.5f)
        StepExecutionStatus.FAILED -> StatusError.copy(alpha = 0.5f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
    }

    val cardBg = when (status) {
        StepExecutionStatus.RUNNING -> MaterialTheme.colorScheme.primary.copy(alpha = 0.05f)
        StepExecutionStatus.SUCCESS -> StatusSuccess.copy(alpha = 0.04f)
        StepExecutionStatus.FAILED -> StatusError.copy(alpha = 0.06f)
        else -> MaterialTheme.colorScheme.surface
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(cardBg)
            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Status indicator or step number
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(
                    when (status) {
                        StepExecutionStatus.RUNNING -> MaterialTheme.colorScheme.primary
                        StepExecutionStatus.SUCCESS -> StatusSuccess
                        StepExecutionStatus.FAILED -> StatusError
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            when (status) {
                StepExecutionStatus.RUNNING -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                }
                StepExecutionStatus.SUCCESS -> {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Success",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
                StepExecutionStatus.FAILED -> {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Failed",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
                else -> {
                    Text(
                        text = "${stepIndex + 1}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        // Action icon
        Icon(
            imageVector = actionIcon,
            contentDescription = actionTitle,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )

        Spacer(modifier = Modifier.width(8.dp))

        // Details
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = actionTitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = actionDetail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
            if (stepResult?.message != null && (status == StepExecutionStatus.FAILED || status == StepExecutionStatus.SUCCESS)) {
                Text(
                    text = stepResult.message,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = if (status == StepExecutionStatus.FAILED) StatusError else StatusSuccess,
                    maxLines = 2
                )
            }
        }
    }
}
