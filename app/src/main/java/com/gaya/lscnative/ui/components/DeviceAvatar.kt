package com.gaya.lscnative.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toPath
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import app.kit.theme.readableOn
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

@DrawableRes
fun categoryIcon(category: DeviceCategory): Int = when (category) {
    DeviceCategory.LIGHT -> R.drawable.ic_lightbulb
    DeviceCategory.PLUG -> R.drawable.ic_power
    DeviceCategory.STRIP -> R.drawable.ic_lightstrip
    DeviceCategory.SENSOR -> R.drawable.ic_sensors
    DeviceCategory.CAMERA -> R.drawable.ic_videocam
    DeviceCategory.OTHER -> R.drawable.ic_devices_other
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private fun categoryShape(category: DeviceCategory): RoundedPolygon = when (category) {
    DeviceCategory.LIGHT -> MaterialShapes.Sunny
    DeviceCategory.PLUG -> MaterialShapes.Cookie4Sided
    DeviceCategory.STRIP -> MaterialShapes.Pill
    else -> MaterialShapes.Clover4Leaf
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DeviceAvatar(
    category: DeviceCategory,
    on: Boolean,
    online: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    lamp: Color? = null,
) {
    val lit = on && online
    val morph = remember(category) { Morph(MaterialShapes.Circle, categoryShape(category)) }
    val bloom by animateFloatAsState(
        targetValue = if (lit) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "avatarBloom",
    )
    val scheme = MaterialTheme.colorScheme
    val container by animateColorAsState(
        targetValue = when {
            !lit -> scheme.surfaceContainerHighest
            lamp != null -> lamp
            else -> scheme.primary
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "avatarContainer",
    )
    val content = when {
        !lit -> scheme.onSurfaceVariant
        lamp != null -> readableOn(container)
        else -> scheme.onPrimary
    }
    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                shape = MorphShape(morph, bloom)
                clip = true
            }
            .drawBehind { drawRect(container) },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(categoryIcon(category)),
            contentDescription = null,
            tint = content,
            modifier = Modifier
                .size(size * 0.5f)
                .alpha(if (online) 1f else 0.38f),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ShapeTile(
    polygon: RoundedPolygon,
    @DrawableRes icon: Int,
    container: Color,
    modifier: Modifier = Modifier,
    size: Dp = 72.dp,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(polygon.toShape())
            .background(container),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = readableOn(container),
            modifier = Modifier.size(size * 0.4f),
        )
    }
}

private class MorphShape(private val morph: Morph, private val progress: Float) : Shape {
    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val path = morph.toPath(progress)
        path.transform(Matrix().apply { scale(x = size.width, y = size.height) })
        path.translate(size.center - path.getBounds().center)
        return Outline.Generic(path)
    }
}
