package com.example.angler.ui.catches

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.FlipCameraAndroid
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.angler.R
import com.example.angler.ui.components.OverlayIconButton
import com.example.angler.ui.theme.Accent
import com.example.angler.ui.theme.AppTextStyles
import com.example.angler.ui.theme.Background
import com.example.angler.ui.theme.CameraPanelBg
import com.example.angler.ui.theme.DarkGreen
import com.example.angler.ui.theme.White
import java.io.File
import java.io.FileOutputStream
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine

@Composable
fun CameraScreen(
    onPhotoCaptured: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var hasPermission by remember { mutableStateOf(context.hasCameraPermission()) }
    var didRequestPermission by rememberSaveable { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        didRequestPermission = true
    }

    BackHandler(onBack = onClose)

    LaunchedEffect(Unit) {
        if (!hasPermission && !didRequestPermission) {
            didRequestPermission = true
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hasPermission = context.hasCameraPermission()
    }

    if (!hasPermission) {
        CameraPermissionContent(
            onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
            onClose = onClose,
            modifier = modifier
        )
        return
    }

    CameraContent(
        onPhotoCaptured = onPhotoCaptured,
        onClose = onClose,
        modifier = modifier
    )
}

@Composable
private fun CameraContent(
    onPhotoCaptured: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val captureExecutor = remember { Dispatchers.IO.asExecutor() }

    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    val preview = remember(previewView) {
        Preview.Builder().build().apply {
            surfaceProvider = previewView.surfaceProvider
        }
    }
    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }
    val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }

    var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var hasBackCamera by remember { mutableStateOf(true) }
    var hasFrontCamera by remember { mutableStateOf(false) }
    var flashAvailable by remember { mutableStateOf(false) }
    var flashOn by remember { mutableStateOf(false) }
    var isCapturing by remember { mutableStateOf(false) }
    var cameraUnavailable by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val captureFailedMessage = stringResource(R.string.camera_capture_failed)
    val cameraUnavailableMessage = stringResource(R.string.camera_unavailable)

    DisposableEffect(cameraProvider) {
        onDispose { cameraProvider?.unbindAll() }
    }

    LaunchedEffect(lensFacing) {
        val provider = try {
            suspendCancellableCoroutine<ProcessCameraProvider> { continuation ->
                cameraProviderFuture.addListener(
                    {
                        try {
                            continuation.resume(cameraProviderFuture.get())
                        } catch (error: Exception) {
                            continuation.resumeWithException(error)
                        }
                    },
                    ContextCompat.getMainExecutor(context)
                )
            }
        } catch (_: Exception) {
            cameraUnavailable = true
            return@LaunchedEffect
        }

        cameraProvider = provider
        val backAvailable = runCatching {
            provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)
        }.getOrDefault(false)
        val frontAvailable = runCatching {
            provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)
        }.getOrDefault(false)
        hasBackCamera = backAvailable
        hasFrontCamera = frontAvailable
        if (!backAvailable && !frontAvailable) {
            cameraUnavailable = true
            return@LaunchedEffect
        }

        val facing = when {
            lensFacing == CameraSelector.LENS_FACING_BACK && !backAvailable ->
                CameraSelector.LENS_FACING_FRONT

            lensFacing == CameraSelector.LENS_FACING_FRONT && !frontAvailable ->
                CameraSelector.LENS_FACING_BACK

            else -> lensFacing
        }
        if (facing != lensFacing) {
            lensFacing = facing
            return@LaunchedEffect
        }
        if ((facing == CameraSelector.LENS_FACING_BACK && !backAvailable) ||
            (facing == CameraSelector.LENS_FACING_FRONT && !frontAvailable)
        ) {
            cameraUnavailable = true
            return@LaunchedEffect
        }

        val selector = CameraSelector.Builder().requireLensFacing(facing).build()
        try {
            provider.unbindAll()
            val camera = provider.bindToLifecycle(
                lifecycleOwner,
                selector,
                preview,
                imageCapture
            )
            flashAvailable = camera.cameraInfo.hasFlashUnit()
            if (!flashAvailable) flashOn = false
            cameraUnavailable = false
        } catch (_: Exception) {
            cameraUnavailable = true
        }
    }

    LaunchedEffect(flashOn, flashAvailable) {
        imageCapture.flashMode = if (flashOn && flashAvailable) {
            ImageCapture.FLASH_MODE_ON
        } else {
            ImageCapture.FLASH_MODE_OFF
        }
    }

    fun capturePhoto() {
        if (isCapturing || cameraUnavailable) return
        isCapturing = true
        try {
            imageCapture.takePicture(
                captureExecutor,
                object : ImageCapture.OnImageCapturedCallback() {
                    override fun onCaptureSuccess(image: ImageProxy) {
                        val photo = try {
                            savePendingPhoto(context, image)
                        } catch (_: Exception) {
                            null
                        } finally {
                            image.close()
                        }
                        scope.launch {
                            isCapturing = false
                            if (photo != null) {
                                onPhotoCaptured(photo.absolutePath)
                            } else {
                                snackbarHostState.showSnackbar(captureFailedMessage)
                            }
                        }
                    }

                    override fun onError(exception: ImageCaptureException) {
                        scope.launch {
                            isCapturing = false
                            snackbarHostState.showSnackbar(captureFailedMessage)
                        }
                    }
                }
            )
        } catch (_: Exception) {
            isCapturing = false
            scope.launch { snackbarHostState.showSnackbar(captureFailedMessage) }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize()
        )

        if (cameraUnavailable) {
            Text(
                text = cameraUnavailableMessage,
                color = White,
                style = AppTextStyles.mapMessage,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(32.dp)
            )
        }

        CameraTopBar(
            onClose = onClose,
            flashAvailable = flashAvailable,
            flashOn = flashOn,
            onToggleFlash = { flashOn = !flashOn },
            modifier = Modifier.align(Alignment.TopCenter)
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 148.dp)
        )

        CameraBottomBar(
            isCapturing = isCapturing,
            captureEnabled = !cameraUnavailable,
            canFlipCamera = hasBackCamera && hasFrontCamera,
            onCapture = ::capturePhoto,
            onFlip = {
                lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                    CameraSelector.LENS_FACING_FRONT
                } else {
                    CameraSelector.LENS_FACING_BACK
                }
            },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun CameraTopBar(
    onClose: () -> Unit,
    flashAvailable: Boolean,
    flashOn: Boolean,
    onToggleFlash: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 8.dp, vertical = 8.dp)
    ) {
        OverlayIconButton(
            onClick = onClose,
            icon = Icons.Filled.Close,
            contentDescription = stringResource(R.string.cd_close_camera),
            modifier = Modifier.align(Alignment.CenterStart)
        )
        Text(
            text = stringResource(R.string.camera_title),
            color = White,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.align(Alignment.Center)
        )
        if (flashAvailable) {
            OverlayIconButton(
                onClick = onToggleFlash,
                icon = if (flashOn) Icons.Filled.FlashOn else Icons.Filled.FlashOff,
                contentDescription = stringResource(
                    if (flashOn) R.string.cd_flash_off else R.string.cd_flash_on
                ),
                modifier = Modifier.align(Alignment.CenterEnd)
            )
        }
    }
}

