package com.eli.ballisticspec.feature.sniper.ui.match
import com.eli.ballisticspec.core.model.WindSpeedUnit
import org.junit.Test
import org.junit.Assert.*
import java.util.Locale
class MatchWindDraftTest {
 @Test fun blankAndZeroRemainDistinctThroughAllUnits() {
  val draft = MatchWindDraft(WindSpeedUnit.METERS_PER_SECOND)
  assertTrue(draft.snapshot.valid); assertNull(draft.snapshot.canonicalMps)
  for (unit in WindSpeedUnit.entries) { draft.represent(unit); assertEquals("", draft.snapshot.rawText); assertNull(draft.snapshot.canonicalMps) }
  draft.edit("0", draft.token())
  for (unit in WindSpeedUnit.entries) { draft.represent(unit); assertEquals(0f, draft.snapshot.canonicalMps); assertTrue(draft.snapshot.valid) }
 }
 @Test fun canonicalIsConvertedOnlyForActualEditsAndTrailingDecimalSurvivesEcho() {
  val draft = MatchWindDraft(WindSpeedUnit.MILES_PER_HOUR)
  draft.edit("10.", draft.token()); val canonical = draft.snapshot.canonicalMps
  assertEquals(10.0 * 0.44704f.toDouble(), canonical!!.toDouble(), 0.000001)
  draft.represent(WindSpeedUnit.MILES_PER_HOUR); assertEquals("10.", draft.snapshot.rawText)
  for (unit in WindSpeedUnit.entries) { draft.represent(unit); val text = draft.snapshot.rawText; draft.edit(text, draft.token()); assertEquals(canonical, draft.snapshot.canonicalMps) }
 }
 @Test fun invalidRawIsNeverReinterpretedOnUnitChangeAndExplicitEditRecovers() {
  val draft = MatchWindDraft(WindSpeedUnit.METERS_PER_SECOND)
  draft.edit("5", draft.token()); draft.edit("60", draft.token()); assertFalse(draft.snapshot.valid)
  for (unit in WindSpeedUnit.entries) { draft.represent(unit); assertEquals("60", draft.snapshot.rawText); assertFalse(draft.snapshot.valid); assertNull(draft.snapshot.canonicalMps) }
  draft.edit("10", draft.token()); assertTrue(draft.snapshot.valid)
 }
 @Test fun finiteAndDoubleBoundsBeforeFloatNarrowing() {
  for (unit in WindSpeedUnit.entries) {
   val d = MatchWindDraft(unit)
   for (bad in listOf("NaN", "Infinity", "-Infinity", "1e400", "-1e-999", "-0.000000000000001", "n/a")) { d.edit(bad, d.token()); assertFalse("$unit $bad", d.snapshot.valid) }
   d.represent(WindSpeedUnit.METERS_PER_SECOND)
   for (bad in listOf("50.00000001", "-0.00000001")) { d.edit(bad, d.token()); assertFalse(bad, d.snapshot.valid) }
   d.edit("50", d.token()); assertTrue(d.snapshot.valid); assertEquals(50f, d.snapshot.canonicalMps)
  }
 }
 @Test fun strictConvertedUpperBoundHasNoEpsilon() {
  for (unit in WindSpeedUnit.entries) {
   val d = MatchWindDraft(unit)
   val factor = when(unit) {
    WindSpeedUnit.METERS_PER_SECOND -> 1.0
    WindSpeedUnit.MILES_PER_HOUR -> 0.44704f.toDouble()
    WindSpeedUnit.KNOTS -> 1.150779f.toDouble() * 0.44704f.toDouble()
    WindSpeedUnit.KILOMETERS_PER_HOUR -> 0.621371f.toDouble() * 0.44704f.toDouble()
   }
   d.edit((49.999999 / factor).toString(), d.token()); assertTrue(unit.toString(), d.snapshot.valid)
   d.edit((50.000001 / factor).toString(), d.token()); assertFalse(unit.toString(), d.snapshot.valid)
  }
 }
 @Test fun staleUnitGenerationEditAndConfirmAreRejectedIncludingRoundTrip() {
  val d=MatchWindDraft(WindSpeedUnit.METERS_PER_SECOND); d.edit("4",d.token());val old=d.token()
  d.represent(WindSpeedUnit.KNOTS);d.represent(WindSpeedUnit.METERS_PER_SECOND)
  d.edit("8",old);assertEquals(4f,d.snapshot.canonicalMps)
  var calls=0;assertFalse(d.confirm(old){calls++});assertEquals(0,calls)
  d.edit("NaN",d.token());assertFalse(d.confirm(d.token()){calls++});assertEquals(0,calls)
  d.edit("5",d.token());assertTrue(d.confirm(d.token()){assertEquals(5f,it);calls++});assertEquals(1,calls)
 }
 @Test fun disposalAndReplacementHaveIndependentFreshOwnership() {
  val old=MatchWindDraft(WindSpeedUnit.KNOTS);old.edit("8",old.token());val token=old.token();old.invalidate()
  old.edit("10",token);assertFalse(old.confirm(token){fail()})
  val fresh=MatchWindDraft(WindSpeedUnit.KNOTS);assertEquals("",fresh.snapshot.rawText);assertNull(fresh.snapshot.canonicalMps)
  fresh.edit("10",token);assertEquals("",fresh.snapshot.rawText)
 }
 @Test fun germanLocaleStillUsesParseableUsText() {
  val prior=Locale.getDefault();Locale.setDefault(Locale.GERMANY)
  try { val d=MatchWindDraft(WindSpeedUnit.METERS_PER_SECOND);d.edit("4.5",d.token());d.represent(WindSpeedUnit.MILES_PER_HOUR);assertEquals("10.1",d.snapshot.rawText);d.edit("4,5",d.token());assertFalse(d.snapshot.valid) } finally {Locale.setDefault(prior)}
 }
}
