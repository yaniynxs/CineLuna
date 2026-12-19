// swift-tools-version: 5.9
import PackageDescription

let package = Package(
    name: "CineLunaApple",
    platforms: [
        .iOS(.v17),
        .macOS(.v14)
    ],
    products: [
        .library(
            name: "CineLunaCore",
            targets: ["CineLunaCore"]
        )
    ],
    targets: [
        .target(
            name: "CineLunaCore",
            path: "Sources/CineLunaCore"
        ),
        .testTarget(
            name: "CineLunaCoreTests",
            dependencies: ["CineLunaCore"],
            path: "Tests/CineLunaCoreTests"
        )
    ]
)
