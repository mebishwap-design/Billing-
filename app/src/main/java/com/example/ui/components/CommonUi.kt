package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ExpiryStatus
import com.example.data.SyncStatus
import com.example.ui.theme.Amber
import com.example.ui.theme.AmberBorder
import com.example.ui.theme.AmberDark
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.Emerald
import com.example.ui.theme.EmeraldBorder
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RedBorder
import com.example.ui.theme.RedDanger
import com.example.ui.theme.RedSoft
import com.example.ui.theme.ScheduleHRose
import com.example.ui.theme.ScheduleHSoft
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate900

@Composable
fun PosSurfaceCard(
    modifier: Modifier = Modifier,
    borderColor: Color = Slate200,
    backgroundColor: Color = PureWhite,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 0.dp,
        content = content
    )
}

@Composable
fun StatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
    icon: ImageVector? = null,
    monospace: Boolean = false
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        border = borderColor?.let { BorderStroke(1.dp, it) }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = text,
                color = contentColor,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = if (monospace) JetBrainsMono else MaterialTheme.typography.labelMedium.fontFamily,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun VegIndicator(isVeg: Boolean, modifier: Modifier = Modifier) {
    val color = if (isVeg) Emerald else RedDanger
    Box(
        modifier = modifier
            .size(14.dp)
            .border(1.5.dp, color, RoundedCornerShape(3.dp)),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
    }
}

@Composable
fun ScheduleHBadge(modifier: Modifier = Modifier) {
    StatusPill(
        text = "Sch H · Rx",
        containerColor = ScheduleHSoft,
        contentColor = ScheduleHRose,
        borderColor = ScheduleHRose.copy(alpha = 0.25f),
        modifier = modifier
    )
}

@Composable
fun SyncStatusBadge(status: SyncStatus, modifier: Modifier = Modifier) {
    when (status) {
        SyncStatus.SYNCED -> StatusPill(
            text = "Synced",
            containerColor = EmeraldSoft,
            contentColor = EmeraldDark,
            borderColor = EmeraldBorder,
            icon = Icons.Rounded.CloudDone,
            modifier = modifier
        )
        SyncStatus.PENDING -> StatusPill(
            text = "Pending Sync",
            containerColor = AmberSoft,
            contentColor = AmberDark,
            borderColor = AmberBorder,
            icon = Icons.Rounded.CloudOff,
            modifier = modifier
        )
    }
}

@Composable
fun ExpiryBadge(expiryDisplay: String, status: ExpiryStatus, modifier: Modifier = Modifier) {
    when (status) {
        ExpiryStatus.EXPIRED -> StatusPill(
            text = "EXP $expiryDisplay",
            containerColor = RedSoft,
            contentColor = RedDanger,
            borderColor = RedBorder,
            icon = Icons.Rounded.Schedule,
            monospace = true,
            modifier = modifier
        )
        ExpiryStatus.NEAR_EXPIRY -> StatusPill(
            text = "EXP $expiryDisplay",
            containerColor = AmberSoft,
            contentColor = AmberDark,
            borderColor = AmberBorder,
            icon = Icons.Rounded.Schedule,
            monospace = true,
            modifier = modifier
        )
        ExpiryStatus.OK -> StatusPill(
            text = "Exp $expiryDisplay",
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = Slate500,
            monospace = true,
            modifier = modifier
        )
    }
}

@Composable
fun EmptyStateView(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(56.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = Slate900,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = Slate500,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun KeyValueRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = Slate900,
    labelColor: Color = Slate500,
    bold: Boolean = false,
    monospaceValue: Boolean = true
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            color = labelColor
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            fontFamily = if (monospaceValue) JetBrainsMono else MaterialTheme.typography.bodyMedium.fontFamily,
            color = valueColor
        )
    }
}
