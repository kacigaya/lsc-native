package com.gaya.lscnative.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.kit.theme.Space
import com.gaya.lscnative.R

private val OnlineGreen = Color(0xFF43A047)
private val OfflineRed = Color(0xFFE53935)

@Composable
fun StatusDot(online: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(8.dp)
            .background(if (online) OnlineGreen else OfflineRed, CircleShape),
    )
}

@Composable
fun StatusChip(online: Boolean, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = if (online) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.errorContainer
        },
    ) {
        Row(
            modifier = Modifier.padding(start = Space.S12, top = Space.S8, end = Space.S16, bottom = Space.S8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StatusDot(online = online)
            Spacer(Modifier.width(Space.S8))
            Text(
                text = stringResource(if (online) R.string.device_online else R.string.device_offline),
                style = MaterialTheme.typography.labelLarge,
                color = if (online) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onErrorContainer
                },
            )
        }
    }
}
