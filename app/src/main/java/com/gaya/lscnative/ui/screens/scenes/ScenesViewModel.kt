package com.gaya.lscnative.ui.screens.scenes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gaya.lscnative.R
import com.gaya.lscnative.core.model.Scene
import com.gaya.lscnative.data.SceneRepository
import com.gaya.lscnative.ui.components.SnackbarMessage
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ScenesViewModel(private val sceneRepository: SceneRepository) : ViewModel() {

    private val messages = Channel<SnackbarMessage>(Channel.BUFFERED)
    val uiMessages: Flow<SnackbarMessage> = messages.receiveAsFlow()

    val scenes: StateFlow<List<Scene>> = sceneRepository.scenes
        .map { scenes -> scenes.sortedBy { scene -> scene.name.lowercase() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun runScene(scene: Scene) {
        viewModelScope.launch {
            sceneRepository.runScene(scene.id).fold(
                onSuccess = { count ->
                    messages.send(
                        SnackbarMessage(
                            resId = R.plurals.scene_ran,
                            args = listOf(count),
                            quantity = count,
                        ),
                    )
                },
                onFailure = { error ->
                    messages.send(
                        SnackbarMessage(R.string.scene_failed, listOf(error.message ?: "")),
                    )
                },
            )
        }
    }
}
