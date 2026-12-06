package org.onmyway.project.core.media

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import java.io.ByteArrayOutputStream

@Composable
actual fun rememberImagePicker(onPicked: (ByteArray?) -> Unit): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            onPicked(bytes)
        } else {
            onPicked(null)
        }
    }
    return remember {
        {
            launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
    }
}

actual fun compressForUpload(bytes: ByteArray): ByteArray {
    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)

    val origW = opts.outWidth
    val origH = opts.outHeight
    if (origW <= 0 || origH <= 0) return bytes

    val maxDim = 1600
    var sampleSize = 1
    while (origW / sampleSize > maxDim || origH / sampleSize > maxDim) {
        sampleSize *= 2
    }

    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts) ?: return bytes

    val curW = bitmap.width
    val curH = bitmap.height
    val scale = if (curW > maxDim || curH > maxDim) {
        maxDim.toFloat() / maxOf(curW, curH)
    } else 1.0f

    val scaledBitmap = if (scale < 1.0f) {
        Bitmap.createScaledBitmap(bitmap, (curW * scale).toInt(), (curH * scale).toInt(), true)
    } else {
        bitmap
    }

    val stream = ByteArrayOutputStream()
    scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 80, stream)
    return stream.toByteArray()
}
