package com.gaya.lscnative.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource

private val Height = ButtonDefaults.MediumContainerHeight

@Composable
fun MediumButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tonal: Boolean = false,
    @DrawableRes icon: Int? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val body: @Composable RowScope.() -> Unit = {
        if (icon != null) {
            Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(ButtonDefaults.iconSizeFor(Height)))
            Spacer(Modifier.width(ButtonDefaults.iconSpacingFor(Height)))
        }
        ProvideTextStyle(ButtonDefaults.textStyleFor(Height)) { content() }
    }
    if (tonal) {
        FilledTonalButton(
            onClick = onClick,
            modifier = modifier.heightIn(min = Height),
            enabled = enabled,
            shapes = ButtonDefaults.shapesFor(Height),
            contentPadding = ButtonDefaults.contentPaddingFor(Height),
            content = body,
        )
    } else {
        Button(
            onClick = onClick,
            modifier = modifier.heightIn(min = Height),
            enabled = enabled,
            shapes = ButtonDefaults.shapesFor(Height),
            contentPadding = ButtonDefaults.contentPaddingFor(Height),
            content = body,
        )
    }
}
