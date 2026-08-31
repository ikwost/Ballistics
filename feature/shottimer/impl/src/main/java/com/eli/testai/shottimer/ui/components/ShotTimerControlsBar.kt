package com.eli.testai.shottimer.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eli.testai.core.common.R
import com.eli.testai.core.designsystem.ui.icon.BallisticIcons
import com.eli.testai.core.model.TimerState

private val StartGreen = Color(0xFF00C853)

@Composable
fun ShotTimerControlsBar(
    timerState: TimerState,
    hasRecordedSplits: Boolean,
    onStartClick: () -> Unit,
    onStopClick: () -> Unit,
    onResetClick: () -> Unit,
    onSaveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isRunning = timerState is TimerState.Recording ||
            timerState is TimerState.Delay ||
            timerState is TimerState.Beep

    val cdStart = stringResource(R.string.shot_timer_start)
    val cdStop = stringResource(R.string.shot_timer_stop)
    val cdSave = stringResource(R.string.btn_save)
    val cdReset = stringResource(R.string.shot_timer_reset)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isRunning) {
            Button(
                onClick = onStopClick,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .semantics { contentDescription = cdStop }
            ) {
                Icon(
                    imageVector = BallisticIcons.RemoveCircle,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = cdStop,
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp
                )
            }
        } else if (hasRecordedSplits) {
            OutlinedButton(
                onClick = onResetClick,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .size(56.dp)
                    .semantics { contentDescription = cdReset }
            ) {
                Icon(
                    imageVector = BallisticIcons.Refresh,
                    contentDescription = cdReset,
                    modifier = Modifier.size(24.dp)
                )
            }

            Button(
                onClick = onStartClick,
                colors = ButtonDefaults.buttonColors(containerColor = StartGreen),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp)
                    .semantics { contentDescription = cdStart }
            ) {
                Text(
                    text = cdStart,
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp,
                    color = Color.White
                )
            }

            Button(
                onClick = onSaveClick,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .size(56.dp)
                    .semantics { contentDescription = cdSave }
            ) {
                Icon(
                    imageVector = BallisticIcons.Save,
                    contentDescription = cdSave,
                    modifier = Modifier.size(24.dp)
                )
            }
        } else {
            Button(
                onClick = onStartClick,
                colors = ButtonDefaults.buttonColors(containerColor = StartGreen),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .semantics { contentDescription = cdStart }
            ) {
                Text(
                    text = cdStart,
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp,
                    color = Color.White
                )
            }
        }
    }
}
