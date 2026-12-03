import BallisticSpecClients
import BallisticSpecLocalization
import Foundation

public enum HitFactorShareFormatter {
    public static func generateReport(
        input: HitFactorInput,
        evaluation: HitFactorEvaluation,
        locale: Locale? = nil
    ) -> String {
        let divider = String(repeating: "━", count: 22)
        let title = BallisticLocalization.resolve(key: "shot_timer_hit_factor_title", locale: locale)
        let heroLabel = BallisticLocalization.resolve(key: "shot_timer_hf_hero_label", locale: locale)
        let pfLabel = BallisticLocalization.resolve(
            key: input.powerFactor == .major ? "shot_timer_hf_major" : "shot_timer_hf_minor",
            locale: locale
        )
        let hfFormatted = String(
            format: "%.4f",
            locale: Locale(identifier: "en_US_POSIX"),
            evaluation.hitFactor
        )
        let pointsLine = BallisticLocalization.format(
            key: "shot_timer_hf_points_summary",
            locale: locale,
            arguments: [evaluation.rawPoints, evaluation.maxPossiblePoints, evaluation.pointsPercentage]
        )
        let timeLine = BallisticLocalization.format(
            key: "shot_timer_hf_time_summary",
            locale: locale,
            arguments: [input.stageTimeSeconds]
        )
        let accuracyLine = BallisticLocalization.format(
            key: "shot_timer_hf_accuracy_summary",
            locale: locale,
            arguments: [evaluation.accuracyPercentage]
        )

        var lines: [String] = [
            "🎯 \(title)",
            divider,
            "\(heroLabel): \(hfFormatted)",
            pfLabel,
            pointsLine,
            timeLine,
            accuracyLine,
            divider,
            "• A: \(input.aHits) (\(evaluation.aPoints) pts)",
            "• C: \(input.cHits) (\(evaluation.cPoints) pts)",
            "• D: \(input.dHits) (\(evaluation.dPoints) pts)",
            "• Misses: \(input.misses) (-\(evaluation.missPenalties) pts)",
            "• No-Shoots: \(input.noShoots) (-\(evaluation.noShootPenalties) pts)",
            "• Procedurals: \(input.procedurals) (-\(evaluation.proceduralPenalties) pts)",
        ]

        if evaluation.hitFactor > 0.0 {
            lines.append(divider)
            lines.append(
                "⚡ \(BallisticLocalization.format(key: "shot_timer_hf_break_even_ca", locale: locale, arguments: [evaluation.cToABreakEvenSeconds]))"
            )
            lines.append(
                "⚡ \(BallisticLocalization.format(key: "shot_timer_hf_break_even_miss", locale: locale, arguments: [evaluation.missMakeupBreakEvenSeconds]))"
            )
        }

        return lines.joined(separator: "\n")
    }
}
