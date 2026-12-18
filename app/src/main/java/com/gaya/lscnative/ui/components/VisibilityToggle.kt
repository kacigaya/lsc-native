package com.gaya.lscnative.ui.components

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.gaya.lscnative.R

@Composable
fun VisibilityToggle(visible: Boolean, onToggle: () -> Unit) {
    val state = stringResource(if (visible) R.string.state_shown else R.string.state_hidden)
    IconButton(
        onClick = onToggle,
        modifier = Modifier.semantics { stateDescription = state },
    ) {
        Icon(
            painterResource(if (visible) R.drawable.ic_visibility_off else R.drawable.ic_visibility),
            contentDescription = stringResource(if (visible) R.string.action_hide else R.string.action_show),
        )
    }
}
