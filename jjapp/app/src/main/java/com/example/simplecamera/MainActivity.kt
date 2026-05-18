package com.example.simplecamera

import android.os.Bundle
import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.graphics.Rect
import java.io.ByteArrayOutputStream
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.Image
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.simplecamera.ui.theme.SimpleCameraTheme
import com.example.simplecamera.ui.theme.Navy
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.core.content.ContextCompat
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.view.PreviewView
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SimpleCameraTheme {
                SimpleCameraApp()
            }
        }
    }
}

@Composable
private fun SimpleCameraApp() {
    var isUploading by rememberSaveable { mutableStateOf(false) }
    var uploadProgress by rememberSaveable { mutableStateOf(0f) }
    val scope = rememberCoroutineScope()
    val capturedImages = remember { mutableStateListOf<android.graphics.Bitmap>() }
    var currentScreen by rememberSaveable { mutableStateOf("home") }

    Box(modifier = Modifier.fillMaxSize()) {
        AppNavHost(
            currentScreen = currentScreen,
            capturedImages = capturedImages,
            isUploading = isUploading,
            uploadProgress = uploadProgress,
            onNavigate = { currentScreen = it },
            onUpload = {
                if (!isUploading) {
                    isUploading = true
                    uploadProgress = 0f
                    scope.launch {
                        val stepPlan = listOf(
                            0.04f to 650L,
                            0.06f to 480L,
                            0.03f to 720L,
                            0.08f to 560L,
                            0.05f to 610L,
                            0.02f to 840L,
                            0.09f to 520L,
                            0.04f to 760L,
                            0.07f to 590L,
                            0.03f to 800L,
                            0.06f to 640L,
                            0.02f to 900L,
                            0.08f to 520L,
                            0.05f to 700L,
                            0.04f to 880L
                        )
                        var progress = 0f
                        var elapsed = 0L
                        val minDuration = 10_000L
                        for ((delta, waitMs) in stepPlan) {
                            delay(waitMs)
                            elapsed += waitMs
                            progress = (progress + delta).coerceAtMost(0.95f)
                            uploadProgress = progress
                        }
                        if (elapsed < minDuration) {
                            delay(minDuration - elapsed)
                        }
                        uploadProgress = 1f
                        delay(400)
                        isUploading = false
                    }
                }
            }
        )

    }
}

@Composable
private fun AppNavHost(
    currentScreen: String,
    capturedImages: SnapshotStateList<android.graphics.Bitmap>,
    isUploading: Boolean,
    uploadProgress: Float,
    onNavigate: (String) -> Unit,
    onUpload: () -> Unit
) {
    AnimatedContent(
        targetState = currentScreen,
        transitionSpec = {
            val duration = 320
            if (targetState == "camera") {
                (slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(duration)) +
                    fadeIn(animationSpec = tween(duration))) togetherWith
                    (slideOutHorizontally(targetOffsetX = { -it / 2 }, animationSpec = tween(duration)) +
                        fadeOut(animationSpec = tween(duration)))
            } else {
                (slideInHorizontally(initialOffsetX = { -it }, animationSpec = tween(duration)) +
                    fadeIn(animationSpec = tween(duration))) togetherWith
                    (slideOutHorizontally(targetOffsetX = { it / 2 }, animationSpec = tween(duration)) +
                        fadeOut(animationSpec = tween(duration)))
            }
        },
        label = "screen-transition"
    ) { screen ->
        when (screen) {
            "home" -> HomeScreen(
                capturedImages = capturedImages,
                isUploading = isUploading,
                uploadProgress = uploadProgress,
                onOpenCamera = {
                    if (capturedImages.size >= 6) {
                        capturedImages.clear()
                    }
                    onNavigate("camera")
                },
                onUpload = onUpload
            )
            "camera" -> CameraScreen(
                capturedImages = capturedImages,
                onFinish = { onNavigate("home") },
                onBack = { onNavigate("home") }
            )
        }
    }
}

