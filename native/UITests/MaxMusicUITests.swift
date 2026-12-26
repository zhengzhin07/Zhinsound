import XCTest

final class MaxMusicUITests: XCTestCase {
    func testLaunchShowsAUsableWindow() {
        let app = XCUIApplication()
        app.launch()
        XCTAssertTrue(app.staticTexts["MaxMusic"].firstMatch.waitForExistence(timeout: 5))
    }
}
