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
            name: "BallisticSpecHitFactorFeature",
            targets: ["BallisticSpecHitFactorFeature"]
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
            name: "BallisticSpecHitFactorFeature",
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
                "BallisticSpecHitFactorFeature",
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
                "BallisticSpecClients",
                "BallisticSpecDesignSystem",
                "BallisticSpecHitFactorFeature",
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
    ]
)
