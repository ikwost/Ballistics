import BallisticSpecClients
import BallisticSpecLocalization
import Foundation
import XCTest

final class LocalizationTests: XCTestCase {
    func testSettingsTitleResolvesAcrossEnglishAndTranslatedLocales() {
        XCTAssertEqual(
            BallisticLocalization.resolve(.settingsTitle, locale: Locale(identifier: "en")),
            "Settings"
        )

        for code in ["he", "de", "ja", "zh-Hans", "zh-Hant", "ar-EG"] {
            let localized = BallisticLocalization.resolve(.settingsTitle, locale: Locale(identifier: code))
            XCTAssertFalse(localized.isEmpty, "Empty localization for \(code)")
            XCTAssertNotEqual(localized, AppStringKey.settingsTitle.rawValue, "Unresolved key for \(code)")
            XCTAssertNotEqual(localized, "Settings", "Expected translated string for \(code)")
        }
    }

    func testAllAppStringKeysAndDestinationsResolveInEnglishAndHebrew() {
        for localeId in ["en", "he"] {
            let locale = Locale(identifier: localeId)
            for key in AppStringKey.allCases {
                let value = BallisticLocalization.resolve(key, locale: locale)
                XCTAssertFalse(value.isEmpty)
                XCTAssertNotEqual(value, key.rawValue)
            }
            for destination in AppDestination.allCases {
                let value = BallisticLocalization.resolve(key: destination.localizationKey, locale: locale)
                XCTAssertFalse(value.isEmpty)
                XCTAssertNotEqual(value, destination.localizationKey)
            }
        }
    }

    func testPositionalFormatSpecifiersAndLiteralPercentPreservation() {
        XCTAssertEqual(
            BallisticLocalization.format(
                key: "distance_yds_format",
                locale: Locale(identifier: "en"),
                arguments: [Int64(100)]
            ),
            "100 yd"
        )
        XCTAssertEqual(
            BallisticLocalization.format(
                key: "format_moa_val",
                locale: Locale(identifier: "en_US_POSIX"),
                arguments: [Double(1.25)]
            ),
            "1.25 MOA"
        )
        XCTAssertEqual(
            BallisticLocalization.format(
                key: "label_turret",
                locale: Locale(identifier: "en"),
                arguments: ["0.25 MOA" as NSString]
            ),
            "Turret: 0.25 MOA"
        )
        XCTAssertEqual(
            BallisticLocalization.format(
                key: "shot_timer_hf_accuracy_summary",
                locale: Locale(identifier: "en_US_POSIX"),
                arguments: [Double(92.5)]
            ),
            "Accuracy: 92.5%"
        )
        XCTAssertEqual(
            BallisticLocalization.resolve(
                key: "err_invalid_zero_humidity",
                locale: Locale(identifier: "en")
            ),
            "Humidity must be between 0% and 100%"
        )
    }

    func testAppleLocaleMappingNormalizesLegacyAndroidAliases() {
        XCTAssertNil(BallisticLocalization.appleLocale(forAndroidCode: ""))
        XCTAssertNil(BallisticLocalization.appleLocale(forAndroidCode: "   "))
        XCTAssertEqual(BallisticLocalization.appleLocale(forAndroidCode: "in")?.identifier, "id")
        XCTAssertEqual(BallisticLocalization.appleLocale(forAndroidCode: "iw")?.identifier, "he")
        XCTAssertEqual(BallisticLocalization.appleLocale(forAndroidCode: "no")?.identifier, "nb")
        XCTAssertEqual(BallisticLocalization.appleLocale(forAndroidCode: "tl")?.identifier, "fil")
        XCTAssertEqual(BallisticLocalization.appleLocale(forAndroidCode: "zh-CN")?.identifier, "zh-Hans")
        XCTAssertEqual(BallisticLocalization.appleLocale(forAndroidCode: "zh-TW")?.identifier, "zh-Hant")
        XCTAssertEqual(BallisticLocalization.appleLocale(forAndroidCode: "en-US")?.identifier, "en-US")
    }
}
