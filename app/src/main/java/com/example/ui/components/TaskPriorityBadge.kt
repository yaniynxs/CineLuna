package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.TaskPriority

/**
 * Color styling definition for task priority badges.
 */
data class PriorityBadgeColors(
    val label: String,
    val icon: ImageVector,
    val containerColor: Color,
    val contentColor: Color,
    val borderColor: Color
)

/**
 * Resolves color palette and icon for each priority level (Low, Medium, High).
 */
@Composable
fun getPriorityBadgeColors(priority: TaskPriority, isCompleted: Boolean = false): PriorityBadgeColors {
    val alphaFactor = if (isCompleted) 0.55f else 1f
    val isDark = MaterialTheme.colorScheme.background.run {
        // Simple luminance estimate: if surface is dark, adjust tone
        (red * 0.299 + green * 0.587 + blue * 0.114) < 0.5
    }

    return when (priority) {
        TaskPriority.HIGH -> PriorityBadgeColors(
            label = "High",
            icon = Icons.Default.PriorityHigh,
            containerColor = if (isDark) Color(0xFF561E1A).copy(alpha = alphaFactor) else Color(0xFFFFDAD6).copy(alpha = alphaFactor),
            contentColor = if (isDark) Color(0xFFFFB4AB).copy(alpha = alphaFactor) else Color(0xFFBA1A1A).copy(alpha = alphaFactor),
            borderColor = if (isDark) Color(0xFFFF5449).copy(alpha = 0.5f * alphaFactor) else Color(0xFFFF897D).copy(alpha = 0.6f * alphaFactor)
        )
        TaskPriority.MEDIUM -> PriorityBadgeColors(
            label = "Medium",
            icon = Icons.Default.Remove,
            containerColor = if (isDark) Color(0xFF4A3900).copy(alpha = alphaFactor) else Color(0xFFFFF3CD).copy(alpha = alphaFactor),
            contentColor = if (isDark) Color(0xFFFFE082).copy(alpha = alphaFactor) else Color(0xFF855300).copy(alpha = alphaFactor),
            borderColor = if (isDark) Color(0xFFFFCA28).copy(alpha = 0.5f * alphaFactor) else Color(0xFFF59E0B).copy(alpha = 0.6f * alphaFactor)
        )
        TaskPriority.LOW -> PriorityBadgeColors(
            label = "Low",
            icon = Icons.Default.KeyboardArrowDown,
            containerColor = if (isDark) Color(0xFF143E2E).copy(alpha = alphaFactor) else Color(0xFFD1E7DD).copy(alpha = alphaFactor),
            contentColor = if (isDark) Color(0xFFA7F3D0).copy(alpha = alphaFactor) else Color(0xFF0F5132).copy(alpha = alphaFactor),
            borderColor = if (isDark) Color(0xFF34D399).copy(alpha = 0.5f * alphaFactor) else Color(0xFF10B981).copy(alpha = 0.6f * alphaFactor)
        )
    }
}

/**
 * Visual color-coded badge displaying the priority of a task (Low, Medium, High).
 * Meets accessibility contrast standards with icon indicator, clear typography, and subtle border.
 */
@Composable
fun TaskPriorityBadge(
    priority: TaskPriority,
    modifier: Modifier = Modifier,
    isCompleted: Boolean = false
) {
    val style = getPriorityBadgeColors(priority, isCompleted)

    Surface(
        shape = RoundedCornerShape(6.dp),
        color = style.containerColor,
        border = BorderStroke(1.dp, style.borderColor),
        modifier = modifier.testTag("priority_badge_${style.label.lowercase()}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Icon(
                imageVector = style.icon,
                contentDescription = "${style.label} Priority",
                tint = style.contentColor,
                modifier = Modifier.size(11.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = style.label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = style.contentColor,
                fontSize = 10.sp
            )
        }
    }
}

@Composable
fun TaskPriorityBadge(
    priorityInt: Int,
    modifier: Modifier = Modifier,
    isCompleted: Boolean = false
) {
    TaskPriorityBadge(
        priority = TaskPriority.fromLevel(priorityInt),
        modifier = modifier,
        isCompleted = isCompleted
    )
}

@Composable
fun TaskPriorityBadge(
    priorityLevel: String?,
    modifier: Modifier = Modifier,
    isCompleted: Boolean = false
) {
    TaskPriorityBadge(
        priority = TaskPriority.fromString(priorityLevel),
        modifier = modifier,
        isCompleted = isCompleted
    )
}
