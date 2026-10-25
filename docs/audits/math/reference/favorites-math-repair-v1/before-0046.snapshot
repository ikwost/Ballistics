package com.eli.ballisticspec.util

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
        Row("scale_inches_format", R.string.scale_inches_format, "1,1\"", arrayOf<Any>(1.125)),
        Row("inches_format", R.string.inches_format, "2,1 инча", arrayOf<Any>(2.125)),
        Row("scale_cm_format", R.string.scale_cm_format, "3,1 cm", arrayOf<Any>(3.125)),
        Row("cm_format", R.string.cm_format, "4,1 cm", arrayOf<Any>(4.125)),
        Row("format_inches_val", R.string.format_inches_val, "5,125 in", arrayOf<Any>(5.125)),
        Row("format_cm_val", R.string.format_cm_val, "6,13 cm", arrayOf<Any>(6.125)),
        Row("format_moa_val", R.string.format_moa_val, "7,13 MOA", arrayOf<Any>(7.125)),
        Row("format_mil_val", R.string.format_mil_val, "8,13 MIL", arrayOf<Any>(8.125)),
        Row("label_shots_count", R.string.label_shots_count, "Хици: 63", arrayOf<Any>(63)),
        Row("ballistic_arc_factored_format", R.string.ballistic_arc_factored_format, "Балистички лук је урачунат: мета на 300 yd при упуцавању на 100 yd. Очекивани пад од 4.25 in је компензован.", arrayOf<Any>("300 yd", "100 yd", "4.25 in")),
        Row("coach_vertical_stringing", R.string.coach_vertical_stringing, "Откривено је вертикално низање (висина 8.25 cm наспрам ширине 2.50 cm). Проверите варијацију брзине на устима цеви (ES/SD), ритам дисања или стабилност ослонца.", arrayOf<Any>("8.25 cm", "2.50 cm")),
        Row("coach_horizontal_stringing", R.string.coach_horizontal_stringing, "Откривено је хоризонтално низање (ширина 9.75 cm наспрам висине 3.25 cm). Проверите ударе ветра, бочно повлачење/гурање окидача или нагиб пушке.", arrayOf<Any>("9.75 cm", "3.25 cm")),
        Row("offset_low", R.string.offset_low, "1.25 MOA НИСКО", arrayOf<Any>("1.25 MOA")),
        Row("offset_high", R.string.offset_high, "2.75 MIL ВИСОКО", arrayOf<Any>("2.75 MIL")),
        Row("offset_left", R.string.offset_left, "3.50 cm ЛЕВО", arrayOf<Any>("3.50 cm")),
        Row("offset_right", R.string.offset_right, "4.25 in ДЕСНО", arrayOf<Any>("4.25 in")),
        Row("label_group_name_format", R.string.label_group_name_format, "Група Браво", arrayOf<Any>("Браво")),
        Row("label_length_format", R.string.label_length_format, "Дужина (in)", arrayOf<Any>("in")),
        Row("calibrated_success_title", R.string.calibrated_success_title, "Размера је подешена: 5.50 cm", arrayOf<Any>("5.50 cm")),
        Row("delete_profile_confirm_msg", R.string.delete_profile_confirm_msg, "Да ли сте сигурни да желите да избришете „Профил Браво“?", arrayOf<Any>("Профил Браво")),
        Row("msg_profile_applied", R.string.msg_profile_applied, "Профил „Профил Чарли“ је примењен на сесију", arrayOf<Any>("Профил Чарли")),
        Row("msg_profile_saved", R.string.msg_profile_saved, "Профил „Профил Делта“ је сачуван у фаворите", arrayOf<Any>("Профил Делта")),
        Row("msg_err_document_scanner", R.string.msg_err_document_scanner, "Није могуће покренути скенер докумената: Camera unavailable", arrayOf<Any>("Camera unavailable")),
        Row("zero_distance_format", R.string.zero_distance_format, "Даљина упуцавања (yd)", arrayOf<Any>("yd")),
        Row("distance_label_format", R.string.distance_label_format, "Даљина (m)", arrayOf<Any>("m")),
        Row("col_scope_header_format", R.string.col_scope_header_format, "НИШАН [MIL]", arrayOf<Any>("MIL")),
        Row("col_elevation_header_format", R.string.col_elevation_header_format, "ПАД [cm]", arrayOf<Any>("cm")),
        Row("col_speed_header_format", R.string.col_speed_header_format, "БРЗИНА (fps)", arrayOf<Any>("fps")),
        Row("col_energy_header_format", R.string.col_energy_header_format, "ЕНЕРГИЈА (J)", arrayOf<Any>("J")),
        Row("chart_subtitle_format", R.string.chart_subtitle_format, "Уста цеви (0 yd) до 347 yd", arrayOf<Any>("yd", 347, "yd")),
        Row("custom_title_format", R.string.custom_title_format, "Прилагођено: 275 m", arrayOf<Any>("275 m")),
        Row("info_title_format", R.string.info_title_format, "Информације: MOA", arrayOf<Any>("MOA")),
        Row("err_generic_prefix", R.string.err_generic_prefix, "Грешка: Invalid image", arrayOf<Any>("Invalid image")),
        Row("top_bar_badge_main", R.string.top_bar_badge_main, "Горња трака (#238)", arrayOf<Any>(238)),
        Row("top_bar_badge_overflow", R.string.top_bar_badge_overflow, "Преливни мени (#245)", arrayOf<Any>(245)),
        Row("configure_count_format", R.string.configure_count_format, "Конфигуришите (252)", arrayOf<Any>(252)),
        Row("label_influence_prefix", R.string.label_influence_prefix, "Утицај: MOA / MRAD", arrayOf<Any>("MOA / MRAD")),
        Row("notes_counter_format", R.string.notes_counter_format, "266/300", arrayOf<Any>(266)),
        Row("shot_timer_rifle_prefix", R.string.shot_timer_rifle_prefix, "Пушка: Пушка Ехо", arrayOf<Any>("Пушка Ехо")),
        Row("shot_timer_tap_to_change_detail", R.string.shot_timer_tap_to_change_detail, "Indoor • Додирните да бисте променили", arrayOf<Any>("Indoor")),
        Row("shot_timer_delete_dialog_msg", R.string.shot_timer_delete_dialog_msg, "Да ли сте сигурни да желите да избришете 'Вежба Фокстрот'? Ова радња се не може опозвати.", arrayOf<Any>("Вежба Фокстрот")),
        Row("shot_timer_notes_label", R.string.shot_timer_notes_label, "Напомене: First shot from holster", arrayOf<Any>("First shot from holster")),
        Row("shot_timer_tab_profiles", R.string.shot_timer_tab_profiles, "Профили (301)", arrayOf<Any>(301)),
        Row("shot_timer_trigger_threshold", R.string.shot_timer_trigger_threshold, "Праг окидања: 0,41", arrayOf<Any>(0.41)),
        Row("shot_timer_live_rms", R.string.shot_timer_live_rms, "УЖИВО: 0,27", arrayOf<Any>(0.27)),
        Row("shot_timer_default_caliber_format", R.string.shot_timer_default_caliber_format, "Подразумевано: 9 mm", arrayOf<Any>("9 mm")),
        Row("shot_timer_shot_num_format", R.string.shot_timer_shot_num_format, "Хитац #329", arrayOf<Any>(329)),
        Row("shot_timer_hf_a_hits", R.string.shot_timer_hf_a_hits, "A зона (5 поена)", arrayOf<Any>(5)),
        Row("shot_timer_hf_c_hits", R.string.shot_timer_hf_c_hits, "C зона (3 поена)", arrayOf<Any>(3)),
        Row("shot_timer_hf_d_hits", R.string.shot_timer_hf_d_hits, "D зона (1 поена)", arrayOf<Any>(1)),
        Row("shot_timer_hf_points_summary", R.string.shot_timer_hf_points_summary, "Поени: 7 / 20 (35,0%)", arrayOf<Any>(7, 20, 35.0)),
        Row("shot_timer_hf_time_summary", R.string.shot_timer_hf_time_summary, "Време: 52,13 s", arrayOf<Any>(52.125)),
        Row("shot_timer_hf_accuracy_summary", R.string.shot_timer_hf_accuracy_summary, "Тачност: 53,1%", arrayOf<Any>(53.125)),
        Row("shot_timer_hf_shots_accounted_format", R.string.shot_timer_hf_shots_accounted_format, "Урачунато: 9 / 12 хитаца", arrayOf<Any>(9, 12)),
        Row("shot_timer_hf_shots_uncounted", R.string.shot_timer_hf_shots_uncounted, "Урачунато: 7 / 10 (3 неурачунато)", arrayOf<Any>(7, 10, 3)),
        Row("shot_timer_hf_shots_extra", R.string.shot_timer_hf_shots_extra, "Урачунато: 12 / 10 (+2 додатно)", arrayOf<Any>(12, 10, 2)),
        Row("shot_timer_hf_shots_total_format", R.string.shot_timer_hf_shots_total_format, "Укупно погодака: 15", arrayOf<Any>(15)),
        Row("shot_timer_hf_reset_to_timer", R.string.shot_timer_hf_reset_to_timer, "Тајмер (58,13 s)", arrayOf<Any>(58.125)),
        Row("shot_timer_hf_break_even_ca", R.string.shot_timer_hf_break_even_ca, "Побољшање C→A: највише +59,13 s", arrayOf<Any>(59.125)),
        Row("shot_timer_hf_break_even_miss", R.string.shot_timer_hf_break_even_miss, "Надокнада промашаја: највише +60,13 s", arrayOf<Any>(60.125)),
        Row("shot_timer_hf_inc_cd", R.string.shot_timer_hf_inc_cd, "Повећајте број: A", arrayOf<Any>("A")),
        Row("shot_timer_hf_dec_cd", R.string.shot_timer_hf_dec_cd, "Смањите број: C", arrayOf<Any>("C")),
        Row("shot_timer_hf_add_time_cd", R.string.shot_timer_hf_add_time_cd, "Додајте 0.25 секунди времену стазе", arrayOf<Any>("0.25")),
        Row("shot_timer_hf_sub_time_cd", R.string.shot_timer_hf_sub_time_cd, "Одузмите 0.50 секунди од времена стазе", arrayOf<Any>("0.50"))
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
            R.string.distance_yds_format,
            R.string.distance_yards_format,
            R.string.scale_inches_format,
            R.string.inches_format,
            R.string.scale_cm_format,
            R.string.cm_format,
            R.string.format_inches_val,
            R.string.format_cm_val,
            R.string.format_moa_val,
            R.string.format_mil_val,
            R.string.header_caliber_distance_format,
            R.string.label_shots_count,
            R.string.scope_adjustment_format,
            R.string.label_turret,
            R.string.ballistic_arc_factored_format,
            R.string.coach_vertical_stringing,
            R.string.coach_horizontal_stringing,
            R.string.label_residual_error,
            R.string.offset_low,
            R.string.offset_high,
            R.string.offset_left,
            R.string.offset_right,
            R.string.label_clicks_format,
            R.string.label_notches_format,
            R.string.label_group_name_format,
            R.string.label_length_format,
            R.string.calibrated_format,
            R.string.calibrated_success_title,
            R.string.front_rear_adjustment_format,
            R.string.delete_profile_confirm_msg,
            R.string.msg_profile_applied,
            R.string.msg_profile_saved,
            R.string.msg_err_document_scanner,
            R.string.zero_distance_format,
            R.string.distance_label_format,
            R.string.col_scope_header_format,
            R.string.col_elevation_header_format,
            R.string.col_speed_header_format,
            R.string.col_energy_header_format,
            R.string.chart_subtitle_format,
            R.string.custom_title_format,
            R.string.info_title_format,
            R.string.scale_canvas_format,
            R.string.poa_group_format,
            R.string.es_group_format,
            R.string.badge_zero_distance_format,
            R.string.badge_sight_height_format,
            R.string.badge_velocity_fps_format,
            R.string.badge_grain_bc_format,
            R.string.badge_grain_format,
            R.string.badge_distance_yds_format,
            R.string.err_generic_prefix,
            R.string.badge_metric_summary_imperial,
            R.string.badge_metric_summary_metric,
            R.string.top_bar_swap_hint,
            R.string.top_bar_badge_main,
            R.string.top_bar_badge_overflow,
            R.string.configure_count_format,
            R.string.label_influence_prefix,
            R.string.notes_counter_format,
            R.string.shot_timer_rifle_prefix,
            R.string.shot_timer_tap_to_change_detail,
            R.string.shot_timer_delay_prefix,
            R.string.shot_timer_env_prefix,
            R.string.shot_timer_sens_prefix,
            R.string.shot_timer_lockout_prefix,
            R.string.shot_timer_par_prefix,
            R.string.shot_timer_delete_dialog_msg,
            R.string.shot_timer_notes_label,
            R.string.shot_timer_tab_profiles,
            R.string.shot_timer_trigger_threshold,
            R.string.shot_timer_live_rms,
            R.string.shot_timer_drill_prefix,
            R.string.shot_timer_default_caliber_format,
            R.string.shot_timer_shot_num_format,
            R.string.shot_timer_first_shot_split_format,
            R.string.shot_timer_subsequent_split_format,
            R.string.shot_timer_target_par_format,
            R.string.shot_timer_target_shots_format,
            R.string.shot_timer_hf_a_hits,
            R.string.shot_timer_hf_c_hits,
            R.string.shot_timer_hf_d_hits,
            R.string.shot_timer_hf_points,
            R.string.shot_timer_hf_result,
            R.string.shot_timer_hf_points_summary,
            R.string.shot_timer_hf_time_summary,
            R.string.shot_timer_hf_accuracy_summary,
            R.string.shot_timer_hf_shots_accounted_format,
            R.string.shot_timer_hf_shots_uncounted,
            R.string.shot_timer_hf_shots_extra,
            R.string.shot_timer_hf_shots_total_format,
            R.string.shot_timer_hf_reset_to_timer,
            R.string.shot_timer_hf_break_even_ca,
            R.string.shot_timer_hf_break_even_miss,
            R.string.shot_timer_hf_inc_cd,
            R.string.shot_timer_hf_dec_cd,
            R.string.shot_timer_hf_add_time_cd,
            R.string.shot_timer_hf_sub_time_cd,
            R.string.zeroing_simple_description
        )
        assertEquals(99, ids.size)
        assertEquals(emptyList<String>(), ids.mapNotNull { id -> sr.getString(id).takeIf { it.contains("КСИЗ00") } })
    }
    @Test fun literalHumidityDescriptionIsReadWithoutFormatting() {
        val text = context("sr").getString(R.string.zeroing_simple_description)
        assertEquals("Стандардно упуцавање израчунава путању под претпоставком стандардне атмосфере на нивоу мора (15°C, 1013,25 hPa, 50% RH) и без бочног ветра на даљини упуцавања.", text)
        assertTrue(text.contains("50% RH"))
    }
    @Test fun signedPrecisionAndTacticalAxesRetainUnits() {
        val sr = context("sr")
        assertEquals("-2,500 in", sr.getString(R.string.format_inches_val, -2.5))
        assertEquals("-2,50 cm", sr.getString(R.string.format_cm_val, -2.5))
        assertEquals("-2,50 MOA", sr.getString(R.string.format_moa_val, -2.5))
        assertEquals("-2,50 MIL", sr.getString(R.string.format_mil_val, -2.5))
        assertEquals("Преостала грешка: +2,50 MOA", sr.getString(R.string.label_residual_error, 2.5))
        assertEquals("Преостала грешка: -2,50 MOA", sr.getString(R.string.label_residual_error, -2.5))
        assertEquals("1.25 MOA НИСКО", sr.getString(R.string.offset_low, "1.25 MOA"))
        assertEquals("2.75 MIL ВИСОКО", sr.getString(R.string.offset_high, "2.75 MIL"))
        assertEquals("3.50 cm ЛЕВО", sr.getString(R.string.offset_left, "3.50 cm"))
        assertEquals("4.25 in ДЕСНО", sr.getString(R.string.offset_right, "4.25 in"))
    }
    @Test fun ordinaryRealShareFormatterUsesCompiledSerbianSummaries() {
        val sr = context("sr")
        val score = HitFactorScore(ScoringPowerFactor.MINOR, aHits = 12, cHits = 3, dHits = 2, misses = 1, stageTimeSeconds = 8.0)
        val text = generateHitFactorShareText(sr, score, "Major", "Minor")
        for (expected in listOf("Поени: 61 / 90 (67,8%)", "Време: 8,00 s", "Тачност: 94,4%", "Побољшање C→A: највише +0,26 s", "Надокнада промашаја: највише +1,97 s")) {
            assertTrue(expected, text.contains(expected))
        }
        assertFalse(text.contains("КСИЗ00"))
        val major = generateHitFactorShareText(sr, score.copy(powerFactor = ScoringPowerFactor.MAJOR), "Major", "Minor")
        for (expected in listOf("Поени: 66 / 90 (73,3%)", "Време: 8,00 s", "Тачност: 94,4%", "Побољшање C→A: највише +0,12 s", "Надокнада промашаја: највише +1,82 s")) {
            assertTrue(expected, major.contains(expected))
        }
    }
    @Test fun quarterMoaIndependentAngleReferenceRoundsTo026Inches() {
        // 100 international yards = 3600 inches; 1/4 MOA = pi/43200 radians.
        assertEquals(0.26179938826065785, 3600.0 * kotlin.math.tan(kotlin.math.PI / 43200.0), 1e-12)
        assertTrue(0.26179938826065785 >= 0.255 && 0.26179938826065785 < 0.265)
    }

    private data class CopyRow(val locale: String, val tag: String, val id: Int, val expected: String)
    @Test fun all155ApprovedCopyNodesMatchCompiledLocaleResources() {
        val cases = listOf(
            CopyRow("values-af", "af", R.string.exp_scale_influence, "Kalibreer die pixel-tot-duim/cm-verhouding van jou foto vir die berekening van groepdeursnee, MOA en MRAD. Akkuraatheid hang af van fotokwaliteit, die kalibrasieverwysing en die merk van trefpunte."),
            CopyRow("values-af", "af", R.string.exp_turret_tips, "Kontroleer die hoogte van die omvang van die rewolwer: 0.1 MIL (≈1 cm @ 100m) of 1/4 MOA (≈0.26\" @ 100yd)."),
            CopyRow("values-am", "am", R.string.exp_scale_influence, "የቡድን ዲያሜትር፣ MOA እና MRAD ለማስላት የፎቶዎን የፒክሰል-ወደ-ኢንች/ሴሜ ምጥጥን ያስተካክላል። ትክክለኛነት በፎቶው ጥራት፣ በመለኪያ ማጣቀሻው እና የጥይት ተጽዕኖ ቦታዎችን በማመልከት ላይ ይመረኮዛል።"),
            CopyRow("values-am", "am", R.string.exp_turret_tips, "የከፍታ ከፍታ ጣሪያን ይመልከቱ፡ 0.1 MIL (≈1 ሴሜ @ 100 ሜትር) ወይም 1/4 MOA (≈0.26 \" @ 100yd)።"),
            CopyRow("values-ar-rEG", "ar-EG", R.string.exp_scale_influence, "يقوم بمعايرة نسبة البكسل إلى بوصة/سم لصورتك لحساب قطر مجموعة الطلقات، و MOA، و MRAD. تعتمد الدقة على جودة الصورة، ومرجع المعايرة، وتحديد مواضع الإصابة."),
            CopyRow("values-ar-rEG", "ar-EG", R.string.exp_turret_tips, "تحقق من غطاء برج ارتفاع المنظار / البصريات: 0.1 MIL (≈1 سم @ 100 م) أو 1/4 MOA (≈0.26\" @ 100 ياردة)."),
            CopyRow("values-ar-rIL", "ar-IL", R.string.exp_scale_influence, "يقوم بمعايرة نسبة البكسل إلى بوصة/سم لصورتك لحساب قطر مجموعة الطلقات، و MOA، و MRAD. تعتمد الدقة على جودة الصورة، ومرجع المعايرة، وتحديد مواضع الإصابة."),
            CopyRow("values-ar-rIL", "ar-IL", R.string.exp_turret_tips, "تحقق من غطاء برج ارتفاع المنظار / البصريات: 0.1 MIL (≈1 سم @ 100 م) أو 1/4 MOA (≈0.26\" @ 100 ياردة)."),
            CopyRow("values-ar-rIQ", "ar-IQ", R.string.exp_scale_influence, "يقوم بمعايرة نسبة البكسل إلى بوصة/سم لصورتك لحساب قطر مجموعة الطلقات، و MOA، و MRAD. تعتمد الدقة على جودة الصورة، ومرجع المعايرة، وتحديد مواضع الإصابة."),
            CopyRow("values-ar-rIQ", "ar-IQ", R.string.exp_turret_tips, "تحقق من غطاء برج ارتفاع المنظار / البصريات: 0.1 MIL (≈1 سم @ 100 م) أو 1/4 MOA (≈0.26\" @ 100 ياردة)."),
            CopyRow("values-ar-rLB", "ar-LB", R.string.exp_scale_influence, "يقوم بمعايرة نسبة البكسل إلى بوصة/سم لصورتك لحساب قطر مجموعة الطلقات، و MOA، و MRAD. تعتمد الدقة على جودة الصورة، ومرجع المعايرة، وتحديد مواضع الإصابة."),
            CopyRow("values-ar-rLB", "ar-LB", R.string.exp_turret_tips, "تحقق من غطاء برج ارتفاع المنظار / البصريات: 0.1 MIL (≈1 سم @ 100 م) أو 1/4 MOA (≈0.26\" @ 100 ياردة)."),
            CopyRow("values-ar-rMA", "ar-MA", R.string.exp_scale_influence, "يقوم بمعايرة نسبة البكسل إلى بوصة/سم لصورتك لحساب قطر مجموعة الطلقات، و MOA، و MRAD. تعتمد الدقة على جودة الصورة، ومرجع المعايرة، وتحديد مواضع الإصابة."),
            CopyRow("values-ar-rMA", "ar-MA", R.string.exp_turret_tips, "تحقق من غطاء برج ارتفاع المنظار / البصريات: 0.1 MIL (≈1 سم @ 100 م) أو 1/4 MOA (≈0.26\" @ 100 ياردة)."),
            CopyRow("values-ar-rSD", "ar-SD", R.string.exp_scale_influence, "يقوم بمعايرة نسبة البكسل إلى بوصة/سم لصورتك لحساب قطر مجموعة الطلقات، و MOA، و MRAD. تعتمد الدقة على جودة الصورة، ومرجع المعايرة، وتحديد مواضع الإصابة."),
            CopyRow("values-ar-rSD", "ar-SD", R.string.exp_turret_tips, "تحقق من غطاء برج ارتفاع المنظار / البصريات: 0.1 MIL (≈1 سم @ 100 م) أو 1/4 MOA (≈0.26\" @ 100 ياردة)."),
            CopyRow("values-ar", "ar", R.string.exp_scale_influence, "يقوم بمعايرة نسبة البكسل إلى بوصة/سم لصورتك لحساب قطر مجموعة الطلقات، و MOA، و MRAD. تعتمد الدقة على جودة الصورة، ومرجع المعايرة، وتحديد مواضع الإصابة."),
            CopyRow("values-ar", "ar", R.string.exp_turret_tips, "تحقق من غطاء برج ارتفاع المنظار / البصريات: 0.1 MIL (≈1 سم @ 100 م) أو 1/4 MOA (≈0.26\" @ 100 ياردة)."),
            CopyRow("values-az", "az", R.string.exp_scale_influence, "Qrup diametrini, MOA və MRAD hesablamasını aparmaq üçün fotoşəkilinizin piksel-düym/sm nisbətini kalibrləyir. Dəqiqlik fotoşəkilin keyfiyyətindən, kalibrləmə istinadından və dəymə nöqtələrinin işarələnməsindən asılıdır."),
            CopyRow("values-az", "az", R.string.exp_turret_tips, "Qüllənin hündürlüyünü yoxlayın: 0,1 MIL (≈1 sm @ 100 m) və ya 1/4 MOA (≈0,26 \" @ 100 yd)."),
            CopyRow("values-be", "be", R.string.exp_scale_influence, "Калібруе суадносіны пікселяў да цалі/см вашай фатаграфіі для разліку дыяметра групы, MOA і MRAD. Дакладнасць залежыць ад якасці фатаграфіі, калібравальнага эталона і пазначэння месцаў трапленняў."),
            CopyRow("values-be", "be", R.string.exp_turret_tips, "Праверце кут узвышэння прыцэла: 0,1 MIL (≈1 см на 100 м) або 1/4 MOA (≈0,26\" на 100 ярдаў)."),
            CopyRow("values-bg", "bg", R.string.exp_scale_influence, "Калибрира съотношението пиксел към инч/см на вашата снимка за изчисление на групов диаметър, MOA и MRAD. Точността зависи от качеството на снимката, еталона за калибриране и маркирането на попаденията."),
            CopyRow("values-bg", "bg", R.string.exp_turret_tips, "Проверете капачката на купола за издигане на обхвата: 0,1 MIL (≈1 cm @ 100 m) или 1/4 MOA (≈0,26\" @ 100 yd)."),
            CopyRow("values-bn", "bn", R.string.exp_scale_influence, "গ্রুপ ব্যাস, MOA এবং MRAD গণনার জন্য আপনার ফটোর পিক্সেল-টু-ইঞ্চি/সেমি অনুপাত ক্যালিব্রেট করে। নির্ভুলতা ফটোর গুণমান, ক্যালিব্রেশনের রেফারেন্স এবং আঘাতের স্থান চিহ্নিত করার ওপর নির্ভর করে।"),
            CopyRow("values-bn", "bn", R.string.exp_turret_tips, "স্কোপ এলিভেশন টারেট ক্যাপ দেখুন: ০.১ MIL (≈১ সেমি @ ১০০মি) অথবা ১/৪ MOA (≈০.২৬\" @ ১০০গজ)।"),
            CopyRow("values-ca", "ca", R.string.exp_scale_influence, "Calibra la relació de píxel a polzada/cm de la teva foto per al càlcul de diàmetres de grup, MOA i MRAD. La precisió depèn de la qualitat de la foto, de la referència de calibratge i del marcatge dels impactes."),
            CopyRow("values-ca", "ca", R.string.exp_turret_tips, "Comproveu la tapa de la torreta d'elevació de l'abast: 0,1 MIL (≈1 cm @ 100 m) o 1/4 MOA (≈0,26\" @ 100yd)."),
            CopyRow("values-cs", "cs", R.string.exp_scale_influence, "Kalibruje poměr pixelů k palcům/cm na fotografii pro výpočet průměru skupiny, MOA a MRAD. Přesnost závisí na kvalitě fotografie, kalibrační referenci a označení zásahů."),
            CopyRow("values-cs", "cs", R.string.exp_turret_tips, "Zkontrolujte točítko puškohledu: 0.1 MIL (≈1 cm na 100 m) nebo 1/4 MOA (≈0.26\" na 100 yd)."),
            CopyRow("values-da", "da", R.string.exp_scale_influence, "Kalibrerer pixel-til-tomme/cm-forholdet på dit foto til beregning af gruppestørrelse, MOA og MRAD. Nøjagtigheden afhænger af fotokvaliteten, kalibreringsreferencen og markeringen af træfpunkter."),
            CopyRow("values-da", "da", R.string.exp_turret_tips, "Tjek kikkertens tårndæksel: 0.1 MIL (≈1 cm på 100 m) eller 1/4 MOA (≈0.26\" på 100 yd)."),
            CopyRow("values-de", "de", R.string.exp_scale_influence, "Kalibriert das Pixel-zu-Zoll/cm-Verhältnis Ihres Fotos für Streukreis-, MOA- und MRAD-Berechnungen. Die Genauigkeit hängt von der Fotoqualität, der Kalibrierungsreferenz und der Markierung der Treffer ab."),
            CopyRow("values-de", "de", R.string.exp_turret_tips, "Prüfen Sie die Beschriftung der Turmkappe: 0.1 MIL (≈1 cm auf 100 m) oder 1/4 MOA (ca. 7 mm auf 100 m / ≈0.26\" auf 100 yd)."),
            CopyRow("values-el", "el", R.string.exp_scale_influence, "Βαθμονομεί την αναλογία pixel προς ίντσα/cm της φωτογραφίας σας για τον υπολογισμό διαμέτρου ομάδας, MOA και MRAD. Η ακρίβεια εξαρτάται από την ποιότητα της φωτογραφίας, την αναφορά βαθμονόμησης και τη σήμανση των σημείων πρόσκρουσης."),
            CopyRow("values-el", "el", R.string.exp_turret_tips, "Ελέγξτε το καπάκι του πύργου καθ' ύψος της διόπτρας: 0.1 MIL (≈1 cm @ 100m) ή 1/4 MOA (≈0.26\" @ 100yd)."),
            CopyRow("values-en-rGB", "en-GB", R.string.exp_scale_influence, "Calibrates the pixel-to-inch/cm ratio of your photo for group diameter, MOA, and MRAD calculation. Accuracy depends on photo quality, the calibration reference, and impact marking."),
            CopyRow("values-en-rGB", "en-GB", R.string.exp_turret_tips, "Check scope elevation turret cap: 0.1 MIL (≈1 cm @ 100m) or 1/4 MOA (≈0.26\" @ 100yd)."),
            CopyRow("values-en-rUS", "en-US", R.string.exp_scale_influence, "Calibrates the pixel-to-inch/cm ratio of your photo for group diameter, MOA, and MRAD calculation. Accuracy depends on photo quality, the calibration reference, and impact marking."),
            CopyRow("values-en-rUS", "en-US", R.string.exp_turret_tips, "Check scope elevation turret cap: 0.1 MIL (≈1 cm @ 100m) or 1/4 MOA (≈0.26\" @ 100yd)."),
            CopyRow("values-es", "es", R.string.exp_scale_influence, "Calibra la relación de píxel a pulgada/cm de la foto para calcular el diámetro del grupo, MOA y MRAD. La precisión depende de la calidad de la foto, la referencia de calibración y el marcado de los impactos."),
            CopyRow("values-es", "es", R.string.exp_turret_tips, "Verifique la tapa de la torreta: 0.1 MIL (≈1 cm a 100m) o 1/4 MOA (≈0.26\" a 100yd)."),
            CopyRow("values-et", "et", R.string.exp_scale_influence, "Kalibreerib teie foto pikslite ja tollide/cm suhte rühma läbimõõdu, MOA ja MRAD arvutamiseks. Täpsus sõltub foto kvaliteedist, kalibreerimisalusest ja tabamuste märkimisest."),
            CopyRow("values-et", "et", R.string.exp_turret_tips, "Kontrollige sihiku kõrguse torni katet: 0,1 MIL (≈1 cm @ 100 m) või 1/4 MOA (≈0,26\" @ 100 jaad)."),
            CopyRow("values-fa", "fa", R.string.exp_scale_influence, "نسبت پیکسل به اینچ/سانتی‌متر عکس شما را برای محاسبه قطر گروه تیر، MOA و MRAD کالیبره می‌کند. دقت به کیفیت عکس، مرجع کالیبراسیون و علامت‌گذاری محل برخوردها بستگی دارد."),
            CopyRow("values-fa", "fa", R.string.exp_turret_tips, "درپوش طبلک ارتفاع دوربین را بررسی کنید: 0.1 MIL (≈۱ سانتی‌متر در ۱۰۰ متر) یا 1/4 MOA (≈۰.۲۶ اینچ در ۱۰۰ یارد)."),
            CopyRow("values-fi", "fi", R.string.exp_scale_influence, "Kalibroi valokuvan pikseli–tuuma/cm-suhteen kasan halkaisijan, MOA:n ja MRAD:n laskentaa varten. Tarkkuus riippuu valokuvan laadusta, kalibrointireferenssistä ja osumien merkitsemisestä."),
            CopyRow("values-fi", "fi", R.string.exp_turret_tips, "Tarkista korkotornin merkintä: 0.1 MIL (≈1 cm / 100 m) tai 1/4 MOA (≈0.26\" / 100 yd)."),
            CopyRow("values-fil", "fil", R.string.exp_scale_influence, "Calibrates the pixel-to-inch/cm ratio of your photo for group diameter, MOA, and MRAD calculation. Accuracy depends on photo quality, the calibration reference, and impact marking."),
            CopyRow("values-fil", "fil", R.string.exp_turret_tips, "Check scope elevation turret cap: 0.1 MIL (≈1 cm @ 100m) or 1/4 MOA (≈0.26\" @ 100yd)."),
            CopyRow("values-fr", "fr", R.string.exp_scale_influence, "Étalonne le ratio pixels/pouce ou cm de votre photo pour le calcul du diamètre de groupement, du MOA et du MRAD. La précision dépend de la qualité de la photo, de la référence d'étalonnage et du marquage des impacts."),
            CopyRow("values-fr", "fr", R.string.exp_turret_tips, "Vérifiez le bouchon de tourelle de hausse : 0.1 MIL (≈1 cm à 100m) ou 1/4 MOA (≈0.26\" à 100yd)."),
            CopyRow("values-gu", "gu", R.string.exp_scale_influence, "જૂથ વ્યાસ, MOA અને MRAD ગણતરી માટે તમારા ફોટાના પિક્સેલ-ટુ-ઇંચ/સેમી ગુણોત્તરને માપાંકિત કરે છે. ચોકસાઈ ફોટાની ગુણવત્તા, માપાંકનના સંદર્ભ અને અસરના સ્થળો ચિહ્નિત કરવા પર આધાર રાખે છે."),
            CopyRow("values-gu", "gu", R.string.exp_turret_tips, "સ્કોપ એલિવેશન ટરેટ કેપ તપાસો: 0.1 MIL (≈1 cm @ 100m) અથવા 1/4 MOA (≈0.26\" @ 100yd)."),
            CopyRow("values-he", "he", R.string.exp_scale_influence, "מכייל את יחס הפיקסלים לאינץ'/ס\"מ בתמונה שלך לצורך חישוב קוטר מקבץ, MOA ו-MRAD. הדיוק תלוי באיכות התמונה, בייחוס לכיול ובסימון הפגיעות."),
            CopyRow("values-he", "he", R.string.exp_turret_tips, "בדוק את מכסה תוף הכוונת: 0.1 MIL (≈1 ס\"מ ב-100 מ') או 1/4 MOA (≈0.26 אינץ' ב-100 יארד)."),
            CopyRow("values-hi", "hi", R.string.exp_scale_influence, "समूह व्यास, MOA और MRAD की गणना के लिए आपकी फ़ोटो के पिक्सेल-से-इंच/सेमी अनुपात को कैलिब्रेट करता है। सटीकता फ़ोटो की गुणवत्ता, कैलिब्रेशन के संदर्भ और प्रभाव बिंदुओं के चिह्नांकन पर निर्भर करती है।"),
            CopyRow("values-hi", "hi", R.string.exp_turret_tips, "Check scope elevation turret cap: 0.1 MIL (≈1 cm @ 100m) or 1/4 MOA (≈0.26\" @ 100yd)."),
            CopyRow("values-hr", "hr", R.string.exp_scale_influence, "Kalibrira omjer piksela prema inču/cm vaše fotografije za izračun grupnog promjera, MOA i MRAD. Preciznost ovisi o kvaliteti fotografije, kalibracijskoj referenci i označavanju pogodaka."),
            CopyRow("values-hr", "hr", R.string.exp_turret_tips, "Provjerite elevaciju kupole nišana: 0,1 MIL (≈1 cm na 100 m) ili 1/4 MOA (≈0,26\" na 100 yd)."),
            CopyRow("values-hu", "hu", R.string.exp_scale_influence, "Kalibrálja a fotó pixel-hüvelyk/cm arányát a szóráskép-átmérő, MOA és MRAD számításához. A pontosság a fotó minőségétől, a kalibrációs referenciától és a találatok megjelölésétől függ."),
            CopyRow("values-hu", "hu", R.string.exp_turret_tips, "Ellenőrizze a toronysapkát: 0.1 MIL (≈1 cm @ 100 m) vagy 1/4 MOA (≈0.26\" @ 100 yd)."),
            CopyRow("values-hy", "hy", R.string.exp_scale_influence, "Կալիբրացնում է ձեր լուսանկարի պիքսել-դյույմ/սմ հարաբերակցությունը՝ խմբի տրամագծի, MOA-ի և MRAD-ի հաշվարկի համար: Ճշգրտությունը կախված է լուսանկարի որակից, տրամաչափարկման հղումից և դիպումների նշումից:"),
            CopyRow("values-hy", "hy", R.string.exp_turret_tips, "Ստուգեք շրջանակի բարձրության աշտարակի գլխարկը՝ 0,1 MIL (≈1 սմ @ 100 մ) կամ 1/4 MOA (≈0,26\" @ 100yd):"),
            CopyRow("values-id", "id", R.string.exp_scale_influence, "Mengalibrasi rasio piksel-ke-inci/cm pada foto Anda untuk perhitungan diameter Grup, MOA, dan MRAD. Akurasi bergantung pada kualitas foto, referensi kalibrasi, dan penandaan titik perkenaan."),
            CopyRow("values-id", "id", R.string.exp_turret_tips, "Check scope elevation turret cap: 0.1 MIL (≈1 cm @ 100m) or 1/4 MOA (≈0.26\" @ 100yd)."),
            CopyRow("values-in", "in", R.string.exp_scale_influence, "Mengalibrasi rasio piksel-ke-inci/cm pada foto Anda untuk perhitungan diameter Grup, MOA, dan MRAD. Akurasi bergantung pada kualitas foto, referensi kalibrasi, dan penandaan titik perkenaan."),
            CopyRow("values-in", "in", R.string.exp_turret_tips, "Check scope elevation turret cap: 0.1 MIL (≈1 cm @ 100m) or 1/4 MOA (≈0.26\" @ 100yd)."),
            CopyRow("values-it", "it", R.string.exp_scale_influence, "Calibra il rapporto pixel per pollice/cm della tua foto per il calcolo del diametro del gruppo, MOA e MRAD. La precisione dipende dalla qualità della foto, dal riferimento di calibrazione e dalla marcatura degli impatti."),
            CopyRow("values-it", "it", R.string.exp_turret_tips, "Controlla il tappo della torretta di alzo del mirino: 0.1 MIL (≈1 cm a 100m) o 1/4 MOA (≈0.26\" a 100yd)."),
            CopyRow("values-iw", "iw", R.string.exp_scale_influence, "מכייל את יחס הפיקסלים לאינץ'/ס\"מ בתמונה שלך לצורך חישוב קוטר מקבץ, MOA ו-MRAD. הדיוק תלוי באיכות התמונה, בייחוס לכיול ובסימון הפגיעות."),
            CopyRow("values-iw", "iw", R.string.exp_turret_tips, "בדוק את מכסה תוף הכוונת: 0.1 MIL (≈1 ס\"מ ב-100 מ') או 1/4 MOA (≈0.26 אינץ' ב-100 יארד)."),
            CopyRow("values-ja", "ja", R.string.exp_scale_influence, "グループ径、MOA、MRADの計算のため、写真のピクセル対インチ/cmの比率をキャリブレーションします。精度は写真の品質、校正用の基準、着弾点のマーキングに依存します。"),
            CopyRow("values-ja", "ja", R.string.exp_turret_tips, "スコープのエレベーションタレットキャップを確認してください: 0.1 MIL (100mで≈1cm) または 1/4 MOA (100ydで≈0.26\")。"),
            CopyRow("values-ka", "ka", R.string.exp_scale_influence, "კალიბრებს თქვენი ფოტოს პიქსელ-ინჩ/სმ თანაფარდობას ჯგუფის დიამეტრის, MOA-ს და MRAD-ს გამოსათვლელად. სიზუსტე დამოკიდებულია ფოტოს ხარისხზე, კალიბრაციის ეტალონზე და მოხვედრის ადგილების მონიშვნაზე."),
            CopyRow("values-ka", "ka", R.string.exp_turret_tips, "შეამოწმეთ კოშკის სიმაღლის ქუდი: 0,1 MIL (≈1 სმ @ 100 მ) ან 1/4 MOA (≈0,26 \" @ 100 yd)."),
            CopyRow("values-kk", "kk", R.string.exp_scale_influence, "Топ диаметрін, MOA және MRAD есептеу үшін фотосуретіңіздің пиксель-дюйм/см қатынасын калибрлейді. Дәлдік фотосуреттің сапасына, калибрлеу эталонына және тию нүктелерін белгілеуге байланысты."),
            CopyRow("values-kk", "kk", R.string.exp_turret_tips, "Мұнара қақпағының биіктігін тексеріңіз: 0,1 MIL (≈1 см @ 100 м) немесе 1/4 MOA (≈0,26 \" @ 100 yd)."),
            CopyRow("values-km", "km", R.string.exp_scale_influence, "ធ្វើក្រិតសមាមាត្រពីភីកសែលទៅអ៊ីញ/សង់ទីម៉ែត្រនៃរូបថតរបស់អ្នក សម្រាប់ការគណនាអង្កត់ផ្ចិតក្រុម MOA និង MRAD ។ ភាពត្រឹមត្រូវអាស្រ័យលើគុណភាពរូបថត ឯកសារយោងសម្រាប់ការក្រិត និងការសម្គាល់ទីតាំងគ្រាប់បុក។"),
            CopyRow("values-km", "km", R.string.exp_turret_tips, "ពិនិត្យមើលទំហំកម្ពស់ turret cap: 0.1 MIL (≈1 cm @ 100m) ឬ 1/4 MOA (≈0.26\" @ 100yd)។"),
            CopyRow("values-kn", "kn", R.string.exp_scale_influence, "ಗುಂಪಿನ ವ್ಯಾಸ, MOA ಮತ್ತು MRAD ಲೆಕ್ಕಾಚಾರಕ್ಕಾಗಿ ನಿಮ್ಮ ಫೋಟೋದ ಪಿಕ್ಸೆಲ್-ಟು-ಇಂಚಿನ/ಸೆಂ ಅನುಪಾತವನ್ನು ಮಾಪನಾಂಕ ಮಾಡುತ್ತದೆ. ನಿಖರತೆಯು ಫೋಟೋದ ಗುಣಮಟ್ಟ, ಮಾಪನಾಂಕದ ಉಲ್ಲೇಖ ಮತ್ತು ಹೊಡೆತದ ಸ್ಥಳಗಳನ್ನು ಗುರುತಿಸುವುದನ್ನು ಅವಲಂಬಿಸಿರುತ್ತದೆ."),
            CopyRow("values-kn", "kn", R.string.exp_turret_tips, "ಸ್ಕೋಪ್ ಎಲಿವೇಶನ್ ತಿರುಗು ಗೋಪುರದ ಕ್ಯಾಪ್ ಅನ್ನು ಪರಿಶೀಲಿಸಿ: 0.1 MIL (≈1 cm @ 100m) ಅಥವಾ 1/4 MOA (≈0.26\" @ 100yd)."),
            CopyRow("values-ko", "ko", R.string.exp_scale_influence, "Calibrates the pixel-to-inch/cm ratio of your photo for group diameter, MOA, and MRAD calculation. Accuracy depends on photo quality, the calibration reference, and impact marking."),
            CopyRow("values-ko", "ko", R.string.exp_turret_tips, "Check scope elevation turret cap: 0.1 MIL (≈1 cm @ 100m) or 1/4 MOA (≈0.26\" @ 100yd)."),
            CopyRow("values-lt", "lt", R.string.exp_scale_influence, "Kalibruoja nuotraukos pikselių ir colių/cm santykį grupės skersmeniui, MOA ir MRAD apskaičiuoti. Tikslumas priklauso nuo nuotraukos kokybės, kalibravimo etalono ir pataikymų žymėjimo."),
            CopyRow("values-lt", "lt", R.string.exp_turret_tips, "Patikrinkite taikiklio aukščio bokštelio dangtelį: 0,1 MIL (≈1 cm 100 m atstumu) arba 1/4 MOA (≈0,26\" @ 100 jardų)."),
            CopyRow("values-lv", "lv", R.string.exp_scale_influence, "Kalibrē jūsu fotoattēla pikseļu attiecību pret collu/cm grupas diametra, MOA un MRAD aprēķinam. Precizitāte ir atkarīga no fotoattēla kvalitātes, kalibrēšanas atsauces un trāpījumu atzīmēšanas."),
            CopyRow("values-lv", "lv", R.string.exp_turret_tips, "Pārbaudiet tēmekļa pacēluma torņa vāciņu: 0,1 MIL (≈1 cm 100 m) vai 1/4 MOA (≈0,26 collas 100 jardu attālumā)."),
            CopyRow("values-lv", "lv", R.string.turret_half_tenth_mil, "0,05 MIL"),
            CopyRow("values-ml", "ml", R.string.exp_scale_influence, "ഗ്രൂപ്പ് വ്യാസം, MOA, MRAD എന്നിവ കണക്കാക്കാൻ നിങ്ങളുടെ ഫോട്ടോയുടെ പിക്സൽ-ടു-ഇഞ്ച്/സെ.മീ അനുപാതം കാലിബ്രേറ്റ് ചെയ്യുന്നു. കൃത്യത ഫോട്ടോയുടെ ഗുണനിലവാരം, കാലിബ്രേഷൻ റഫറൻസ്, പതിച്ച സ്ഥലങ്ങളുടെ അടയാളപ്പെടുത്തൽ എന്നിവയെ ആശ്രയിച്ചിരിക്കുന്നു."),
            CopyRow("values-ml", "ml", R.string.exp_turret_tips, "സ്കോപ്പ് എലവേഷൻ ടററ്റ് ക്യാപ് പരിശോധിക്കുക: 0.1 MIL (≈1 cm @ 100m) അല്ലെങ്കിൽ 1/4 MOA (≈0.26\" @ 100yd)."),
            CopyRow("values-mr", "mr", R.string.exp_scale_influence, "गट व्यास, MOA आणि MRAD गणनेसाठी तुमच्या फोटोचे पिक्सेल-ते-इंच/सेमी गुणोत्तर कॅलिब्रेट करते. अचूकता फोटोची गुणवत्ता, कॅलिब्रेशनचा संदर्भ आणि लागलेल्या ठिकाणांच्या चिन्हांकनावर अवलंबून असते."),
            CopyRow("values-mr", "mr", R.string.exp_turret_tips, "स्कोप एलिव्हेशन बुर्ज कॅप तपासा: 0.1 MIL (≈1 cm @ 100m) किंवा 1/4 MOA (≈0.26\" @ 100yd)."),
            CopyRow("values-ms", "ms", R.string.exp_scale_influence, "Menentukur nisbah piksel-ke-inci/cm pada foto anda untuk pengiraan diameter kumpulan, MOA, dan MRAD. Ketepatan bergantung pada kualiti foto, rujukan penentukuran, dan penandaan titik hentaman."),
            CopyRow("values-ms", "ms", R.string.exp_turret_tips, "Periksa penutup turet elevasi skop: 0.1 MIL (≈1 cm @ 100m) atau 1/4 MOA (≈0.26\" @ 100 ela)."),
            CopyRow("values-my", "my", R.string.exp_scale_influence, "အုပ်စုအချင်း၊ MOA နှင့် MRAD တွက်ချက်ရန် သင့်ဓာတ်ပုံ၏ pixel-to-inch/cm အချိုးကို ချိန်ညှိပေးသည်။ တိကျမှုသည် ဓာတ်ပုံအရည်အသွေး၊ ချိန်ညှိမှုအတွက် ကိုးကားချက်နှင့် ထိမှန်သည့်နေရာများကို အမှတ်အသားပြုခြင်းအပေါ် မူတည်သည်။"),
            CopyRow("values-my", "my", R.string.exp_turret_tips, "အမြင့်ပေတံတိုင်ထုပ်ကို စစ်ဆေးပါ- 0.1 MIL (≈1 cm @ 100m) သို့မဟုတ် 1/4 MOA (≈0.26\" @ 100yd)။"),
            CopyRow("values-nb", "nb", R.string.exp_scale_influence, "Kalibrerer piksel-til-tomme/cm-forholdet på bildet ditt for beregning av gruppestørrelse, MOA og MRAD. Nøyaktigheten avhenger av bildekvaliteten, kalibreringsreferansen og markeringen av treffpunkter."),
            CopyRow("values-nb", "nb", R.string.exp_turret_tips, "Sjekk teksten på siktets tårnlokk: 0.1 MIL (≈1 cm på 100 m) eller 1/4 MOA (≈0.26\" på 100 yd)."),
            CopyRow("values-ne", "ne", R.string.exp_scale_influence, "समूह व्यास, MOA र MRAD गणनाका लागि तपाईंको फोटोको पिक्सेल-देखि-इन्च/सेमी अनुपात क्यालिब्रेट गर्दछ। शुद्धता फोटोको गुणस्तर, क्यालिब्रेसनको सन्दर्भ र प्रहारका स्थानहरूको चिन्हांकनमा निर्भर गर्दछ।"),
            CopyRow("values-ne", "ne", R.string.exp_turret_tips, "स्कोप एलिभेसन बुर्ज क्याप: ०.१ MIL (≈१ सेमी @ १०० मिटर) वा १/४ MOA (≈०.२६\" @ १००yd) जाँच गर्नुहोस्।"),
            CopyRow("values-nl", "nl", R.string.exp_scale_influence, "Kalibreert de pixel-naar-inch/cm-verhouding van uw foto voor groepdiameter-, MOA- en MRAD-berekeningen. De nauwkeurigheid hangt af van de fotokwaliteit, de kalibratiereferentie en het markeren van inslagen."),
            CopyRow("values-nl", "nl", R.string.exp_turret_tips, "Controleer de dop van de kijker: 0.1 MIL (≈1 cm op 100 m) of 1/4 MOA (≈0.26\" op 100 yd)."),
            CopyRow("values-no", "no", R.string.exp_scale_influence, "Kalibrerer piksel-til-tomme/cm-forholdet på bildet ditt for beregning av gruppestørrelse, MOA og MRAD. Nøyaktigheten avhenger av bildekvaliteten, kalibreringsreferansen og markeringen av treffpunkter."),
            CopyRow("values-no", "no", R.string.exp_turret_tips, "Sjekk teksten på siktets tårnlokk: 0.1 MIL (≈1 cm på 100 m) eller 1/4 MOA (≈0.26\" på 100 yd)."),
            CopyRow("values-pa", "pa", R.string.exp_scale_influence, "ਗਰੁੱਪ ਵਿਆਸ, MOA ਅਤੇ MRAD ਦੀ ਗਣਨਾ ਲਈ ਤੁਹਾਡੀ ਫੋਟੋ ਦੇ ਪਿਕਸਲ-ਤੋਂ-ਇੰਚ/ਸੈ.ਮੀ. ਅਨੁਪਾਤ ਨੂੰ ਕੈਲੀਬਰੇਟ ਕਰਦਾ ਹੈ। ਸ਼ੁੱਧਤਾ ਫੋਟੋ ਦੀ ਗੁਣਵੱਤਾ, ਕੈਲੀਬ੍ਰੇਸ਼ਨ ਦੇ ਹਵਾਲੇ ਅਤੇ ਲੱਗਣ ਵਾਲੀਆਂ ਥਾਵਾਂ ਦੀ ਨਿਸ਼ਾਨਦੇਹੀ ਉੱਤੇ ਨਿਰਭਰ ਕਰਦੀ ਹੈ।"),
            CopyRow("values-pa", "pa", R.string.exp_turret_tips, "ਸਕੋਪ ਐਲੀਵੇਸ਼ਨ ਬੁਰਜ ਕੈਪ: 0.1 MIL (≈1 cm @ 100m) ਜਾਂ 1/4 MOA (≈0.26\" @ 100yd) ਦੀ ਜਾਂਚ ਕਰੋ।"),
            CopyRow("values-pl", "pl", R.string.exp_scale_influence, "Kalibruje stosunek pikseli do cali/cm na zdjęciu do obliczenia średnicy grupy, MOA i MRAD. Dokładność zależy od jakości zdjęcia, wzorca kalibracji i oznaczenia trafień."),
            CopyRow("values-pl", "pl", R.string.exp_turret_tips, "Sprawdź oznaczenie na wieżyczce lunety: 0.1 MIL (≈1 cm na 100 m) lub 1/4 MOA (≈0.26\" na 100 yd)."),
            CopyRow("values-pt", "pt", R.string.exp_scale_influence, "Calibra a proporção de pixels para polegadas/cm da sua foto para o cálculo do diâmetro do grupo, MOA e MRAD. A precisão depende da qualidade da foto, da referência de calibração e da marcação dos impactos."),
            CopyRow("values-pt", "pt", R.string.exp_turret_tips, "Verifique a tampa da torre de elevação da luneta: 0.1 MIL (≈1 cm @ 100m) ou 1/4 MOA (≈0.26\" @ 100yd)."),
            CopyRow("values-ro", "ro", R.string.exp_scale_influence, "Calibrează raportul pixeli-țoli/cm al fotografiei pentru calculul diametrului grupului, MOA și MRAD. Precizia depinde de calitatea fotografiei, referința de calibrare și marcarea impacturilor."),
            CopyRow("values-ro", "ro", R.string.exp_turret_tips, "Verificați capacul turelei de elevație: 0.1 MIL (≈1 cm la 100m) sau 1/4 MOA (≈0.26\" la 100yd)."),
            CopyRow("values-ru", "ru", R.string.exp_scale_influence, "Калибрует соотношение пикселей к дюймам/см на фото для расчета кучности, MOA и MRAD. Точность зависит от качества фото, эталона калибровки и отметки попаданий."),
            CopyRow("values-ru", "ru", R.string.exp_turret_tips, "Проверьте маркировку на барабанчике прицела: 0.1 MIL (≈1 см на 100м) или 1/4 MOA (≈0.26\" на 100ярд)."),
            CopyRow("values-si", "si", R.string.exp_scale_influence, "කණ්ඩායම් විෂ්කම්භය, MOA සහ MRAD ගණනය කිරීම සඳහා ඔබේ ඡායාරූපයේ පික්සල-අඟල්/cm අනුපාතය ක්‍රමාංකනය කරයි. නිරවද්‍යතාව ඡායාරූපයේ ගුණාත්මකභාවය, ක්‍රමාංකන යොමුව සහ වැදුණු ස්ථාන සලකුණු කිරීම මත රඳා පවතී."),
            CopyRow("values-si", "si", R.string.exp_turret_tips, "විෂය පථය උන්නතාංශ ටර්ට් කැප් පරීක්ෂා කරන්න: 0.1 MIL (≈1 cm @ 100m) හෝ 1/4 MOA (≈0.26\" @ 100yd)."),
            CopyRow("values-sk", "sk", R.string.exp_scale_influence, "Kalibruje pomer pixelov k palcom/cm vašej fotografie na výpočet priemeru skupiny, MOA a MRAD. Presnosť závisí od kvality fotografie, kalibračnej referencie a označenia zásahov."),
            CopyRow("values-sk", "sk", R.string.exp_turret_tips, "Kontrolný uzáver vežičky s nadmorskou výškou: 0,1 MIL (≈1 cm na 100 m) alebo 1/4 MOA (≈0,26\" @ 100 yd)."),
            CopyRow("values-sk", "sk", R.string.ammo_preset_blk_300_super, "0,300 BLK Supersonic (125 gr)"),
            CopyRow("values-sk", "sk", R.string.ammo_preset_blk_300_sub, "0,300 BLK Subsonic (220 gr)"),
            CopyRow("values-sk", "sk", R.string.ammo_preset_creedmoor_65, "6.5 Creedmoor (140 gr ELD-M)"),
            CopyRow("values-sk", "sk", R.string.ammo_preset_rimfire_22lr, "0,22 LR (40 gr LRN)"),
            CopyRow("values-sl", "sl", R.string.exp_scale_influence, "Umeri razmerje med slikovnimi pikami in palci/cm vaše fotografije za izračun premera skupine, MOA in MRAD. Natančnost je odvisna od kakovosti fotografije, kalibracijske reference in označevanja zadetkov."),
            CopyRow("values-sl", "sl", R.string.exp_turret_tips, "Preverite višinsko višino kupole: 0,1 MIL (≈1 cm @ 100 m) ali 1/4 MOA (≈0,26\" @ 100 yd)."),
            CopyRow("values-sr", "sr", R.string.exp_scale_influence, "Калибрише однос пиксела према инчу/цм ваше фотографије за израчунавање пречника групе, MOA и MRAD. Тачност зависи од квалитета фотографије, референце за калибрацију и означавања погодака."),
            CopyRow("values-sr", "sr", R.string.exp_turret_tips, "Проверите капу куполе за елевацију домета: 0,1 MIL (≈1 цм на 100 м) или 1/4 MOA (≈0,26\" на 100 yd)."),
            CopyRow("values-sv", "sv", R.string.exp_scale_influence, "Kalibrerar pixel-till-tum/cm-förhållandet för ditt foto för träffbilds-, MOA- och MRAD-beräkning. Noggrannheten beror på fotokvaliteten, kalibreringsreferensen och markeringen av träffpunkter."),
            CopyRow("values-sv", "sv", R.string.exp_turret_tips, "Kontrollera texten på siktets rattlock: 0.1 MIL (≈1 cm på 100 m) eller 1/4 MOA (≈0.26\" på 100 yd)."),
            CopyRow("values-sw", "sw", R.string.exp_scale_influence, "Hurekebisha uwiano wa pikseli-kwa-inch/cm wa picha yako kwa hesabu ya kipenyo cha kikundi, MOA na MRAD. Usahihi hutegemea ubora wa picha, rejeleo la urekebishaji na uwekaji alama wa sehemu za athari."),
            CopyRow("values-sw", "sw", R.string.exp_turret_tips, "Angalia kikomo cha turret cha mwinuko wa upeo: MIL 0.1 (sentimita ≈1 @ 100m) au 1/4 MOA (≈0.26\" @ 100yd)."),
            CopyRow("values-ta", "ta", R.string.exp_scale_influence, "குழு விட்டம், MOA மற்றும் MRAD கணக்கீட்டிற்காக உங்கள் புகைப்படத்தின் பிக்சல்-டு-இன்ச்/செமீ விகிதத்தை அளவீடு செய்கிறது. துல்லியம் புகைப்படத்தின் தரம், அளவீட்டு குறிப்பு மற்றும் தாக்கிய இடங்களைக் குறித்தல் ஆகியவற்றைப் பொறுத்தது."),
            CopyRow("values-ta", "ta", R.string.exp_turret_tips, "ஸ்கோப் எலிவேஷன் டரட் கேப்: 0.1 MIL (≈1 cm @ 100m) அல்லது 1/4 MOA (≈0.26\" @ 100yd)"),
            CopyRow("values-te", "te", R.string.exp_scale_influence, "సమూహ వ్యాసం, MOA మరియు MRAD గణన కోసం మీ ఫోటో యొక్క పిక్సెల్-టు-అంగుళాల/సెం.మీ నిష్పత్తిని కాలిబ్రేట్ చేస్తుంది. ఖచ్చితత్వం ఫోటో నాణ్యత, కాలిబ్రేషన్ సూచన మరియు తాకిన స్థానాలను గుర్తించడం మీద ఆధారపడి ఉంటుంది."),
            CopyRow("values-te", "te", R.string.exp_turret_tips, "స్కోప్ ఎలివేషన్ టరెట్ క్యాప్ తనిఖీ చేయండి: 0.1 MIL (≈1 cm @ 100m) లేదా 1/4 MOA (≈0.26\" @ 100yd)."),
            CopyRow("values-th", "th", R.string.exp_scale_influence, "คาลิเบรตอัตราส่วนพิกเซลต่อนิ้ว/ซม. ของภาพถ่ายเพื่อคำนวณเส้นผ่านศูนย์กลางกลุ่มกระสุน, MOA และ MRAD ความแม่นยำขึ้นอยู่กับคุณภาพภาพถ่าย จุดอ้างอิงการคาลิเบรต และการทำเครื่องหมายจุดกระทบ"),
            CopyRow("values-th", "th", R.string.exp_turret_tips, "ตรวจสอบที่ฝาป้อมปรับกล้อง: 0.1 MIL (≈1 ซม. @ 100 ม.) หรือ 1/4 MOA (≈0.26\" @ 100 หลา)"),
            CopyRow("values-tl", "tl", R.string.exp_scale_influence, "Calibrates the pixel-to-inch/cm ratio of your photo for group diameter, MOA, and MRAD calculation. Accuracy depends on photo quality, the calibration reference, and impact marking."),
            CopyRow("values-tl", "tl", R.string.exp_turret_tips, "Check scope elevation turret cap: 0.1 MIL (≈1 cm @ 100m) or 1/4 MOA (≈0.26\" @ 100yd)."),
            CopyRow("values-tr", "tr", R.string.exp_scale_influence, "Grup çapı, MOA ve MRAD hesaplaması için fotoğrafınızın piksel-inç/cm oranını kalibre eder. Doğruluk fotoğraf kalitesine, kalibrasyon referansına ve isabet noktalarının işaretlenmesine bağlıdır."),
            CopyRow("values-tr", "tr", R.string.exp_turret_tips, "Dürbün yükseklik taret kapağını kontrol edin: 0.1 MIL (100m'de ≈1 cm) veya 1/4 MOA (100yd'de ≈0.26\")."),
            CopyRow("values-uk", "uk", R.string.exp_scale_influence, "Калібрує співвідношення пікселів до дюймів/см на вашому фото для розрахунку діаметра групи, MOA та MRAD. Точність залежить від якості фото, еталона калібрування та позначення влучань."),
            CopyRow("values-uk", "uk", R.string.exp_turret_tips, "Перевірте кришку барабанчика вертикальних поправок: 0.1 MIL (≈1 см на 100 м) або 1/4 MOA (≈0.26\" на 100 ярдів)."),
            CopyRow("values-ur", "ur", R.string.exp_scale_influence, "گروپ قطر، MOA اور MRAD کے حساب کے لیے آپ کی تصویر کے پکسل سے انچ/سینٹی میٹر تناسب کو کیلیبریٹ کرتا ہے۔ درستگی تصویر کے معیار، کیلیبریشن کے حوالے اور لگنے کے مقامات کی نشان دہی پر منحصر ہے۔"),
            CopyRow("values-ur", "ur", R.string.exp_turret_tips, "اسکوپ ایلیویشن برج کیپ چیک کریں: 0.1 MIL (≈1 cm @ 100m) یا 1/4 MOA (≈0.26\" @ 100yd)۔"),
            CopyRow("values-uz", "uz", R.string.exp_scale_influence, "Guruh diametri, MOA va MRAD hisoblash uchun suratingizning piksel/dyuym/sm nisbatini kalibrlaydi. Aniqlik surat sifatiga, kalibrlash etaloniga va tegish nuqtalarining belgilanishiga bog'liq."),
            CopyRow("values-uz", "uz", R.string.exp_turret_tips, "Minora qopqog'ining balandligini tekshiring: 0,1 MIL (≈1 sm @ 100 m) yoki 1/4 MOA (≈0,26 \" @ 100 yd)."),
            CopyRow("values-vi", "vi", R.string.exp_scale_influence, "Calibrates the pixel-to-inch/cm ratio of your photo for group diameter, MOA, and MRAD calculation. Accuracy depends on photo quality, the calibration reference, and impact marking."),
            CopyRow("values-vi", "vi", R.string.exp_turret_tips, "Check scope elevation turret cap: 0.1 MIL (≈1 cm @ 100m) or 1/4 MOA (≈0.26\" @ 100yd)."),
            CopyRow("values-zh-rCN", "zh-CN", R.string.exp_scale_influence, "校准照片的像素与英寸/厘米比率，用于弹着群直径、MOA 和 MRAD 计算。精度取决于照片质量、校准参照物和弹着点标记。"),
            CopyRow("values-zh-rCN", "zh-CN", R.string.exp_turret_tips, "查看瞄准镜高低调节旋钮盖标示：0.1 MIL（100米处为 ≈1 厘米）或 1/4 MOA（100码处为 ≈0.26 英寸）。"),
            CopyRow("values-zh-rTW", "zh-TW", R.string.exp_scale_influence, "校準照片的像素與英吋/公分比率，用於彈著群直徑、MOA 和 MRAD 計算。精度取決於照片品質、校準參照物和彈著點標記。"),
            CopyRow("values-zh-rTW", "zh-TW", R.string.exp_turret_tips, "查看瞄準鏡高低調節旋鈕蓋標示：0.1 MIL（100米處為 ≈1 公分）或 1/4 MOA（100碼處為 ≈0.26 英吋）。"),
            CopyRow("values", "en-US", R.string.exp_scale_influence, "Calibrates the pixel-to-inch/cm ratio of your photo for group diameter, MOA, and MRAD calculation. Accuracy depends on photo quality, the calibration reference, and impact marking."),
            CopyRow("values", "en-US", R.string.exp_turret_tips, "Check scope elevation turret cap: 0.1 MIL (≈1 cm @ 100m) or 1/4 MOA (≈0.26\" @ 100yd).")
        )
        assertEquals(155, cases.size)
        assertEquals(75, cases.map { it.locale }.toSet().size)
        val failures = cases.mapNotNull { row ->
            val actual = context(row.tag).getString(row.id)
            if (actual == row.expected) null else "${row.locale}/${row.id}: expected=${row.expected}; actual=$actual"
        }
        assertEquals(emptyList<String>(), failures)
    }
}
