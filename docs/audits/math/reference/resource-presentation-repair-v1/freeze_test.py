"""Freeze literal typed semantic rows before native RED; never reads live desired XML."""
from pathlib import Path
import json, re, hashlib
ROOT=Path(__file__).resolve().parents[5]; OUT=Path(__file__).resolve().parent
desired=dict(line.split('=',1) for line in (OUT/'SR99_DESIRED_VALUES_V1.txt').read_text(encoding='utf-8').splitlines())
proof=json.loads((ROOT/'docs/audits/math/reference/resource-source-record-v1/serbian-sentinel-findings.json').read_text(encoding='utf-8'))
keys=[r['key'] for r in proof['rows'] if r['direct_caller_occurrences']]
assert len(desired)==99 and len(keys)==64
strings={
 'ballistic_arc_factored_format':['300 yd','100 yd','4.25 in'],
 'coach_vertical_stringing':['8.25 cm','2.50 cm'], 'coach_horizontal_stringing':['9.75 cm','3.25 cm'],
 'offset_low':['1.25 MOA'],'offset_high':['2.75 MIL'],'offset_left':['3.50 cm'],'offset_right':['4.25 in'],
 'label_group_name_format':['Браво'], 'label_length_format':['cm'], 'calibrated_success_title':['5.50 cm'],
 'delete_profile_confirm_msg':['Профил Браво'],'msg_profile_applied':['Профил Чарли'],'msg_profile_saved':['Профил Делта'],
 'msg_err_document_scanner':['Camera unavailable'],'zero_distance_format':['yd'],'distance_label_format':['m'],
 'col_scope_header_format':['MIL'],'col_elevation_header_format':['cm'],'col_speed_header_format':['fps'],'col_energy_header_format':['J'],
 'chart_subtitle_format':['yd',347,'yd'],'custom_title_format':['275 m'],'info_title_format':['MIL'],
 'err_generic_prefix':['Invalid image'],'label_influence_prefix':['MOA / MRAD'],
 'shot_timer_rifle_prefix':['Пушка Ехо'],'shot_timer_tap_to_change_detail':['Indoor'],
 'shot_timer_delete_dialog_msg':['Вежба Фокстрот'],'shot_timer_notes_label':['First shot from holster'],
 'shot_timer_default_caliber_format':['9 mm'],'shot_timer_hf_inc_cd':['A'],'shot_timer_hf_dec_cd':['C'],
 'shot_timer_hf_add_time_cd':['0.25'],'shot_timer_hf_sub_time_cd':['0.50']}
token=re.compile(r'%([1-9]\d*)\$([+]?)(?:\.(\d+))?([sdf])')
def literal(x): return json.dumps(x,ensure_ascii=False).replace('$','\\$') if isinstance(x,str) else repr(x)
rows=[]
for n,key in enumerate(keys,1):
 value=desired[key].replace('\\"','"').replace("\\'", "'")
 specs=list(token.finditer(value)); count=max(int(m[1]) for m in specs)
 args=strings.get(key)
 if args is None:
  args=[None]*count
  for m in specs:
   pos=int(m[1])-1; kind=m[4]
   assert kind!='s',key
   args[pos]=n*7+pos*19 if kind=='d' else n+0.125+pos*0.25
 expected=token.sub(lambda m: str(args[int(m[1])-1]) if m[4] in 'sd' else format(args[int(m[1])-1],('+' if m[2] else '')+'.'+m[3]+'f'),value).replace('%%','%')
 rows.append({'key':key,'arguments':args,'expected':expected,'signature':[m[0] for m in specs]})
with (OUT/'frozen-typed64.json').open('x',encoding='utf-8',newline='\n') as f: json.dump(rows,f,ensure_ascii=False,indent=2); f.write('\n')
source='''package com.eli.ballisticspec.util

import android.content.Context
import android.os.LocaleList
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.model.HitFactorScore
import com.eli.ballisticspec.core.model.ScoringPowerFactor
import com.eli.ballisticspec.feature.hitfactor.ui.generateHitFactorShareText
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

/** Compiled resources, literal typed outputs frozen before RED. Native translation quality is unverified. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ResourcePresentationSemanticTest {
    private fun context(tag: String): Context {
        val app = ApplicationProvider.getApplicationContext<Context>()
        val config = android.content.res.Configuration(app.resources.configuration)
        config.setLocales(LocaleList(Locale.forLanguageTag(tag)))
        return app.createConfigurationContext(config)
    }
    private data class Row(val key: String, val id: Int, val expected: String, val arguments: Array<Any>)
    private val rows = listOf(
'''
source+=',\n'.join('        Row('+literal(r['key'])+', R.string.'+r['key']+', '+literal(r['expected'])+', arrayOf<Any>('+', '.join(literal(a) for a in r['arguments'])+'))' for r in rows)
source+='''
    )
    @Test fun all64ReachableValuesRetainMeaningUnitsAndPlaceholderPositions() {
        val sr = context("sr")
        assertEquals(64, rows.size)
        assertEquals(64, rows.map { it.key }.toSet().size)
        val failures = rows.mapNotNull { row ->
            val actual = sr.getString(row.id, *row.arguments)
            if (actual == row.expected) null else "${row.key}: expected=${row.expected}; actual=$actual"
        }
        assertEquals(emptyList<String>(), failures)
    }
    @Test fun all99SentinelsAreAbsentIncludingResourceOnlyKeys() {
        val sr = context("sr")
        val ids = listOf(
'''
source+=',\n'.join('            R.string.'+k for k in desired)
source+='''
        )
        assertEquals(99, ids.size)
        assertEquals(emptyList<String>(), ids.mapNotNull { id -> sr.getString(id).takeIf { it.contains("КСИЗ00") } })
    }
    @Test fun literalHumidityDescriptionIsReadWithoutFormatting() {
        val text = context("sr").getString(R.string.zeroing_simple_description)
        assertEquals('''+literal(desired['zeroing_simple_description'])+''', text)
        assertTrue(text.contains("50% RH"))
    }
    @Test fun ordinaryRealShareFormatterUsesCompiledSerbianSummaries() {
        val sr = context("sr")
        val score = HitFactorScore(ScoringPowerFactor.MINOR, aHits = 12, cHits = 3, dHits = 2, misses = 1, stageTimeSeconds = 8.0)
        val text = generateHitFactorShareText(sr, score, "Major", "Minor")
        for (expected in listOf("Поени: 61 / 90 (67.8%)", "Време: 8.00 s", "Тачност: 94.4%", "Побољшање C→A: највише +0.26 s", "Надокнада промашаја: највише +1.97 s")) {
            assertTrue(expected, text.contains(expected))
        }
        assertFalse(text.contains("КСИЗ00"))
    }
    @Test fun quarterMoaIndependentAngleReferenceRoundsTo026Inches() {
        // 100 international yards = 3600 inches; 1/4 MOA = pi/43200 radians.
        assertEquals(0.26179938826065785, 3600.0 * kotlin.math.tan(kotlin.math.PI / 43200.0), 1e-12)
        assertTrue(0.26179938826065785 >= 0.255 && 0.26179938826065785 < 0.265)
    }
}
'''
target=ROOT/'app/src/test/java/com/eli/ballisticspec/util/ResourcePresentationSemanticTest.kt'
with target.open('x',encoding='utf-8',newline='\n') as f: f.write(source)
with (OUT/'frozen-test.kt.snapshot').open('x',encoding='utf-8',newline='\n') as f:f.write(source)
print('Frozen64 typed rows and native test source: '+hashlib.sha256(source.encode()).hexdigest())
