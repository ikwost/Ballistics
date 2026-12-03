package com.eli.ballisticspec.feature.sniper.ui.match

import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.model.Sector
import com.eli.ballisticspec.core.model.SectorWithStages
import com.eli.ballisticspec.core.model.Stage
import com.eli.ballisticspec.core.model.StageWithCards
import com.eli.ballisticspec.core.model.TargetCard
import com.eli.ballisticspec.core.model.TargetCardWithEntries
import com.eli.ballisticspec.core.model.TargetEntry
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w500dp-h1400dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MatchManagementContentTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun engageForwardsAllCardsEntriesThroughRuntimeWrapper() {
        val first = TargetEntry("entry-a", "card-a", "A", 300f)
        val second = TargetEntry("entry-b", "card-b", "B", 500f)
        val stage = StageWithCards(
            stage = Stage("stage", "sector", "Stage"),
            cards = listOf(
                TargetCardWithEntries(TargetCard("card-a", "stage"), listOf(first)),
                TargetCardWithEntries(TargetCard("card-b", "stage"), listOf(second))
            )
        )
        val state = MatchManagementUiState(
            sectors = listOf(SectorWithStages(Sector("sector", "Match", createdAtEpochMillis = 0L), listOf(stage))),
            selectedSectorId = "sector",
            expandedStageIds = setOf("stage")
        )
        val viewModel = fixedViewModel(state)
        var loaded: List<TargetEntry>? = null
        rule.setContent {
            MaterialTheme {
                MatchManagementScreen({}, { loaded = it }, viewModel = viewModel)
            }
        }

        rule.onNodeWithText(context.getString(R.string.match_stage_engage_button)).performClick()

        rule.runOnIdle { assertEquals(listOf(first, second), loaded) }
    }

    @Test
    fun exportCopyWritesExactPayloadThroughRuntimeClipboardCallback() {
        val payload = "exact-export-payload+/="
        // Only a dialog branch fixture; this test makes no QR-generation or scanning claim.
        val state = MatchManagementUiState(
            qrCodeBitmap = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888),
            qrCodePayload = payload,
            isExportDialogVisible = true
        )
        val viewModel = fixedViewModel(state)
        rule.setContent {
            MaterialTheme {
                MatchManagementScreen({}, {}, viewModel = viewModel)
            }
        }

        rule.onNodeWithText(context.getString(R.string.match_qr_copy_button)).performClick()

        rule.runOnIdle {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            assertEquals(payload, clipboard.primaryClip?.getItemAt(0)?.text?.toString())
            assertEquals(context.getString(R.string.match_qr_clipboard_label), clipboard.primaryClipDescription?.label)
        }
    }

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private fun fixedViewModel(state: MatchManagementUiState): MatchManagementViewModel =
        mockk<MatchManagementViewModel>(relaxed = true).also {
            every { it.uiState } returns MutableStateFlow(state)
        }
}
