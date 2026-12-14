package com.example.media

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ScreenShareState(
    val isActive: Boolean = false,
    val startedAtMillis: Long? = null,
    val captureWidth: Int = 0,
    val captureHeight: Int = 0,
    val statusMessage: String = "Screen share is standby. User consent required to start.",
    val lastError: String? = null,
    val lastFrameCapturedAt: Long? = null,
)

class ScreenShareSessionManager {
    private val _state = MutableStateFlow(ScreenShareState())
    val state: StateFlow<ScreenShareState> = _state.asStateFlow()

    @Volatile
    private var frameGrabber: (() -> ByteArray?)? = null

    @Volatile
    private var stopHandler: (() -> Unit)? = null

    fun markSessionActive(
        width: Int,
        height: Int,
        onGrabFrame: () -> ByteArray?,
        onStopRequested: () -> Unit,
    ) {
        frameGrabber = onGrabFrame
        stopHandler = onStopRequested
        _state.value = ScreenShareState(
            isActive = true,
            startedAtMillis = System.currentTimeMillis(),
            captureWidth = width,
            captureHeight = height,
            statusMessage = "Live MediaProjection active (${width}x${height}).",
            lastError = null,
        )
    }

    fun updateDimensions(width: Int, height: Int) {
        val current = _state.value
        if (current.isActive) {
            _state.value = current.copy(
                captureWidth = width,
                captureHeight = height,
                statusMessage = "Live MediaProjection active (${width}x${height}).",
            )
        }
    }

    fun captureCurrentFrameJpeg(): ByteArray? {
        val bytes = frameGrabber?.invoke()
        if (bytes != null) {
            _state.value = _state.value.copy(lastFrameCapturedAt = System.currentTimeMillis())
        }
        return bytes
    }

    fun requestStop() {
        stopHandler?.invoke()
        markSessionStopped("Screen sharing stopped.")
    }

    fun markSessionStopped(reason: String = "Screen share stopped.") {
        frameGrabber = null
        stopHandler = null
        _state.value = ScreenShareState(
            isActive = false,
            statusMessage = reason,
            lastError = null,
        )
    }

    fun markSessionError(error: String) {
        frameGrabber = null
        stopHandler = null
        _state.value = ScreenShareState(
            isActive = false,
            statusMessage = "Screen share inactive.",
            lastError = error,
        )
    }
}