@Composable
private fun HomeScreen(
    capturedImages: List<android.graphics.Bitmap>,
    isUploading: Boolean,
    uploadProgress: Float,
    onOpenCamera: () -> Unit,
    onUpload: () -> Unit
) {
    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            verticalArrangement = spacedBy(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = spacedBy(16.dp)
                ) {
                    AppLogo()
                    Column {
                        Text(
                            text = "eCheckGo",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Navy
                        )
                    }
                }
            }
            UploadInlineSection(
                isUploading = isUploading,
                progress = uploadProgress
            )
            CaptureGrid(
                capturedImages = capturedImages,
                emptyText = "No photos captured yet."
            )
            Button(
                onClick = onOpenCamera,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 14.dp)
            ) {
                Text(text = "Start Capture")
            }
            Button(
                onClick = onUpload,
                modifier = Modifier.fillMaxWidth(),
                enabled = capturedImages.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary
                ),
                contentPadding = PaddingValues(vertical = 14.dp)
            ) {
                Text(text = "Upload")
            }
            HkuBranding()
        }
    }
}

@Composable
private fun CameraScreen(
    capturedImages: SnapshotStateList<android.graphics.Bitmap>,
    onFinish: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    val scope = rememberCoroutineScope()
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
    }

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Back"
                    )
                }
                Text(
                    text = "Capture Session",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f),
                shape = RoundedCornerShape(20.dp)
            ) {
                if (hasPermission) {
                    CameraPreview(
                        onCaptureReady = { imageCapture = it }
                    )
                } else {
                    PermissionCard(
                        onGrant = { permissionLauncher.launch(Manifest.permission.CAMERA) }
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = "Captured ${capturedImages.size}/6")
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        val capture = imageCapture ?: return@Button
                        capture.takePicture(
                            ContextCompat.getMainExecutor(context),
                            object : ImageCapture.OnImageCapturedCallback() {
                                override fun onCaptureSuccess(image: ImageProxy) {
                                    scope.launch {
                                        val bitmap = withContext(Dispatchers.Default) {
                                            imageProxyToBitmap(image)
                                        }
                                        image.close()
                                        capturedImages.add(bitmap)
                                        if (capturedImages.size >= 6) {
                                            onFinish()
                                        }
                                    }
                                }

                                override fun onError(exception: ImageCaptureException) {
                                    // Keep silent for this simple demo.
                                }
                            }
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    val label = if (capturedImages.size < 5) "Take Photo" else "Finish & Return"
                    Text(text = label)
                }
            }
            CaptureGrid(
                capturedImages = capturedImages,
                emptyText = "Captured photos will appear here."
            )
        }
    }
}

@Composable
private fun AppLogo() {
    Box(
        modifier = Modifier.size(72.dp),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.logo),
            contentDescription = "eCheckGo logo",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
    }
}

@Composable
private fun HkuBranding() {
    val context = LocalContext.current
    val bitmap = remember {
        context.assets.open("logohku.png").use { BitmapFactory.decodeStream(it) }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "HKU iLab",
            modifier = Modifier.height(32.dp),
            contentScale = ContentScale.Fit
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "HKU iLab",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun PermissionCard(onGrant: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Camera permission required",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(onClick = onGrant) {
                Text(text = "Grant Permission")
            }
        }
    }
}

@Composable
private fun CameraPreview(onCaptureReady: (ImageCapture) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    LaunchedEffect(Unit) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val cameraProvider = cameraProviderFuture.get()
        val preview = Preview.Builder().build().apply {
            setSurfaceProvider(previewView.surfaceProvider)
        }
        val imageCapture = ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
        val selector = CameraSelector.DEFAULT_BACK_CAMERA
        cameraProvider.unbindAll()
        cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
        onCaptureReady(imageCapture)
    }

    AndroidView(
        factory = { previewView },
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
private fun CaptureGrid(
    capturedImages: List<android.graphics.Bitmap>,
    emptyText: String
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = spacedBy(12.dp)
    ) {
        Text(
            text = "Recent captures",
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = Navy
        )
        val slots = List(6) { index -> capturedImages.getOrNull(index) }
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            userScrollEnabled = false,
            horizontalArrangement = spacedBy(12.dp),
            verticalArrangement = spacedBy(12.dp),
            modifier = Modifier.height((112 * 2 + 12).dp)
        ) {
            items(slots) { bitmap ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .aspectRatio(1f)
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                            RoundedCornerShape(14.dp)
                        )
                ) {
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "Captured photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "+",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 18.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UploadInlineSection(isUploading: Boolean, progress: Float) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Upload status",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (isUploading) "Uploading ${(progress * 100).toInt()}%" else "Ready",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Navy
                )
            }
            CircularProgressIndicator(
                modifier = Modifier.size(42.dp),
                strokeWidth = 5.dp,
                color = MaterialTheme.colorScheme.primary,
                progress = { if (isUploading) progress else 1f }
            )
        }
    }
}

