package com.eli.ballisticspec.ui.settings.preview

import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.LocaleList
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticPreviewEnvironment
import java.util.Locale

// Small predecoded debug bitmap, 128x96 physical pixels. No camera, URI, decoder or target geometry claims.
private fun syntheticPilotBitmap(): Bitmap = Bitmap.createBitmap(128, 96, Bitmap.Config.ARGB_8888).apply {
    val canvas = Canvas(this)
    val paint = Paint().apply { isAntiAlias = false }
    for (y in 0 until 6) for (x in 0 until 8) {
        paint.color = if ((x + y) % 2 == 0) Color.WHITE else Color.LTGRAY
        canvas.drawRect(x * 16f, y * 16f, (x + 1) * 16f, (y + 1) * 16f, paint)
    }
    paint.color = Color.BLACK
    paint.strokeWidth = 2f
    canvas.drawLine(64f, 0f, 64f, 96f, paint)
    canvas.drawLine(0f, 48f, 128f, 48f, paint)
    paint.color = Color.RED
    canvas.drawCircle(80f, 32f, 5f, paint)
}

@Preview(name = "Pilot - bitmap German landscape", widthDp = 800, heightDp = 360, locale = "de", fontScale = 1f)
@Composable
private fun PreviewBitmapGermanLandscape() {
    val context = LocalContext.current
    val currentConfiguration = LocalConfiguration.current
    // Layoutlib can report a phone's portrait resources despite landscape preview bounds.
    // Keep the actual Context, Resources and Compose configuration coherent; retain density.
    val landscapeContext = remember(context, currentConfiguration) {
        context.createConfigurationContext(Configuration(currentConfiguration).apply {
            screenWidthDp = 800
            screenHeightDp = 360
            smallestScreenWidthDp = 360
            orientation = Configuration.ORIENTATION_LANDSCAPE
            setLocales(LocaleList(Locale.GERMAN))
            setLayoutDirection(Locale.GERMAN)
        })
    }
    val configuration = landscapeContext.resources.configuration
    check(configuration.screenWidthDp == 800 && configuration.screenHeightDp == 360)
    check(configuration.orientation == Configuration.ORIENTATION_LANDSCAPE)
    check(configuration.locales[0].language == "de")
    check(configuration.densityDpi == currentConfiguration.densityDpi)
    CompositionLocalProvider(LocalContext provides landscapeContext,
        LocalResources provides landscapeContext.resources, LocalConfiguration provides configuration,
        LocalLayoutDirection provides LayoutDirection.Ltr) {
        BallisticPreviewEnvironment(darkTheme = false) {
            Column(Modifier.padding(16.dp)) {
                Text(stringResource(R.string.settings_title))
                Image(remember { syntheticPilotBitmap().asImageBitmap() }, contentDescription = null, modifier = Modifier.size(256.dp, 192.dp))
            }
        }
    }
}
