import XCTest

final class CatalogEntryTests: XCTestCase {
    @MainActor
    func testOnlineHomeHasSourcesAndNoLocalMusicActions() {
        let app = XCUIApplication()
        app.launchArguments = ["-uiTesting"]
        app.launch()

        let soundCloud = app.buttons["catalog-soundCloud"]
        XCTAssertTrue(soundCloud.waitForExistence(timeout: 15))
        XCTAssertTrue(app.buttons["catalog-spotify"].exists)
        XCTAssertTrue(app.buttons["catalog-youTubeMusic"].exists)
        XCTAssertFalse(app.buttons["tab-library"].exists)
        XCTAssertFalse(app.buttons["Nhập nhạc"].exists)

        soundCloud.tap()
        let field = app.textFields["soundcloud-link"]
        XCTAssertTrue(field.waitForExistence(timeout: 10))
        field.tap()
        field.typeText("https://example.com/artist/bai-hat")
        app.buttons["soundcloud-play"].tap()
        XCTAssertTrue(app.alerts["Liên kết SoundCloud"].waitForExistence(timeout: 5))
        XCTAssertFalse(app.otherElements["soundcloud-widget"].exists)
    }
}
