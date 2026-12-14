package com.example.ui.screens

import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.media.CameraImageUtils
import com.example.ui.VexaraUiState
import com.example.ui.theme.AbyssalBlack
import com.example.ui.theme.BorderCyanGlow
import com.example.ui.theme.BorderVioletGlow
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyanCore
import com.example.ui.theme.HudGlassPanel
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.TextLavender
import com.example.ui.theme.TextMutedIndigo
import com.example.ui.theme.TextStarlight

@Composable
fun LiveCameraScreen(
    state: VexaraUiState,
    onRequestCameraPermission: () -> Unit,
    onCaptureAndAnalyze: (prompt: String, jpegBytes: ByteArray) -> Unit,
    onSpeakAnalysis: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var promptDraft by remember { mutableStateOf("") }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var isCapturing by remember { mutableStateOf(false) }

    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize(),
    ) {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp)
                .testTag("live_camera_panel"),
        ) {
            item {
                Text(
                    text = "Live Camera Vision",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextStarlight,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "CameraX লাইভ প্রিভিউ থেকে ছবি তুলে Gemini AI দিয়ে বিশ্লেষণ করুন",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextLavender,
                )
            }

            if (!state.permissionStatus.cameraHardwareAvailable) {
                item {
                    Surface(
                        color = HudGlassPanel,
                        border = BorderStroke(1.dp, CoralAlert),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = CoralAlert)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "এই ডিভাইসে ক্যামেরা হার্ডওয়্যার শনাক্ত হয়নি।",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextStarlight,
                            )
                        }
                    }
                }
            } else if (!state.permissionStatus.cameraGranted) {
                item {
                    Surface(
                        color = HudGlassPanel,
                        border = BorderStroke(1.dp, BorderCyanGlow),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(20.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Security,
                                contentDescription = null,
                                tint = CyanCore,
                                modifier = Modifier.size(40.dp),
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "ক্যামেরা অনুমতি প্রয়োজন",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextStarlight,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "লাইভ ক্যামেরা প্রিভিউ দেখতে এবং ছবি তুলে VEXARA দিয়ে বিশ্লেষণ করতে CAMERA অনুমতি দিন।",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextLavender,
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = onRequestCameraPermission,
                                colors = ButtonDefaults.buttonColors(containerColor = CyanCore, contentColor = AbyssalBlack),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("grant_camera_permission_button"),
                            ) {
                                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Grant Camera Permission")
                            }
                        }
                    }
                }
            } else {
                item {
                    val previewView = remember {
                        PreviewView(context).apply {
                            scaleType = PreviewView.ScaleType.FILL_CENTER
                        }
                    }

                    DisposableEffect(lifecycleOwner, lensFacing) {
                        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                        val executor = ContextCompat.getMainExecutor(context)
                        val listener = Runnable {
                            runCatching {
                                val provider = cameraProviderFuture.get()
                                val selector = CameraSelector.Builder()
                                    .requireLensFacing(lensFacing)
                                    .build()
                                val preview = Preview.Builder().build().also {
                                    it.surfaceProvider = previewView.surfaceProvider
                                }
                                provider.unbindAll()
                                provider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
                                cameraError = null
                            }.onFailure { err ->
                                cameraError = "Camera unavailable: ${err.localizedMessage ?: "Init failed"}"
                            }
                        }
                        cameraProviderFuture.addListener(listener, executor)
                        onDispose {
                            runCatching { cameraProviderFuture.get().unbindAll() }
                        }
                    }

                    Surface(
                        color = HudGlassPanel,
                        border = BorderStroke(1.dp, BorderCyanGlow),
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(270.dp)
                                    .clip(RoundedCornerShape(16.dp)),
                            ) {
                                AndroidView(
                                    factory = { previewView },
                                    modifier = Modifier.fillMaxSize(),
                                )
                                Surface(
                                    color = AbyssalBlack.copy(alpha = 0.65f),
                                    border = BorderStroke(1.dp, NeonGreen),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(10.dp),
                                ) {
                                    Text(
                                        text = "LIVE CAMERAX HUD",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeonGreen,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                                            CameraSelector.LENS_FACING_FRONT
                                        } else {
                                            CameraSelector.LENS_FACING_BACK
                                        }
                                    },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("toggle_camera_lens_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Cameraswitch,
                                        contentDescription = "Switch front or back camera",
                                        tint = CyanCore,
                                    )
                                }
                            }

                            cameraError?.let { err ->
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(err, style = MaterialTheme.typography.labelSmall, color = CoralAlert)
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = promptDraft,
                                onValueChange = { promptDraft = it },
                                label = { Text("ক্যামেরা সম্পর্কে প্রশ্ন লিখুন (Optional)") },
                                placeholder = { Text("যেমন: এই ছবিটা বাংলায় ব্যাখ্যা করো") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("camera_prompt_input"),
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    if (isCapturing || state.isSending) return@Button
                                    isCapturing = true
                                    cameraError = null
                                    imageCapture.takePicture(
                                        ContextCompat.getMainExecutor(context),
                                        object : ImageCapture.OnImageCapturedCallback() {
                                            override fun onCaptureSuccess(image: ImageProxy) {
                                                val jpeg = try {
                                                    CameraImageUtils.imageProxyToJpegBytes(image)
                                                } finally {
                                                    image.close()
                                                }
                                                isCapturing = false
                                                if (jpeg != null) {
                                                    onCaptureAndAnalyze(promptDraft, jpeg)
                                                } else {
                                                    cameraError = "Could not encode captured image."
                                                }
                                            }

                                            override fun onError(exception: ImageCaptureException) {
                                                isCapturing = false
                                                cameraError = "Capture failed: ${exception.message ?: "Unknown error"}"
                                            }
                                        },
                                    )
                                },
                                enabled = !isCapturing && !state.isSending,
                                colors = ButtonDefaults.buttonColors(containerColor = CyanCore, contentColor = AbyssalBlack),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("capture_analyze_camera_button"),
                            ) {
                                if (isCapturing || state.isSending) {
                                    CircularProgressIndicator(
                                        color = AbyssalBlack,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Analyzing with Gemini...")
                                } else {
                                    Icon(Icons.Rounded.CenterFocusStrong, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Capture & Analyze with VEXARA")
                                }
                            }
                        }
                    }
                }
            }

            state.lastVisionResult?.takeIf { it.sourceLabel == "Live Camera" }?.let { result ->
                item {
                    VisionResultCard(
                        title = "Camera Analysis Result",
                        prompt = result.prompt,
                        response = result.response,
                        jpegBytes = result.jpegBytes,
                        modelUsed = result.modelUsed,
                        isError = result.isError,
                        onSpeak = { onSpeakAnalysis(result.response) },
                    )
                }
            }
        }
    }
}

@Composable
internal fun VisionResultCard(
    title: String,
    prompt: String,
    response: String,
    jpegBytes: ByteArray,
    modelUsed: String?,
    isError: Boolean,
    onSpeak: () -> Unit,
) {
    val thumb = remember(jpegBytes) { CameraImageUtils.decodeThumbnail(jpegBytes) }

    Surface(
        color = HudGlassPanel,
        border = BorderStroke(1.dp, if (isError) CoralAlert else NeonGreen.copy(alpha = 0.6f)),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("vision_result_card"),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isError) CoralAlert else NeonGreen,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                if (!isError) {
                    IconButton(onClick = onSpeak, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Speak analysis",
                            tint = CyanCore,
                        )
                    }
                }
            }
            if (thumb != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Image(
                    bitmap = thumb.asImageBitmap(),
                    contentDescription = "Captured frame preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(12.dp)),
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Prompt: $prompt",
                style = MaterialTheme.typography.labelSmall,
                color = TextMutedIndigo,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = response,
                style = MaterialTheme.typography.bodyMedium,
                color = TextStarlight,
            )
            modelUsed?.let { model ->
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Model: $model",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanCore,
                )
            }
        }
    }
}
