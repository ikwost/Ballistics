package com.eli.ballisticspec.ui.favorites.preview

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.tooling.preview.Preview

/** Synthetic 320 x 180 checkerboard/photo marker; no provider, Coil request or file ownership. */
@Composable
private fun profileImagePainter(): BitmapPainter = remember {
    val bitmap = Bitmap.createBitmap(320, 180, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint()
    for (row in 0 until 9) for (column in 0 until 16) {
        paint.color = if ((row + column) % 2 == 0) 0xffe3ded0.toInt() else 0xffc3d5d6.toInt()
        canvas.drawRect(column * 20f, row * 20f, (column + 1) * 20f, (row + 1) * 20f, paint)
    }
    paint.color = 0xff315958.toInt()
    canvas.drawRect(50f, 82f, 270f, 98f, paint)
    canvas.drawRect(80f, 60f, 180f, 75f, paint)
    canvas.drawRect(65f, 98f, 100f, 125f, paint)
    paint.color = 0xffbd492e.toInt()
    canvas.drawCircle(280f, 28f, 12f, paint)
    BitmapPainter(bitmap.asImageBitmap())
}

@Preview(name = "Profile photo - present", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun ProfileImagePresentPreview() = ProfileFormPreview(
    ProfileFormPreviewFixtures.complete.copy(selectedImageUri = "preview:synthetic-photo"),
    imagePainter = profileImagePainter()
)

@Preview(name = "Profile photo - absent", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun ProfileImageAbsentPreview() = ProfileFormPreview(ProfileFormPreviewFixtures.complete)

@Preview(name = "Profile precision - complete form", widthDp = 600, heightDp = 2800, locale = "en")
@Composable
private fun ProfilePrecisionCompletePreview() = ProfileFormPreview(ProfileFormPreviewFixtures.precision)
