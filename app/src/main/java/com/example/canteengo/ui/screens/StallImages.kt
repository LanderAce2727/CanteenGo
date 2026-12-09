package com.example.canteengo.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

private fun decode(context: Context, uri: Uri): Bitmap {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri).use { BitmapFactory.decodeStream(it, null, bounds) }
    require(bounds.outWidth in 1..20000 && bounds.outHeight in 1..20000) { "Choose a valid photo." }
    var sample = 1
    while (bounds.outWidth / sample > 256 || bounds.outHeight / sample > 256) sample *= 2
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    return context.contentResolver.openInputStream(uri).use { BitmapFactory.decodeStream(it, null, options) }
        ?: throw IllegalArgumentException("Could not read that photo.")
}

suspend fun stallPhotoBase64(context: Context, uri: Uri?): String = withContext(Dispatchers.IO) {
    if (uri == null) return@withContext ""
    val decoded = decode(context, uri)
    try {
        val bytes = ByteArrayOutputStream().use { output ->
            decoded.compress(Bitmap.CompressFormat.JPEG, 70, output)
            output.toByteArray()
        }
        require(bytes.size <= 32768) { "Choose a smaller photo." }
        Base64.encodeToString(bytes, Base64.NO_WRAP)
    } finally { decoded.recycle() }
}

@Composable
fun StallImage(
    image: String = "",
    contentDescription: String?,
    modifier: Modifier = Modifier,
    resource: Int? = null
) {
    val bitmap by produceState<Bitmap?>(null, image) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                if (image.isBlank() || image.length > 45000) null else {
                    val bytes = Base64.decode(image, Base64.DEFAULT)
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                    if (bounds.outWidth !in 1..512 || bounds.outHeight !in 1..512) null
                    else BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                }
            }.getOrNull()
        }
    }
    when {
        bitmap != null -> Image(bitmap!!.asImageBitmap(), contentDescription, modifier, contentScale = ContentScale.Crop)
        resource != null -> Image(painterResource(resource), contentDescription, modifier, contentScale = ContentScale.Crop)
        else -> Box(modifier.background(Color(0xFFFFE2C2)), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Storefront, contentDescription, tint = Color(0xFFB95319))
        }
    }
}

@Composable
fun LocalStallImage(uri: Uri, contentDescription: String?, modifier: Modifier = Modifier) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val image by produceState("", uri) {
        value = runCatching { stallPhotoBase64(context, uri) }.getOrDefault("")
    }
    StallImage(image, contentDescription, modifier)
}
