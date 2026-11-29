package com.gaya.lscnative.ui.components

import androidx.annotation.StringRes
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.flow.Flow

data class SnackbarMessage(
    @StringRes val resId: Int,
    val args: List<Any> = emptyList(),
    val quantity: Int? = null,
)

@Composable
fun CollectSnackbarMessages(snackbarHostState: SnackbarHostState, messages: Flow<SnackbarMessage>) {
    val context = LocalContext.current
    LaunchedEffect(messages) {
        messages.collect { message ->
            val text = when {
                message.quantity != null -> context.resources.getQuantityString(
                    message.resId,
                    message.quantity,
                    *message.args.toTypedArray(),
                )
                message.args.isEmpty() -> context.getString(message.resId)
                else -> context.getString(message.resId, *message.args.toTypedArray())
            }
            snackbarHostState.showSnackbar(text)
        }
    }
}

@Composable
fun CollectCloseEvents(closeEvents: Flow<Unit>, onClose: () -> Unit) {
    LaunchedEffect(closeEvents) {
        closeEvents.collect { onClose() }
    }
}
