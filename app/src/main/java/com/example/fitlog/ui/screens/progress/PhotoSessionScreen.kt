package com.example.fitlog.ui.screens.progress

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.fitlog.R
import com.example.fitlog.data.local.PoseType
import com.example.fitlog.data.local.ProgressPhoto
import com.example.fitlog.data.photo.PhotoStorageManager
import com.example.fitlog.data.photo.PoseAlignmentStatus
import com.example.fitlog.data.photo.PoseMatcher
import com.example.fitlog.data.photo.PoseSignature
import com.example.fitlog.data.repository.PhotoRepository
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicReference

@Composable
fun PhotoSessionScreen(
    photoRepository: PhotoRepository,
    storageManager: PhotoStorageManager,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPermission = granted }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasAudioPermission = granted }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    if (!hasCameraPermission) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Icon(
                    Icons.Rounded.CameraAlt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(48.dp)
                )
                Text(
                    text = stringResource(R.string.session_camera_permission_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Button(onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) }) {
                    Text(stringResource(R.string.session_camera_permission_btn))
                }
                TextButton(onClick = onClose) { Text(stringResource(R.string.common_back)) }
            }
        }
        return
    }

    val poseSteps = remember { listOf(PoseType.FRONT, PoseType.SIDE, PoseType.BACK) }
    var stepIndex by remember { mutableIntStateOf(0) }
    val currentPose = poseSteps[stepIndex]

    var referencePhoto by remember { mutableStateOf<ProgressPhoto?>(null) }
    var referenceSignature by remember { mutableStateOf<PoseSignature?>(null) }
    val referenceSignatureRef = remember { AtomicReference<PoseSignature?>(null) }

    var useFrontCamera by remember { mutableStateOf(true) }
    var showGhostOverlay by remember { mutableStateOf(true) }
    var ghostOpacity by remember { mutableFloatStateOf(0.35f) }
    var autoPoseEnabled by remember { mutableStateOf(true) }
    var voiceTriggerEnabled by remember { mutableStateOf(false) }

    var poseStatus by remember { mutableStateOf(PoseAlignmentStatus.NO_BODY) }
    var latestLiveSignature by remember { mutableStateOf<PoseSignature?>(null) }
    var isHandRaised by remember { mutableStateOf(false) }

    var countdownSeconds by remember { mutableStateOf<Int?>(null) }
    var isCapturing by remember { mutableStateOf(false) }
    // Bufor po wykonaniu zdjęcia — blokuje przypadkowe podwójne wyzwolenie podczas obracania się
    var isTransitionCooldown by remember { mutableStateOf(false) }

    LaunchedEffect(stepIndex) {
        val targetPose = poseSteps[stepIndex]
        latestLiveSignature = null
        referencePhoto = null
        referenceSignature = null
        referenceSignatureRef.set(null)
        poseStatus = PoseAlignmentStatus.NO_BODY
        isHandRaised = false

        val loaded = photoRepository.getLatestForPose(targetPose)
        // Upewniamy się, że użytkownik nie przeskoczył już dalej podczas ładowania
        if (poseSteps[stepIndex] != targetPose) return@LaunchedEffect

        referencePhoto = loaded
        val parsed = PoseSignature.fromJson(loaded?.poseSignatureJson)
        if (parsed != null) {
            referenceSignature = parsed
            referenceSignatureRef.set(parsed)
        } else if (loaded != null) {
            extractSignatureFromSavedPhoto(context, loaded) { extracted ->
                if (poseSteps[stepIndex] == targetPose) {
                    referenceSignature = extracted
                    referenceSignatureRef.set(extracted)
                }
            }
        }
    }

    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val poseDetector = remember {
        val options = PoseDetectorOptions.Builder()
            .setDetectorMode(PoseDetectorOptions.STREAM_MODE)
            .build()
        PoseDetection.getClient(options)
    }
    val toneGenerator = remember {
        runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 70) }.getOrNull()
    }

    DisposableEffect(Unit) {
        onDispose {
            cameraExecutor.shutdown()
            poseDetector.close()
            toneGenerator?.release()
        }
    }

    fun triggerCountdownCapture(fromAutoTrigger: Boolean = false) {
        if (countdownSeconds != null || isCapturing) return
        if (fromAutoTrigger && isTransitionCooldown) return

        // Zawsze pobieramy aktualny krok na żywo z MutableIntState (zero zamrożonych domknięć!)
        val activeStepIndex = stepIndex
        val poseForThisShot = poseSteps[activeStepIndex]

        scope.launch {
            for (sec in 3 downTo 1) {
                countdownSeconds = sec
                toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 120)
                delay(1000)
            }
            countdownSeconds = null
            isCapturing = true
            toneGenerator?.startTone(ToneGenerator.TONE_PROP_ACK, 200)

            val tempFile = storageManager.createTempCaptureFile()
            val metadata = ImageCapture.Metadata().apply {
                isReversedHorizontal = useFrontCamera
            }
            val outputOptions = ImageCapture.OutputFileOptions.Builder(tempFile)
                .setMetadata(metadata)
                .build()
            val capturedSignatureJson = latestLiveSignature?.toJson()

            imageCapture.takePicture(
                outputOptions,
                ContextCompat.getMainExecutor(context),
                object : ImageCapture.OnImageSavedCallback {
                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                        scope.launch {
                            photoRepository.saveCapturedPhoto(
                                tempFile = tempFile,
                                poseType = poseForThisShot,
                                poseSignatureJson = capturedSignatureJson
                            )
                            if (activeStepIndex < poseSteps.lastIndex) {
                                // Natychmiast zerujemy stan przed przejściem na kolejną pozę
                                poseStatus = PoseAlignmentStatus.NO_BODY
                                isHandRaised = false
                                latestLiveSignature = null
                                referencePhoto = null
                                referenceSignature = null
                                referenceSignatureRef.set(null)

                                isTransitionCooldown = true
                                stepIndex = activeStepIndex + 1
                                isCapturing = false

                                // 2 s czasu na spokojne obrócenie się do kolejnej pozy
                                delay(2000)
                                isTransitionCooldown = false
                            } else {
                                isCapturing = false
                                onClose()
                            }
                        }
                    }

                    override fun onError(exception: ImageCaptureException) {
                        isCapturing = false
                    }
                }
            )
        }
    }

    // Zawsze świeża referencja dla wyzwalacza głosowego
    val latestVoiceTrigger by rememberUpdatedState { triggerCountdownCapture(fromAutoTrigger = true) }

    // 1. Automatyczne wyzwolenie po utrzymaniu dopasowanej pozy przez ~1.2s
    LaunchedEffect(stepIndex, poseStatus, autoPoseEnabled, countdownSeconds, isCapturing, isTransitionCooldown) {
        if (autoPoseEnabled &&
            !isTransitionCooldown &&
            poseStatus == PoseAlignmentStatus.MATCHED &&
            countdownSeconds == null &&
            !isCapturing
        ) {
            delay(1200)
            triggerCountdownCapture(fromAutoTrigger = true)
        }
    }

    // 2. Wyzwalacz gestem (uniesienie ręki nad głowę przez ~0.8s)
    LaunchedEffect(stepIndex, isHandRaised, countdownSeconds, isCapturing, isTransitionCooldown) {
        if (isHandRaised && !isTransitionCooldown && countdownSeconds == null && !isCapturing) {
            delay(800)
            triggerCountdownCapture(fromAutoTrigger = true)
        }
    }

    // 3. Opcjonalny wyzwalacz głosowy
    DisposableEffect(voiceTriggerEnabled, hasAudioPermission) {
        if (!voiceTriggerEnabled || !hasAudioPermission || !SpeechRecognizer.isRecognitionAvailable(context)) {
            return@DisposableEffect onDispose {}
        }
        val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
        val listenIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        var active = true
        fun restartListening() {
            if (active) runCatching { recognizer.startListening(listenIntent) }
        }

        val keywords = listOf("start", "zdjęcie", "zdjecie", "gotowe", "pstryk", "photo", "capture")
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onError(error: Int) { restartListening() }
            override fun onEvent(eventType: Int, params: Bundle?) {}
            override fun onPartialResults(partialResults: Bundle?) {
                val words = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                if (words.any { w -> keywords.any { k -> w.lowercase().contains(k) } }) {
                    latestVoiceTrigger()
                }
            }
            override fun onResults(results: Bundle?) {
                val words = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                if (words.any { w -> keywords.any { k -> w.lowercase().contains(k) } }) {
                    latestVoiceTrigger()
                }
                restartListening()
            }
        })
        restartListening()

        onDispose {
            active = false
            runCatching {
                recognizer.stopListening()
                recognizer.destroy()
            }
        }
    }

    val currentPoseLabel = stringResource(currentPose.labelRes)
    val frameBorderColor = when (poseStatus) {
        PoseAlignmentStatus.MATCHED -> Color(0xFF2EE59D)
        PoseAlignmentStatus.NO_REFERENCE -> Color(0xFF58A6FF)
        PoseAlignmentStatus.NO_BODY -> Color.White.copy(alpha = 0.25f)
        else -> Color(0xFFF5A623)
    }
    val statusTextRes = if (poseStatus == PoseAlignmentStatus.NO_REFERENCE && referencePhoto != null && referenceSignature == null) {
        R.string.session_no_pose_in_ref
    } else {
        poseStatus.messageRes
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        key(useFrontCamera) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    val previewView = PreviewView(ctx).apply {
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                    }
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                    cameraProviderFuture.addListener({
                        val cameraProvider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.setSurfaceProvider(previewView.surfaceProvider)
                        }
                        val analysis = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()

                        var lastAnalyzedMs = 0L
                        analysis.setAnalyzer(cameraExecutor) { imageProxy ->
                            val now = System.currentTimeMillis()
                            if (now - lastAnalyzedMs < 180L) {
                                imageProxy.close()
                                return@setAnalyzer
                            }
                            lastAnalyzedMs = now
                            processPoseFrame(
                                imageProxy = imageProxy,
                                poseDetector = poseDetector,
                                isFrontCamera = useFrontCamera,
                                reference = referenceSignatureRef.get()
                            ) { result ->
                                if (result.signature != null) {
                                    latestLiveSignature = result.signature
                                }
                                poseStatus = result.status
                                isHandRaised = result.isHandRaisedGesture
                            }
                        }

                        val selector = if (useFrontCamera) {
                            CameraSelector.DEFAULT_FRONT_CAMERA
                        } else {
                            CameraSelector.DEFAULT_BACK_CAMERA
                        }

                        runCatching {
                            cameraProvider.unbindAll()
                            cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                selector,
                                preview,
                                imageCapture,
                                analysis
                            )
                        }
                    }, ContextCompat.getMainExecutor(ctx))
                    previewView
                }
            )
        }

        // Ghost Overlay z poprzedniego zdjęcia danej pozy
        if (showGhostOverlay && referencePhoto != null) {
            val model: Any = if (referencePhoto!!.isExternalUri) {
                Uri.parse(referencePhoto!!.filePath)
            } else {
                File(referencePhoto!!.filePath)
            }
            AsyncImage(
                model = model,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(ghostOpacity)
            )
        }

        // Ramka statusu dopasowania sylwetki
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
                .border(
                    width = if (poseStatus == PoseAlignmentStatus.MATCHED) 3.dp else 1.5.dp,
                    color = frameBorderColor,
                    shape = RoundedCornerShape(24.dp)
                )
        )

        // Górny pasek sesji
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onClose,
                    colors = IconButtonDefaults.iconButtonColors(containerColor = Color.Black.copy(alpha = 0.55f))
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.common_back), tint = Color.White)
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Black.copy(alpha = 0.65f)
                ) {
                    Text(
                        text = stringResource(R.string.session_step_counter, stepIndex + 1, currentPoseLabel),
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }

                IconButton(
                    onClick = { useFrontCamera = !useFrontCamera },
                    enabled = countdownSeconds == null && !isCapturing,
                    colors = IconButtonDefaults.iconButtonColors(containerColor = Color.Black.copy(alpha = 0.55f))
                ) {
                    Icon(Icons.Rounded.Cameraswitch, contentDescription = null, tint = Color.White)
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.Black.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, frameBorderColor.copy(alpha = 0.7f)),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text(
                    text = stringResource(statusTextRes),
                    color = frameBorderColor,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }

        // Odliczanie 3.. 2.. 1..
        countdownSeconds?.let { sec ->
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .align(Alignment.Center)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$sec",
                    fontSize = 56.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF2EE59D)
                )
            }
        }

        // Dolny panel sterowania
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(Color.Black.copy(alpha = 0.68f))
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (showGhostOverlay && referencePhoto != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.session_ghost_overlay),
                        color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.labelSmall
                    )
                    Slider(
                        value = ghostOpacity,
                        onValueChange = { ghostOpacity = it },
                        valueRange = 0.1f..0.7f,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                FilterChip(
                    selected = showGhostOverlay,
                    onClick = { showGhostOverlay = !showGhostOverlay },
                    label = { Text(stringResource(R.string.session_ghost_overlay), fontSize = 12.sp) }
                )
                FilterChip(
                    selected = autoPoseEnabled,
                    onClick = { autoPoseEnabled = !autoPoseEnabled },
                    label = { Text(stringResource(R.string.session_auto_pose), fontSize = 12.sp) }
                )
                FilterChip(
                    selected = voiceTriggerEnabled,
                    onClick = {
                        if (!hasAudioPermission) {
                            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                        voiceTriggerEnabled = !voiceTriggerEnabled
                    },
                    label = { Text(stringResource(R.string.session_voice), fontSize = 12.sp) }
                )
            }

            Text(
                text = stringResource(R.string.session_gesture_hint),
                color = Color.White.copy(alpha = 0.65f),
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = {
                        if (stepIndex < poseSteps.lastIndex) stepIndex++ else onClose()
                    },
                    enabled = countdownSeconds == null && !isCapturing
                ) {
                    Text(
                        text = stringResource(
                            if (stepIndex < poseSteps.lastIndex) R.string.session_skip else R.string.session_finish
                        ),
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }

                FilledIconButton(
                    onClick = { triggerCountdownCapture(fromAutoTrigger = false) },
                    enabled = countdownSeconds == null && !isCapturing,
                    modifier = Modifier.size(68.dp),
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = Color(0xFF2EE59D),
                        contentColor = Color(0xFF062016)
                    )
                ) {
                    if (isCapturing) {
                        CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 3.dp)
                    } else {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(30.dp))
                    }
                }

                Spacer(Modifier.width(72.dp))
            }
        }
    }
}

