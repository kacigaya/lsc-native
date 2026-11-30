package com.gaya.lscnative.ui.components

import androidx.annotation.AnyRes
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalResources
import kotlinx.coroutines.flow.Flow

data class SnackbarMessage(
    @AnyRes val resId: Int,
    val args: List<Any> = emptyList(),
    val quantity: Int? = null,
)

@Composable
fun CollectSnackbarMessages(snackbarHostState: SnackbarHostState, messages: Flow<SnackbarMessage>) {
    val resources = LocalResources.current
    LaunchedEffect(messages, resources) {
        messages.collect { message ->
            val text = when {
                message.quantity != null -> resources.getQuantityString(
                    message.resId,
                    message.quantity,
                    *message.args.toTypedArray(),
                )
                message.args.isEmpty() -> resources.getString(message.resId)
                else -> resources.getString(message.resId, *message.args.toTypedArray())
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
