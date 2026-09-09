package com.eli.ballisticspec.ui.target.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons

/**
 * High-visibility celebratory banner displayed when the rifle is perfectly zeroed
 * (elevation and windage clicks are both 0).
 */
@Composable
fun TurretZeroedBanner(
    modifier: Modifier = Modifier
) {
    val emeraldDark = Color(0xFF1B5E20)
    val emeraldLight = Color(0xFF2E7D32)
    val emeraldAccent = Color(0xFF81C784)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF142918),
        border = BorderStroke(
            1.5.dp,
            Brush.horizontalGradient(listOf(emeraldLight, emeraldAccent, emeraldLight))
        ),
        tonalElevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(emeraldDark),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = BallisticIcons.CheckCircle,
                    contentDescription = null,
                    tint = emeraldAccent,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column {
                Text(
                    text = stringResource(R.string.turret_zeroed_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.5.sp,
                    color = Color.White
                )

                Text(
                    text = stringResource(R.string.turret_zeroed_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = emeraldAccent.copy(alpha = 0.9f)
                )
            }
        }
    }
}