private fun extractSignatureFromSavedPhoto(
    context: Context,
    photo: ProgressPhoto,
    onResult: (PoseSignature?) -> Unit
) {
    val uri = if (photo.isExternalUri) Uri.parse(photo.filePath) else Uri.fromFile(File(photo.filePath))
    val inputImage = runCatching { InputImage.fromFilePath(context, uri) }.getOrNull()
    if (inputImage == null) {
        onResult(null)
        return
    }
    val options = PoseDetectorOptions.Builder()
        .setDetectorMode(PoseDetectorOptions.SINGLE_IMAGE_MODE)
        .build()
    val detector = PoseDetection.getClient(options)
    detector.process(inputImage)
        .addOnSuccessListener { pose ->
            val analysis = PoseMatcher.analyze(
                pose = pose,
                frameWidth = inputImage.width,
                frameHeight = inputImage.height,
                isFrontCamera = false,
                reference = null
            )
            onResult(analysis.signature)
        }
        .addOnFailureListener { onResult(null) }
        .addOnCompleteListener { detector.close() }
}

@OptIn(ExperimentalGetImage::class)
private fun processPoseFrame(
    imageProxy: ImageProxy,
    poseDetector: com.google.mlkit.vision.pose.PoseDetector,
    isFrontCamera: Boolean,
    reference: PoseSignature?,
    onResult: (com.example.fitlog.data.photo.PoseFrameAnalysis) -> Unit
) {
    val mediaImage = imageProxy.image
    if (mediaImage == null) {
        imageProxy.close()
        return
    }
    val rotation = imageProxy.imageInfo.rotationDegrees
    val inputImage = InputImage.fromMediaImage(mediaImage, rotation)
    val rotatedWidth = if (rotation == 90 || rotation == 270) imageProxy.height else imageProxy.width
    val rotatedHeight = if (rotation == 90 || rotation == 270) imageProxy.width else imageProxy.height

    poseDetector.process(inputImage)
        .addOnSuccessListener { pose ->
            val analysis = PoseMatcher.analyze(
                pose = pose,
                frameWidth = rotatedWidth,
                frameHeight = rotatedHeight,
                isFrontCamera = isFrontCamera,
                reference = reference
            )
            onResult(analysis)
        }
        .addOnCompleteListener {
            imageProxy.close()
        }
}