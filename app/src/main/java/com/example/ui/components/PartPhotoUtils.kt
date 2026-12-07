package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Base64
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import java.io.ByteArrayOutputStream
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val MAX_PHOTO_DIMENSION_PX = 512
private const val MAX_BASE64_LENGTH = 160_000

fun createTempCameraImageUri(context: Context): Uri {
  val photosDir = File(context.cacheDir, "part_photos").apply { mkdirs() }
  val photoFile = File.createTempFile("part_${System.currentTimeMillis()}_", ".jpg", photosDir)
  return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", photoFile)
}

suspend fun encodeUriToPartPhotoBase64(context: Context, uri: Uri): String? =
  withContext(Dispatchers.IO) {
    val rawBitmap = decodeScaledBitmap(context, uri) ?: return@withContext null
    try {
      val resized = scaleBitmapIfNeeded(rawBitmap, MAX_PHOTO_DIMENSION_PX)
      try {
        val qualities = listOf(74, 60, 45, 32)
        for (quality in qualities) {
          val stream = ByteArrayOutputStream()
          resized.compress(Bitmap.CompressFormat.JPEG, quality, stream)
          val encoded = Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
          if (encoded.length <= MAX_BASE64_LENGTH) {
            return@withContext encoded
          }
        }
        null
      } finally {
        if (resized !== rawBitmap && !resized.isRecycled) {
          resized.recycle()
        }
      }
    } finally {
      if (!rawBitmap.isRecycled) {
        rawBitmap.recycle()
      }
    }
  }

private fun decodeScaledBitmap(context: Context, uri: Uri): Bitmap? {
  return try {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      val source = ImageDecoder.createSource(context.contentResolver, uri)
      ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
        val maxSide = maxOf(info.size.width, info.size.height)
        if (maxSide > MAX_PHOTO_DIMENSION_PX) {
          val ratio = MAX_PHOTO_DIMENSION_PX.toFloat() / maxSide.toFloat()
          decoder.setTargetSize(
            (info.size.width * ratio).toInt().coerceAtLeast(1),
            (info.size.height * ratio).toInt().coerceAtLeast(1),
          )
        }
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
      }
    } else {
      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      context.contentResolver.openInputStream(uri)?.use { input ->
        BitmapFactory.decodeStream(input, null, bounds)
      }
      var sampleSize = 1
      val maxSide = maxOf(bounds.outWidth, bounds.outHeight)
      while (maxSide / sampleSize > MAX_PHOTO_DIMENSION_PX * 2) {
        sampleSize *= 2
      }
      val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
      context.contentResolver.openInputStream(uri)?.use { input ->
        BitmapFactory.decodeStream(input, null, decodeOpts)
      }
    }
  } catch (_: Exception) {
    null
  }
}

private fun scaleBitmapIfNeeded(bitmap: Bitmap, maxDimension: Int): Bitmap {
  val width = bitmap.width
  val height = bitmap.height
  val longest = maxOf(width, height)
  if (longest <= maxDimension || longest <= 0) return bitmap
  val ratio = maxDimension.toFloat() / longest.toFloat()
  val targetWidth = (width * ratio).toInt().coerceAtLeast(1)
  val targetHeight = (height * ratio).toInt().coerceAtLeast(1)
  return Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true)
}

@Composable
fun PartPhotoImage(
  photoBase64: String,
  contentDescription: String,
  modifier: Modifier = Modifier,
  contentScale: ContentScale = ContentScale.Crop,
  fallback: @Composable () -> Unit = {},
) {
  val imageBytes = remember(photoBase64) {
    if (photoBase64.isBlank()) null
    else try {
      Base64.decode(photoBase64, Base64.DEFAULT)
    } catch (_: Exception) {
      null
    }
  }

  if (imageBytes != null) {
    AsyncImage(
      model = imageBytes,
      contentDescription = contentDescription,
      contentScale = contentScale,
      modifier = modifier,
    )
  } else {
    fallback()
  }
}
