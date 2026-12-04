// swift-tools-version: 5.10
import PackageDescription

let package = Package(
    name: "BallisticSpecIOS",
    defaultLocalization: "en",
    platforms: [
        .iOS(.v17)
    ],
    products: [
        .library(
            name: "BallisticSpecAppFeature",
            targets: ["BallisticSpecAppFeature"]
        ),
        .library(
            name: "BallisticSpecBallisticsFeature",
            targets: ["BallisticSpecBallisticsFeature"]
        ),
        .library(
            name: "BallisticSpecFavoritesFeature",
            targets: ["BallisticSpecFavoritesFeature"]
        ),
        .library(
            name: "BallisticSpecHitFactorFeature",
            targets: ["BallisticSpecHitFactorFeature"]
        ),
        .library(
            name: "BallisticSpecSettingsFeature",
            targets: ["BallisticSpecSettingsFeature"]
        ),
        .library(
            name: "BallisticSpecSharedBridge",
            targets: ["BallisticSpecSharedBridge"]
        ),
        .library(
            name: "BallisticSpecClients",
            targets: ["BallisticSpecClients"]
        ),
        .library(
            name: "BallisticSpecDesignSystem",
            targets: ["BallisticSpecDesignSystem"]
        ),
        .library(
            name: "BallisticSpecLocalization",
            targets: ["BallisticSpecLocalization"]
        ),
        .library(
            name: "BallisticSpecMatchFeature",
            targets: ["BallisticSpecMatchFeature"]
        ),
        .library(
            name: "BallisticSpecSniperFeature",
            targets: ["BallisticSpecSniperFeature"]
        ),
        .library(
            name: "BallisticSpecTargetFeature",
            targets: ["BallisticSpecTargetFeature"]
        ),
        .library(
            name: "BallisticSpecShotTimerFeature",
            targets: ["BallisticSpecShotTimerFeature"]
        ),
    ],
    dependencies: [
        .package(
            url: "https://github.com/pointfreeco/swift-composable-architecture.git",
            from: "1.17.0"
        )
    ],
    targets: [
        .target(
            name: "BallisticSpecDesignSystem"
        ),
        .target(
            name: "BallisticSpecLocalization",
            exclude: ["Resources/.gitkeep"],
            resources: [.process("Resources")]
        ),
        .target(
            name: "BallisticSpecClients",
            dependencies: [
                .product(name: "ComposableArchitecture", package: "swift-composable-architecture"),
                "BallisticSpecDesignSystem",
            ]
        ),
        .target(
            name: "BallisticSpecBallisticsFeature",
            dependencies: [
                .product(name: "ComposableArchitecture", package: "swift-composable-architecture"),
                "BallisticSpecClients",
                "BallisticSpecDesignSystem",
                "BallisticSpecLocalization",
            ]
        ),
        .target(
            name: "BallisticSpecFavoritesFeature",
            dependencies: [
                .product(name: "ComposableArchitecture", package: "swift-composable-architecture"),
                "BallisticSpecClients",
                "BallisticSpecDesignSystem",
                "BallisticSpecLocalization",
            ]
        ),
        .target(
            name: "BallisticSpecHitFactorFeature",
            dependencies: [
                .product(name: "ComposableArchitecture", package: "swift-composable-architecture"),
                "BallisticSpecClients",
                "BallisticSpecDesignSystem",
                "BallisticSpecLocalization",
            ]
        ),
        .target(
            name: "BallisticSpecSettingsFeature",
            dependencies: [
                .product(name: "ComposableArchitecture", package: "swift-composable-architecture"),
                "BallisticSpecClients",
                "BallisticSpecDesignSystem",
                "BallisticSpecLocalization",
            ]
        ),
        .target(
            name: "BallisticSpecAppFeature",
            dependencies: [
                .product(name: "ComposableArchitecture", package: "swift-composable-architecture"),
                "BallisticSpecClients",
                "BallisticSpecDesignSystem",
                "BallisticSpecBallisticsFeature",
                "BallisticSpecFavoritesFeature",
                "BallisticSpecHitFactorFeature",
                "BallisticSpecLocalization",
                "BallisticSpecMatchFeature",
                "BallisticSpecSettingsFeature",
                "BallisticSpecShotTimerFeature",
                "BallisticSpecSniperFeature",
                "BallisticSpecTargetFeature",
            ]
        ),
        .target(
            name: "BallisticSpecMatchFeature",
            dependencies: [
                .product(name: "ComposableArchitecture", package: "swift-composable-architecture"),
                "BallisticSpecClients",
                "BallisticSpecDesignSystem",
                "BallisticSpecLocalization",
            ]
        ),
        .target(
            name: "BallisticSpecSniperFeature",
            dependencies: [
                .product(name: "ComposableArchitecture", package: "swift-composable-architecture"),
                "BallisticSpecClients",
                "BallisticSpecDesignSystem",
                "BallisticSpecLocalization",
            ]
        ),
        .target(
            name: "BallisticSpecTargetFeature",
            dependencies: [
                .product(name: "ComposableArchitecture", package: "swift-composable-architecture"),
                "BallisticSpecClients",
                "BallisticSpecDesignSystem",
                "BallisticSpecLocalization",
            ]
        ),
        .target(
            name: "BallisticSpecShotTimerFeature",
            dependencies: [
                .product(name: "ComposableArchitecture", package: "swift-composable-architecture"),
                "BallisticSpecClients",
                "BallisticSpecDesignSystem",
                "BallisticSpecLocalization",
            ]
        ),
        .binaryTarget(
            name: "Shared",
            path: "Frameworks/Shared.xcframework"
        ),
        .target(
            name: "BallisticSpecSharedBridge",
            dependencies: [
                "Shared",
                .product(name: "ComposableArchitecture", package: "swift-composable-architecture"),
                "BallisticSpecClients",
                "BallisticSpecDesignSystem",
                "BallisticSpecLocalization",
            ]
        ),
        .testTarget(
            name: "BallisticSpecAppFeatureTests",
            dependencies: [
                "BallisticSpecAppFeature",
                "BallisticSpecBallisticsFeature",
                "BallisticSpecClients",
                "BallisticSpecDesignSystem",
                "BallisticSpecFavoritesFeature",
                "BallisticSpecHitFactorFeature",
                "BallisticSpecMatchFeature",
                "BallisticSpecSettingsFeature",
                "BallisticSpecShotTimerFeature",
                "BallisticSpecSniperFeature",
                "BallisticSpecTargetFeature",
                .product(name: "ComposableArchitecture", package: "swift-composable-architecture"),
            ]
        ),
        .testTarget(
            name: "BallisticSpecFavoritesFeatureTests",
            dependencies: [
                "BallisticSpecFavoritesFeature",
                "BallisticSpecClients",
                .product(name: "ComposableArchitecture", package: "swift-composable-architecture"),
            ]
        ),
        .testTarget(
            name: "BallisticSpecBallisticsFeatureTests",
            dependencies: [
                "BallisticSpecBallisticsFeature",
                "BallisticSpecClients",
                .product(name: "ComposableArchitecture", package: "swift-composable-architecture"),
            ]
        ),
        .testTarget(
            name: "BallisticSpecHitFactorFeatureTests",
            dependencies: [
                "BallisticSpecHitFactorFeature",
                "BallisticSpecClients",
                "BallisticSpecDesignSystem",
                "BallisticSpecLocalization",
                .product(name: "ComposableArchitecture", package: "swift-composable-architecture"),
            ]
        ),
        .testTarget(
            name: "BallisticSpecSettingsFeatureTests",
            dependencies: [
                "BallisticSpecSettingsFeature",
                "BallisticSpecClients",
                "BallisticSpecDesignSystem",
                "BallisticSpecLocalization",
                .product(name: "ComposableArchitecture", package: "swift-composable-architecture"),
            ]
        ),
        .testTarget(
            name: "BallisticSpecSharedBridgeTests",
            dependencies: [
                "BallisticSpecSharedBridge",
                "BallisticSpecClients",
                "BallisticSpecDesignSystem",
                "BallisticSpecLocalization",
                "Shared",
                .product(name: "ComposableArchitecture", package: "swift-composable-architecture"),
            ]
        ),
        .testTarget(
            name: "BallisticSpecLocalizationTests",
            dependencies: [
                "BallisticSpecLocalization",
                "BallisticSpecClients",
            ]
        ),
        .testTarget(
            name: "BallisticSpecMatchFeatureTests",
            dependencies: [
                "BallisticSpecMatchFeature",
                "BallisticSpecClients",
                "BallisticSpecDesignSystem",
                "BallisticSpecLocalization",
                .product(name: "ComposableArchitecture", package: "swift-composable-architecture"),
            ]
        ),
        .testTarget(
            name: "BallisticSpecSniperFeatureTests",
            dependencies: [
                "BallisticSpecSniperFeature",
                "BallisticSpecClients",
                "BallisticSpecDesignSystem",
                "BallisticSpecLocalization",
                .product(name: "ComposableArchitecture", package: "swift-composable-architecture"),
            ]
        ),
        .testTarget(
            name: "BallisticSpecTargetFeatureTests",
            dependencies: [
                "BallisticSpecTargetFeature",
                "BallisticSpecClients",
                "BallisticSpecDesignSystem",
                "BallisticSpecLocalization",
                .product(name: "ComposableArchitecture", package: "swift-composable-architecture"),
            ]
        ),
        .testTarget(
            name: "BallisticSpecShotTimerFeatureTests",
            dependencies: [
                "BallisticSpecShotTimerFeature",
                "BallisticSpecClients",
                "BallisticSpecDesignSystem",
                "BallisticSpecLocalization",
                .product(name: "ComposableArchitecture", package: "swift-composable-architecture"),
            ]
        ),
    ]
)