private fun imageProxyToBitmap(imageProxy: ImageProxy): android.graphics.Bitmap {
    val width = imageProxy.width
    val height = imageProxy.height
    val rotationDegrees = imageProxy.imageInfo.rotationDegrees
    val raw = try {
        if (imageProxy.format == ImageFormat.JPEG && imageProxy.planes.isNotEmpty()) {
            val buffer = imageProxy.planes[0].buffer
            val bytes = ByteArray(buffer.remaining())
            buffer.get(bytes)
            decodeJpeg(bytes, 240, 240)
        } else {
            val yBuffer = imageProxy.planes[0].buffer
            val uBuffer = imageProxy.planes[1].buffer
            val vBuffer = imageProxy.planes[2].buffer

            val ySize = yBuffer.remaining()
            val uSize = uBuffer.remaining()
            val vSize = vBuffer.remaining()

            val nv21 = ByteArray(ySize + uSize + vSize)
            yBuffer.get(nv21, 0, ySize)
            vBuffer.get(nv21, ySize, vSize)
            uBuffer.get(nv21, ySize + vSize, uSize)

            val yuvImage = android.graphics.YuvImage(
                nv21,
                ImageFormat.NV21,
                width,
                height,
                null
            )
            val out = ByteArrayOutputStream()
            yuvImage.compressToJpeg(Rect(0, 0, width, height), 90, out)
            val imageBytes = out.toByteArray()
            decodeJpeg(imageBytes, 240, 240)
        }
    } catch (e: Exception) {
        Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
    }
    val rotated = raw.rotate(rotationDegrees)
    return rotated.scaleDown(maxSize = 240)
}

private fun Bitmap.rotate(rotationDegrees: Int): Bitmap {
    if (rotationDegrees % 360 == 0) return this
    val matrix = Matrix().apply {
        postRotate(rotationDegrees.toFloat())
    }
    val rotatedBitmap = Bitmap.createBitmap(this, 0, 0, width, height, matrix, true)
    if (rotatedBitmap != this) {
        recycle()
    }
    return rotatedBitmap
}

private fun Bitmap.scaleDown(maxSize: Int): Bitmap {
    val longestEdge = maxOf(width, height)
    if (longestEdge <= maxSize) return this

    val scale = maxSize.toFloat() / longestEdge.toFloat()
    val scaledWidth = (width * scale).toInt().coerceAtLeast(1)
    val scaledHeight = (height * scale).toInt().coerceAtLeast(1)
    val scaledBitmap = Bitmap.createScaledBitmap(this, scaledWidth, scaledHeight, true)
    if (scaledBitmap != this) {
        recycle()
    }
    return scaledBitmap
}

private fun decodeJpeg(bytes: ByteArray, reqWidth: Int, reqHeight: Int): Bitmap {
    val options = BitmapFactory.Options().apply {
        inJustDecodeBounds = true
    }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    options.inSampleSize = calculateInSampleSize(options, reqWidth, reqHeight)
    options.inJustDecodeBounds = false
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
}

private fun calculateInSampleSize(
    options: BitmapFactory.Options,
    reqWidth: Int,
    reqHeight: Int
): Int {
    val height = options.outHeight
    val width = options.outWidth
    var inSampleSize = 1

    if (height > reqHeight || width > reqWidth) {
        var halfHeight = height / 2
        var halfWidth = width / 2
        while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
            inSampleSize *= 2
        }
    }
    return inSampleSize
}
