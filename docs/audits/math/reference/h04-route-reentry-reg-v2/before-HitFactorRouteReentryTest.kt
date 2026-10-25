package com.eli.ballisticspec.ui.navigation

import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** H04_REENTRY_HIGH_REG_HANDOFF_V2: frozen black-box ownership regressions. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34], qualifiers="w600dp-h1000dp-xhdpi", application=android.app.Application::class)
class HitFactorRouteReentryTest {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var f: HitFactorRouteReentryFixture
    @Before fun setup() { f=HitFactorRouteReentryFixture(compose); f.mount() }
    @After fun teardown() { if (::f.isInitialized) f.close() }

    @Test fun savedHistoryAEditThenSavedHistoryBUsesBTransfer() {
        f.history("savedA"); f.assertFresh(12.34,6,"savedA","12.34")
        assertEquals(30.0/12.34,f.state().score.hitFactor,1e-12)
        val a=f.constructed.last(); f.edit(); f.assertEditedA(); f.exit()
        f.history("savedB"); f.assertB(); assertNotSame(a,f.constructed.last())
    }
    @Test fun sameSavedAExitAndReturnKeepsEdits() {
        f.history("savedA"); val a=f.constructed.last(); f.edit(); f.assertEditedA(); val s=f.state()
        f.exit(); f.history("savedA"); assertSame(a,f.constructed.last()); assertEquals(s,f.state()); f.assertEditedA()
    }
    @Test fun savedAThenBThenSavedAKeepsBothEditedStates() {
        f.history("savedA"); f.edit(); val a=f.state(); val avm=f.constructed.last(); f.exit()
        f.history("savedB"); f.assertB(); assertNotSame(avm,f.constructed.last()); f.edit("3.00"); val b=f.state(); val bvm=f.constructed.last()
        f.exit(); f.history("savedA"); assertSame(avm,f.constructed.last()); assertEquals(a,f.state())
        f.exit(); f.history("savedB"); assertSame(bvm,f.constructed.last()); assertEquals(b,f.state())
    }
    @Test fun sameRouteRecompositionKeepsRawDraftAndScore() {
        f.route(); f.edit("7."); val a=f.state(); val vm=f.constructed.last()
        assertEquals("7.",a.rawTimeString)
        compose.runOnIdle { f.recomposition++ }; f.settle()
        assertSame(vm,f.constructed.last()); assertEquals(a,f.state()); compose.onNode(hasSetTextAction()).assertTextContains("7.")
    }
    @Test fun configurationRecreationRetainsEditedRouteOwner() {
        f.route(); f.edit(); val a=f.state(); val vm=f.constructed.last(); val old=f.activity; val store=old.viewModelStore
        compose.runOnIdle { f.controller.recreate() }; f.settle()
        assertNotSame(old,f.activity); assertEquals(true,old.configurationDestroy); assertSame(store,f.activity.viewModelStore)
        assertSame(vm,f.constructed.last()); assertEquals(a,f.state()); f.assertEditedA()
        compose.onNode(hasSetTextAction()).assertTextContains("7.00")
    }
    @Test fun differentSavedIdsWithIdenticalMetricsAreIndependent() {
        f.route(); f.edit(); val a=f.state(); val vm=f.constructed.last()
        f.route(id="savedB"); f.assertFresh(12.34,6,"savedB","12.34"); assertNotSame(vm,f.constructed.last())
        f.route(); assertSame(vm,f.constructed.last()); assertEquals(a,f.state())
    }
    @Test fun nullEmptyLiteralNullAndZeroIdsAreDistinct() { checkIds(listOf(null,"","null","0")) }
    @Test fun sameIdChangedCountAndTimeAreIndependent() {
        f.route(); f.edit(); val a=f.state(); val vm=f.constructed.last()
        f.route(count=7); f.assertFresh(12.34,7,"savedA","12.34"); assertNotSame(vm,f.constructed.last()); f.edit("8.00"); val b=f.state()
        f.route(time=13.34,count=7); f.assertFresh(13.34,7,"savedA","13.34"); f.edit("9.00"); val c=f.state()
        f.route(); assertEquals(a,f.state()); f.route(count=7); assertEquals(b,f.state())
        f.route(time=13.34,count=7); assertEquals(c,f.state())
    }
    @Test fun rawDoubleChangesThatRoundEquallyAreIndependent() {
        f.route(); f.edit(); val a=f.state(); val vm=f.constructed.last()
        f.route(time=Math.nextUp(12.34)); f.assertFresh(12.34,6,"savedA","12.34"); assertNotSame(vm,f.constructed.last())
        f.edit("8.00"); val b=f.state(); f.route(); assertEquals(a,f.state())
        f.route(time=Math.nextUp(12.34)); assertEquals(b,f.state())
    }
    @Test fun delimiterBearingIdsDoNotAliasAnotherTuple() { checkIds(listOf("","N","null","0","a:b","a|b","1:a","\uD83D\uDE00:x")) }
    @Test fun realDefaultDeepLinkDoesNotReuseSavedTransfer() {
        f.route(); f.edit(); val vm=f.constructed.last()
        compose.runOnIdle { f.resolver.handleNewIntent(Intent(Intent.ACTION_VIEW,Uri.parse("app://hitfactor"))) }; f.settle()
        f.assertFresh(5.0,0,null,"5.00",timer=null); assertNotSame(vm,f.constructed.last())
        assertEquals(0,f.state().score.rawPoints); assertEquals(0.0,f.state().score.hitFactor,0.0)
        f.trace("in-process resolver/event integration; OS intent delivery NOT_RUN")
    }
    @Test fun identicalNullIdTupleResumeKeepsEditsWithoutClaimingNewOrigin() {
        f.route(id=null); f.edit(); val a=f.state(); val vm=f.constructed.last(); f.exit()
        f.route(id=null); assertSame(vm,f.constructed.last()); assertEquals(a,f.state())
        f.trace("identical null-ID recordings indistinguishable; recording origin APP-16 remains OPEN")
    }
    private fun checkIds(ids:List<String?>) {
        val states=linkedMapOf<String?,com.eli.ballisticspec.feature.hitfactor.ui.HitFactorUiState.Ready>()
        val owners=mutableListOf<com.eli.ballisticspec.feature.hitfactor.ui.HitFactorViewModel>()
        ids.forEachIndexed { i,id ->
            f.route(id=id); f.assertFresh(12.34,6,id,"12.34")
            val vm=f.constructed.last(); owners.forEach { assertNotSame(it,vm) }; owners+=vm
            f.edit("${7+i}.00"); states[id]=f.state()
        }
        ids.forEachIndexed { i,id -> f.route(id=id); assertSame(owners[i],f.constructed.last()); assertEquals(states[id],f.state()) }
    }
}
