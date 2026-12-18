package com.keshtoim.perfectfocus

import android.Manifest.permission.CAMERA
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.findViewTreeLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel

internal enum class MirrorStyle(val title: Int) {
    Plain(R.string.mirror_plain), Portrait(R.string.mirror_portrait),
    King(R.string.mirror_king), Jester(R.string.mirror_jester)
}

private val ink = Color(0xff251831)
private val ivory = Color(0xfffff6db)
private val gold = Color(0xffffc74e)
private val ruby = Color(0xffdb3755)
private val teal = Color(0xff2fbbaf)

@Composable
internal fun MirrorCard(style: MirrorStyle) {
    val context = LocalContext.current
    val view = LocalView.current
    val owner = view.findViewTreeLifecycleOwner()
    var frame by remember { mutableStateOf<ImageBitmap?>(null) }
    var message by remember { mutableIntStateOf(R.string.mirror_loading) }
    var attempt by remember { mutableIntStateOf(0) }
    fun permitted() = context.checkSelfPermission(CAMERA) == PackageManager.PERMISSION_GRANTED
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) attempt++ else message = R.string.mirror_denied
    }

    LaunchedEffect(owner, attempt) {
        if (owner == null) {
            message = R.string.mirror_unavailable
            return@LaunchedEffect
        }
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            if (!context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FRONT)) {
                message = R.string.mirror_unavailable
            } else if (!permitted()) {
                if (message != R.string.mirror_denied) message = R.string.mirror_consent
            } else {
                message = R.string.mirror_loading
                try {
                    val rotation = view.display?.rotation ?: android.view.Surface.ROTATION_0
                    streamMirror(context.applicationContext, owner, rotation) { frame = it }
                    message = R.string.mirror_unavailable
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    message = if (permitted()) R.string.mirror_unavailable else R.string.mirror_denied
                } finally {
                    frame = null
                }
            }
        }
    }

    Box(Modifier.fillMaxSize().background(ink), contentAlignment = Alignment.Center) {
        val image = frame
        if (image != null) {
            Image(image, copyText(style.title), Modifier.fillMaxSize(), contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.None)
            if (style != MirrorStyle.Plain) MirrorTrim(style)
        } else {
            Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val text = TextStyle(color = ivory, fontFamily = pixelFont, textAlign = TextAlign.Center)
                BasicText(copyText(message), Modifier.weight(1f, fill = false), style = text,
                    autoSize = TextAutoSize.StepBased(10.sp, 18.sp))
                if (message != R.string.mirror_loading) {
                    val consent = message == R.string.mirror_consent
                    Box(Modifier.heightIn(min = 48.dp).background(gold).clickable(role = Role.Button) {
                        if (permitted() || message == R.string.mirror_unavailable) attempt++
                        else permission.launch(CAMERA)
                    }.padding(8.dp), contentAlignment = Alignment.Center) {
                        BasicText(copyText(if (consent) R.string.mirror_enable else R.string.mirror_retry),
                            style = text.copy(color = ink), autoSize = TextAutoSize.StepBased(10.sp, 17.sp))
                    }
                }
            }
        }
    }
}

private suspend fun streamMirror(context: Context, owner: LifecycleOwner, rotation: Int, show: (ImageBitmap) -> Unit) {
    val provider = withTimeoutOrNull(8000L) { ProcessCameraProvider.awaitInstance(context) } ?: return
    val analysis = ImageAnalysis.Builder()
        .setTargetRotation(rotation)
        .setOutputImageRotationEnabled(true)
        .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
        .build()
    val frames = Channel<ImageBitmap>(Channel.CONFLATED)
    try {
        analysis.setAnalyzer(Dispatchers.Default.asExecutor()) { image ->
            try {
                frames.trySend(image.reflection())
            } catch (failure: Exception) {
                frames.close(failure)
            } finally {
                image.close()
            }
        }
        provider.bindToLifecycle(owner, CameraSelector.DEFAULT_FRONT_CAMERA, analysis)
        // Поток может не начаться или остановиться без ошибки, например если камера занята.
        while (true) show(withTimeoutOrNull(5000L) { frames.receive() } ?: return)
    } finally {
        frames.cancel()
        analysis.clearAnalyzer()
        provider.unbind(analysis)
    }
}

