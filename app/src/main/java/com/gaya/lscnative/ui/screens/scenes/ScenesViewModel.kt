package com.gaya.lscnative.ui.screens.scenes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gaya.lscnative.R
import com.gaya.lscnative.core.model.Scene
import com.gaya.lscnative.data.SceneRepository
import com.gaya.lscnative.ui.components.SnackbarMessage
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SceneRun { Running, Done }

data class ScenesUiState(
    val scenes: List<Scene> = emptyList(),
    val runs: Map<String, SceneRun> = emptyMap(),
)

class ScenesViewModel(private val sceneRepository: SceneRepository) : ViewModel() {

    private val messages = Channel<SnackbarMessage>(Channel.BUFFERED)
    val uiMessages: Flow<SnackbarMessage> = messages.receiveAsFlow()
    private val runs = MutableStateFlow<Map<String, SceneRun>>(emptyMap())

    val uiState: StateFlow<ScenesUiState> = combine(
        sceneRepository.scenes.map { scenes -> scenes.sortedBy { scene -> scene.name.lowercase() } },
        runs,
    ) { scenes, sceneRuns ->
        ScenesUiState(scenes = scenes, runs = sceneRuns)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ScenesUiState())

    fun runScene(scene: Scene) {
        if (runs.value[scene.id] == SceneRun.Running) return
        runs.update { current -> current + (scene.id to SceneRun.Running) }
        viewModelScope.launch {
            sceneRepository.runScene(scene.id).fold(
                onSuccess = { count ->
                    runs.update { current -> current + (scene.id to SceneRun.Done) }
                    messages.send(SnackbarMessage(R.plurals.scene_ran, listOf(count), count))
                    delay(DONE_MILLIS)
                },
                onFailure = { error ->
                    messages.send(SnackbarMessage(R.string.scene_failed, listOf(error.message ?: "")))
                },
            )
            runs.update { current -> current - scene.id }
        }
    }

    private companion object {
        const val DONE_MILLIS = 1_500L
    }
}
