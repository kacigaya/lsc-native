package com.gaya.lscnative.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.gaya.lscnative.R
import com.gaya.lscnative.core.model.DeviceCategory

@Composable
fun categoryLabel(category: DeviceCategory): String = stringResource(
    when (category) {
        DeviceCategory.PLUG -> R.string.category_plug
        DeviceCategory.LIGHT -> R.string.category_light
        DeviceCategory.STRIP -> R.string.category_strip
        DeviceCategory.SENSOR -> R.string.category_sensor
        DeviceCategory.CAMERA -> R.string.category_camera
        DeviceCategory.OTHER -> R.string.category_other
    },
)

@Composable
fun CategoryAvatar(category: DeviceCategory, modifier: Modifier = Modifier) {
    val label = categoryLabel(category)
    Box(
        modifier = modifier
            .size(40.dp)
            .background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = category.name.take(1),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}
