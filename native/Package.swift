// swift-tools-version: 6.0
import PackageDescription

let package = Package(
    name: "MaxMusicCore",
    platforms: [.iOS(.v17)],
    products: [.library(name: "MaxMusicCore", targets: ["MaxMusicCore"])],
    targets: [
        .target(name: "MaxMusicCore"),
        .testTarget(name: "MaxMusicCoreTests", dependencies: ["MaxMusicCore"])
    ]
)
