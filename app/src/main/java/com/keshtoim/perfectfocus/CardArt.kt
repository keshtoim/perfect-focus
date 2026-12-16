package com.keshtoim.perfectfocus

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import java.io.File
import java.io.IOException
import kotlin.math.*

internal fun photoFile(context: Context) = File(context.filesDir, "card.png")

internal fun importPhoto(context: Context, uri: Uri): Bitmap {
    fun stream() = context.contentResolver.openInputStream(uri) ?: throw IOException()
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    stream().use { BitmapFactory.decodeStream(it, null, bounds) }
    require(bounds.outWidth > 0 && bounds.outHeight > 0)
    val options = BitmapFactory.Options().apply {
        inSampleSize = 1
        while (max(bounds.outWidth, bounds.outHeight) / inSampleSize > 2048) inSampleSize *= 2
    }
    val image = stream().use { BitmapFactory.decodeStream(it, null, options) } ?: throw IOException()
    val orientation = try {
        stream().use { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1) }
    } catch (_: IOException) { 1 }
    val transform = Matrix().apply {
        if (orientation in listOf(2, 4, 5, 7)) setScale(-1f, 1f)
        postRotate(when (orientation) { 3, 4 -> 180f; 5, 8 -> -90f; 6, 7 -> 90f; else -> 0f })
    }
    val rotated = Bitmap.createBitmap(image, 0, 0, image.width, image.height, transform, true)
    val card = android.media.ThumbnailUtils.extractThumbnail(rotated, 808, 1160)
    val temp = File.createTempFile("back", ".png", context.filesDir)
    try {
        temp.outputStream().use { if (!card.compress(Bitmap.CompressFormat.PNG, 100, it)) throw IOException() }
        if (!temp.renameTo(photoFile(context))) throw IOException()
    } finally { temp.delete() }
    return card
}

@Composable
internal fun CardArt(back: CardBack, photo: ImageBitmap?, phase: State<Float>, animated: Boolean) {
    val description = copyText(R.string.card_back)
    val full = Modifier.fillMaxSize()
    if (back == CardBack.Photo && photo != null) {
        Image(photo, description, full, contentScale = ContentScale.Crop)
        return
    }
    val image = ImageBitmap.imageResource(back.art)
    Canvas(full, contentDescription = description) {
        val t = if (animated) phase.value else 0f
        val x = size.width / 101f
        val y = size.height / 145f
        fun block(left: Int, top: Int, w: Int, h: Int, color: Color) =
            drawRect(color, Offset(left * x, top * y), Size(w * x, h * y))
        val dest = androidx.compose.ui.unit.IntSize(size.width.roundToInt(), size.height.roundToInt())
        if (animated && back == CardBack.Question) {
            drawImage(image, dstSize = dest, filterQuality = FilterQuality.None)
            block(10, 10, 83, 125, Color(0xfffff6db))
            rotate(6f * sin(phase.value * 8f)) {
                drawImage(image, srcOffset = androidx.compose.ui.unit.IntOffset(10, 10),
                    srcSize = androidx.compose.ui.unit.IntSize(83, 125),
                    dstOffset = androidx.compose.ui.unit.IntOffset((10*x).roundToInt(), (10*y).roundToInt()),
                    dstSize = androidx.compose.ui.unit.IntSize((83*x).roundToInt(), (125*y).roundToInt()),
                    filterQuality = FilterQuality.None)
            }
        } else drawImage(image, dstSize = dest, filterQuality = FilterQuality.None)
        if (!animated) return@Canvas
        if (back == CardBack.Eye && cos(t * 5f) < -.98f) {
            block(37, 65, 27, 15, Color(0xff310f27))
            block(39, 71, 23, 2, Color(0xffffe699))
        }
        if (back == CardBack.Smile && cos(t * 4f) < -.65f) {
            block(22, 73, 57, 26, Color(0xffffda3a))
            val dark = Color(0xff1b102b)
            block(29, 76, 5, 6, dark); block(67, 76, 5, 6, dark)
            block(34, 82, 6, 5, dark); block(61, 82, 6, 5, dark)
            block(40, 87, 21, 5, dark)
        }
        val sweep = ((t * 3f % (2f * PI.toFloat())) - 1f) * size.width
        val glint = if (back == CardBack.Legend) Color(0xaffff4ac) else Color(0x42fff6d1)
        drawRect(Brush.linearGradient(listOf(Color.Transparent, glint, Color.Transparent),
            Offset(sweep, 0f), Offset(sweep + size.width * .36f, size.height * .1f)))
    }
}
