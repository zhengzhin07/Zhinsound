// swift-tools-version: 6.0
import PackageDescription

let package = Package(
    name: "ZhinsoundCore",
    platforms: [.iOS(.v17)],
    products: [.library(name: "ZhinsoundCore", targets: ["ZhinsoundCore"])],
    targets: [
        .target(name: "ZhinsoundCore"),
        .testTarget(name: "ZhinsoundCoreTests", dependencies: ["ZhinsoundCore"])
    ]
)