private fun ImageProxy.reflection(): ImageBitmap {
    val plane = planes[0]
    val bytes = plane.buffer
    val row = plane.rowStride
    val pixel = plane.pixelStride
    val w = 101
    val h = 145
    val step = minOf(width.toFloat() / w, height.toFloat() / h)
    // Выбираем центры пикселей сразу в зеркальном порядке, без полноразмерной копии.
    val colors = IntArray(w * h) { i ->
        val x = (width / 2f + (w / 2 - i % w) * step).toInt()
        val y = (height / 2f + (i / w - h / 2) * step).toInt()
        val p = y * row + x * pixel
        android.graphics.Color.rgb(bytes.get(p).toInt() and 255, bytes.get(p + 1).toInt() and 255,
            bytes.get(p + 2).toInt() and 255)
    }
    return Bitmap.createBitmap(colors, w, h, Bitmap.Config.ARGB_8888).asImageBitmap()
}

@Composable
private fun MirrorTrim(style: MirrorStyle) {
    Canvas(Modifier.fillMaxSize()) {
        val x = size.width / 101f
        val y = size.height / 145f
        fun block(l: Int, t: Int, w: Int, h: Int, color: Color) =
            drawRect(color, Offset(l * x, t * y), Size(w * x, h * y))
        fun jewel(cx: Int, cy: Int, color: Color) {
            block(cx - 3, cy - 2, 7, 5, ink)
            block(cx - 2, cy - 3, 5, 7, ink)
            block(cx - 2, cy - 1, 5, 3, color)
            block(cx - 1, cy - 2, 3, 5, color)
            block(cx - 1, cy - 1, 2, 2, ivory)
        }
        drawRect(ink, style = Stroke(16 * x))
        drawRect(gold, style = Stroke(12 * x))
        drawRect(ink, style = Stroke(5 * x))
        for (cx in listOf(7, 93)) for (cy in listOf(7, 137)) jewel(cx, cy, ruby)
        if (style == MirrorStyle.Portrait) {
            for (cx in 38..62 step 6) {
                block(cx, 4, 2, 6, gold)
                block(cx, 135, 2, 6, gold)
            }
            jewel(50, 9, teal)
            jewel(50, 136, teal)
            return@Canvas
        }
        val king = style == MirrorStyle.King
        for (side in listOf(-1, 1)) {
            val cloth = if (king || side < 0) ruby else teal
            for (i in 0..7) {
                val left = if (side < 0) 8 else 69 - i * 2
                block(left, 113 + i * 3, 24 + i * 2, 4, ink)
                block(left, 115 + i * 3, 24 + i * 2, 3, cloth)
                block(if (side < 0) 27 + i * 2 else 66 - i * 2, 114 + i * 3, 8, 5, ivory)
            }
        }
        jewel(50, 135, gold)
        for (i in -1..1) {
            val cx = 50 + i * 21
            val top = if (i == 0) 12 else 18
            val color = if (king) gold else if (i == 0) ink else if (i < 0) ruby else teal
            for (j in 0..6) {
                val mid = if (king) cx - i * j else cx - i * (j - 3) * 2
                val half = if (king) j + 2 else 2 * j + 2
                block(mid - half - 2, top + 3 * j, 2 * half + 5, 6, ink)
                block(mid - half, top + 3 * j + 2, 2 * half + 1, 4, color)
            }
            jewel(if (king) cx else cx + i * 6, top, if (king) ruby else gold)
        }
        block(26, 32, 49, 10, ink)
        block(28, 34, 45, 6, if (king) gold else ivory)
        for (i in -1..1) jewel(50 + 15 * i, 37, if (i == 0) ruby else teal)
    }
}
