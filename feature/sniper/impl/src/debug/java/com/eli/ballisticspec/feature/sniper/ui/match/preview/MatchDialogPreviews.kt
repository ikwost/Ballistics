package com.eli.ballisticspec.feature.sniper.ui.match.preview

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.Preview
import com.eli.ballisticspec.core.ui.qr.QrCodeGenerator

@Preview(name = "Match create sector dialog", widthDp = 600, heightDp = 900, locale = "en")
@Composable
private fun MatchCreateSectorPreview() = MatchManagementPreview(MatchManagementPreviewFixtures.empty.copy(isCreateSectorDialogVisible = true))

@Preview(name = "Match create stage dialog", widthDp = 600, heightDp = 900, locale = "en")
@Composable
private fun MatchCreateStagePreview() = MatchManagementPreview(MatchManagementPreviewFixtures.populated.copy(isCreateStageDialogVisible = true, targetSectorIdForNewStage = "preview-sector-1"))

@Preview(name = "Match create target dialog", widthDp = 600, heightDp = 900, locale = "en")
@Composable
private fun MatchCreateTargetPreview() = MatchManagementPreview(MatchManagementPreviewFixtures.populated.copy(isCreateTargetDialogVisible = true, targetCardIdForNewTarget = "preview-card-1"))

@Preview(name = "Match import dialog", widthDp = 600, heightDp = 900, locale = "en")
@Composable
private fun MatchImportPreview() = MatchManagementPreview(MatchManagementPreviewFixtures.populated.copy(isImportDialogVisible = true))

@Preview(name = "Match export QR", widthDp = 600, heightDp = 900, locale = "en")
@Composable
private fun MatchExportQrPreview() {
    // Deterministic technical payload illustrates the QR, not an import/export round-trip.
    val payload = "BallisticSpec preview match 2024-01-01"
    val qrBitmap = remember { QrCodeGenerator.generateQrBitmap(payload, 512, 4) }
    MatchManagementPreview(MatchManagementPreviewFixtures.populated.copy(qrCodeBitmap = qrBitmap, qrCodePayload = payload, isExportDialogVisible = true))
}
