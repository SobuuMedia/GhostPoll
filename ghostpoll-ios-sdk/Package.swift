// swift-tools-version: 5.9

import PackageDescription

let package = Package(
    name: "GhostPoll",
    platforms: [
        .iOS(.v16),
        .macOS(.v13)
    ],
    products: [
        .library(name: "GhostPoll", targets: ["GhostPoll"])
    ],
    targets: [
        .target(
            name: "GhostPoll",
            path: "Sources/GhostPoll"
        ),
        .testTarget(
            name: "GhostPollTests",
            dependencies: ["GhostPoll"],
            path: "Tests/GhostPollTests"
        )
    ]
)
