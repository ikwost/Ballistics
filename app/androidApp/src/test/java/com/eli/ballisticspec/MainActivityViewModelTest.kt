package com.eli.ballisticspec

import android.content.Intent
import android.net.Uri
import androidx.navigation3.runtime.NavKey
import app.cash.turbine.test
import com.eli.ballisticspec.core.model.AppStartScreen
import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.domain.usecase.ObserveUserSettingsUseCase
import com.eli.ballisticspec.ui.navigation.AppDestinations
import com.eli.ballisticspec.ui.navigation.toNavKey
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MainActivityViewModelTest {

    private lateinit var observeUserSettingsUseCase: ObserveUserSettingsUseCase
    private lateinit var useCases: MainActivityUseCases
    private lateinit var viewModel: MainActivityViewModel

    @Before
    fun setUp() {
        observeUserSettingsUseCase = mockk()
        every { observeUserSettingsUseCase() } returns flowOf(UserSettings())
        useCases = MainActivityUseCases(observeUserSettingsUseCase)
        viewModel = MainActivityViewModel(useCases)
    }

    @Test
    fun fromIntentOrNull_returns_null_when_intent_is_null() {
        assertNull(AppDestinations.fromIntentOrNull(null))
    }

    @Test
    fun fromIntentOrNull_returns_null_for_standard_launcher_intent() {
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        assertNull(AppDestinations.fromIntentOrNull(launcherIntent))
    }

    @Test
    fun fromIntentOrNull_returns_null_for_blank_or_unknown_uri() {
        val blankIntent = Intent(Intent.ACTION_VIEW).apply {
            data = Uri.parse("")
        }
        assertNull(AppDestinations.fromIntentOrNull(blankIntent))

        val unknownIntent = Intent(Intent.ACTION_VIEW).apply {
            data = Uri.parse("app://unknown_feature")
        }
        assertNull(AppDestinations.fromIntentOrNull(unknownIntent))
    }

    private val supportedTokens = mapOf<String, NavKey>(
        "ballistics" to AppDestinations.BallisticTable,
        "target" to AppDestinations.TargetAnalysis,
        "timer" to AppDestinations.ShotTimer,
        "shottimer" to AppDestinations.ShotTimer,
        "hitfactor" to AppDestinations.HitFactor(),
        "scoring" to AppDestinations.HitFactor(),
        "sniper" to AppDestinations.SniperMode,
        "favorites" to AppDestinations.Favorites,
        "profiles" to AppDestinations.Favorites,
        "settings" to AppDestinations.Settings,
        "match" to AppDestinations.MatchManagement,
        "matches" to AppDestinations.MatchManagement
    )

    private fun rawIntent(raw: String) = Intent(Intent.ACTION_VIEW, Uri.parse(raw)).also {
        // Ensure the Android URI fixture has not normalized the adversarial input.
        assertEquals(raw, it.dataString)
    }

    private fun rejectedUris(): List<String> = supportedTokens.keys.flatMap { token ->
        listOf(
            "https://$token", "other://$token", "app:$token", "app:/$token",
            "app://user@$token", "app://$token@unknown", "app://$token:80",
            "app://$token/path", "app://$token//", "app://$token/../",
            "app://$token?", "app://$token?x=1", "app://$token/?",
            "app://$token#", "app://$token#section", "app://$token/#",
            "app://$token%2f", "app://%${token.first().code.toString(16)}${token.drop(1)}",
            "app://$token\\", "app://$token\\path", "app://$token%5c",
            " app://$token", "app://$token ", "app://$token\n", "app://$token\t",
            "APP://$token", "app://${token.uppercase(java.util.Locale.ROOT)}",
            "app://prefix$token", "app://$token-suffix", "app://unknown/$token"
        )
    } + listOf("", " ", "app://unknown", "app://", "app:///timer", "app://t\u0456mer")

    @Test
    fun fromIntentOrNull_accepts_exactly_the_24_root_spellings_and_aliases() {
        supportedTokens.forEach { (token, expected) ->
            listOf("app://$token", "app://$token/").forEach { raw ->
                val intent = rawIntent(raw)
                assertEquals(raw, expected, AppDestinations.fromIntentOrNull(intent))
                assertEquals(raw, expected, viewModel.resolveDeepLink(intent))
            }
        }
    }

    @Test
    fun malformed_uris_are_rejected_and_cold_resolution_falls_back_to_target() {
        rejectedUris().forEach { raw ->
            val intent = rawIntent(raw)
            assertNull(raw, AppDestinations.fromIntentOrNull(intent))
            assertEquals(raw, AppDestinations.TargetAnalysis, AppDestinations.fromIntent(intent))
            assertEquals(raw, AppDestinations.TargetAnalysis, viewModel.resolveDeepLink(intent))
        }
    }

    @Test
    fun deep_links_ignore_extras_and_keep_default_hit_factor_payload() {
        supportedTokens.forEach { (token, expected) ->
            listOf("app://$token", "app://$token/").forEach { raw ->
                val intent = rawIntent(raw).apply {
                    putExtra("initialTimeSeconds", 99.0)
                    putExtra("initialShotsCount", 42)
                    putExtra("sessionId", "untrusted-session")
                    putExtra(Intent.EXTRA_INTENT, Intent(Intent.ACTION_VIEW, Uri.parse("app://settings")))
                    putExtra("destination", "app://settings")
                }
                assertEquals(raw, expected, AppDestinations.fromIntentOrNull(intent))
            }
        }
        assertNull(AppDestinations.fromIntentOrNull(Intent().putExtra("destination", "app://timer")))
    }

    @Test
    fun handleNewIntent_ignores_every_malformed_uri() = runTest {
        viewModel.deepLinkEvents.test {
            rejectedUris().forEach { raw -> viewModel.handleNewIntent(rawIntent(raw)) }
            expectNoEvents()
        }
    }

    @Test
    fun handleNewIntent_emits_every_exact_spelling_with_default_payload_despite_extras() = runTest {
        viewModel.deepLinkEvents.test {
            supportedTokens.forEach { (token, expected) ->
                listOf("app://$token", "app://$token/").forEach { raw ->
                    viewModel.handleNewIntent(rawIntent(raw).putExtra("sessionId", "untrusted-session"))
                    assertEquals(raw, expected, awaitItem())
                    expectNoEvents()
                }
            }
        }
    }

    @Test
    fun fromIntent_falls_back_to_TargetAnalysis_for_launcher_or_null_or_unknown() {
        assertEquals(AppDestinations.TargetAnalysis, AppDestinations.fromIntent(null))

        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        assertEquals(AppDestinations.TargetAnalysis, AppDestinations.fromIntent(launcherIntent))

        val unknownIntent = Intent(Intent.ACTION_VIEW, Uri.parse("app://unknown"))
        assertEquals(AppDestinations.TargetAnalysis, AppDestinations.fromIntent(unknownIntent))
    }

    @Test
    fun resolveDeepLink_returns_target_for_launcher_intent_and_resolves_deep_links() {
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        assertEquals(AppDestinations.TargetAnalysis, viewModel.resolveDeepLink(launcherIntent))

        val ballisticsIntent = Intent(Intent.ACTION_VIEW, Uri.parse("app://ballistics"))
        assertEquals(AppDestinations.BallisticTable, viewModel.resolveDeepLink(ballisticsIntent))
    }

    @Test
    fun handleNewIntent_does_not_emit_when_resuming_from_launcher_or_another_app() = runTest {
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        viewModel.deepLinkEvents.test {
            viewModel.handleNewIntent(launcherIntent)
            viewModel.handleNewIntent(null)
            viewModel.handleNewIntent(Intent(Intent.ACTION_VIEW, Uri.parse("app://unknown")))

            expectNoEvents()
        }
    }

    @Test
    fun handleNewIntent_emits_when_valid_deep_link_is_received() = runTest {
        val ballisticsIntent = Intent(Intent.ACTION_VIEW, Uri.parse("app://ballistics"))
        val timerIntent = Intent(Intent.ACTION_VIEW, Uri.parse("app://timer"))

        viewModel.deepLinkEvents.test {
            viewModel.handleNewIntent(ballisticsIntent)
            assertEquals(AppDestinations.BallisticTable, awaitItem())

            viewModel.handleNewIntent(timerIntent)
            assertEquals(AppDestinations.ShotTimer, awaitItem())

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun resolveStartDestination_routes_normal_and_null_intents_to_each_configured_start_screen() {
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val unknownIntent = Intent(Intent.ACTION_VIEW, Uri.parse("app://unknown"))

        AppStartScreen.entries.forEach { screen ->
            val expected = screen.toNavKey()
            assertEquals(expected, viewModel.resolveStartDestination(null, screen))
            assertEquals(expected, viewModel.resolveStartDestination(launcherIntent, screen))
            assertEquals(expected, viewModel.resolveStartDestination(unknownIntent, screen))
            assertEquals(expected, AppDestinations.fromIntent(launcherIntent, fallback = expected))
        }
    }

    @Test
    fun resolveStartDestination_preserves_explicit_deep_links_over_configured_start_screen() {
        AppStartScreen.entries.forEach { configuredStart ->
            supportedTokens.forEach { (token, expected) ->
                listOf("app://$token", "app://$token/").forEach { raw ->
                    val intent = rawIntent(raw)
                    assertEquals(
                        "Deep link $raw should override start screen $configuredStart",
                        expected,
                        viewModel.resolveStartDestination(intent, configuredStart)
                    )
                }
            }
        }
    }
}