@Composable
private fun CameraBottomBar(
    isCapturing: Boolean,
    captureEnabled: Boolean,
    canFlipCamera: Boolean,
    onCapture: () -> Unit,
    onFlip: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = CameraPanelBg
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 32.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.size(48.dp))

            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .background(
                        if (isCapturing || !captureEnabled) {
                            Accent.copy(alpha = 0.6f)
                        } else {
                            DarkGreen
                        }
                    )
                    .clickable(
                        enabled = !isCapturing && captureEnabled,
                        onClick = onCapture
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isCapturing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        color = White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.PhotoCamera,
                        contentDescription = stringResource(R.string.cd_take_photo),
                        tint = White,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            if (canFlipCamera) {
                IconButton(
                    onClick = onFlip,
                    modifier = Modifier
                        .size(48.dp)
                        .background(DarkGreen, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Filled.FlipCameraAndroid,
                        contentDescription = stringResource(R.string.cd_flip_camera),
                        tint = White
                    )
                }
            } else {
                Spacer(modifier = Modifier.size(48.dp))
            }
        }
    }
}

@Composable
private fun CameraPermissionContent(
    onRequestPermission: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val openSettings = {
        context.startActivity(
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.packageName, null)
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Background)
    ) {
        OverlayIconButton(
            onClick = onClose,
            icon = Icons.Filled.Close,
            contentDescription = stringResource(R.string.cd_close_camera),
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(8.dp)
        )

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Filled.PhotoCamera,
                contentDescription = null,
                tint = DarkGreen,
                modifier = Modifier.size(56.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.camera_permission_message),
                style = AppTextStyles.catchEmpty,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onRequestPermission,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DarkGreen,
                    contentColor = White
                )
            ) {
                Text(stringResource(R.string.camera_permission_allow))
            }
            Spacer(modifier = Modifier.height(8.dp))
            TextButton(onClick = openSettings) {
                Text(stringResource(R.string.camera_open_settings))
            }
        }
    }
}

private fun Context.hasCameraPermission(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED

private fun savePendingPhoto(context: Context, image: ImageProxy): File? {
    val original = image.toBitmap()
    val rotation = image.imageInfo.rotationDegrees
    val rotated = if (rotation == 0) {
        original
    } else {
        val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
        Bitmap.createBitmap(
            original,
            0,
            0,
            original.width,
            original.height,
            matrix,
            true
        ).also { if (it !== original) original.recycle() }
    }

    val longestSide = maxOf(rotated.width, rotated.height)
    val finalBitmap = if (longestSide <= MAX_PHOTO_SIDE) {
        rotated
    } else {
        val scale = MAX_PHOTO_SIDE.toFloat() / longestSide
        val width = (rotated.width * scale).toInt().coerceAtLeast(1)
        val height = (rotated.height * scale).toInt().coerceAtLeast(1)
        Bitmap.createScaledBitmap(rotated, width, height, true)
            .also { if (it !== rotated) rotated.recycle() }
    }

    val pendingDir = File(context.cacheDir, PENDING_DIRECTORY).apply { mkdirs() }
    val pendingFile = File(pendingDir, "pending_${System.currentTimeMillis()}.jpg")

    return try {
        FileOutputStream(pendingFile).use { output ->
            if (!finalBitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)) {
                pendingFile.delete()
                null
            } else {
                pendingFile
            }
        }
    } finally {
        finalBitmap.recycle()
    }
}

private const val MAX_PHOTO_SIDE = 1600
private const val JPEG_QUALITY = 85
private const val PENDING_DIRECTORY = "pending"
