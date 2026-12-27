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
        XCTAssertFalse(app.buttons["home-provider"].exists)
        XCTAssertFalse(app.staticTexts["Jellyfin"].exists)
        XCTAssertFalse(app.buttons["tab-library"].exists)
        XCTAssertFalse(app.buttons["Nhập nhạc"].exists)
        capture(app, named: "Nguon-nhac")

        soundCloud.tap()
        let field = app.textFields["soundcloud-link"]
        XCTAssertTrue(field.waitForExistence(timeout: 10))
        capture(app, named: "SoundCloud")
        field.tap()
        field.typeText("https://example.com/artist/bai-hat")
        app.buttons["soundcloud-play"].tap()
        XCTAssertTrue(app.alerts["Liên kết SoundCloud"].waitForExistence(timeout: 5))
        XCTAssertFalse(app.otherElements["soundcloud-widget"].exists)
    }

    @MainActor
    func testOnlineSearchAndThemes() {
        let app = XCUIApplication()
        app.launchArguments = ["-uiTesting"]
        app.launch()

        app.buttons["tab-search"].tap()
        XCTAssertTrue(app.textFields["search-query"].waitForExistence(timeout: 5))
        XCTAssertTrue(app.buttons["catalog-spotify"].exists)
        XCTAssertFalse(app.buttons["search-provider"].exists)
        capture(app, named: "Tim-kiem")

        app.buttons["tab-settings"].tap()
        let theme = app.buttons["theme-neon"]
        XCTAssertTrue(theme.waitForExistence(timeout: 5))
        theme.tap()
        XCTAssertTrue(theme.isSelected)
        XCTAssertFalse(app.buttons["settings-sleep"].exists)
        capture(app, named: "Cai-dat-Neon")
    }

    @MainActor
    func testBothBundledPluginsCanBeEnabled() {
        let app = XCUIApplication()
        app.launchArguments = ["-uiTesting"]
        app.launch()

        for (source, title) in [("spotify", "Spotify"), ("youTubeMusic", "YouTube Music")] {
            let sourceButton = app.buttons["catalog-\(source)"]
            XCTAssertTrue(sourceButton.waitForExistence(timeout: 10))
            sourceButton.tap()
            let review = app.buttons["catalog-plugin-review"]
            XCTAssertTrue(review.waitForExistence(timeout: 20))
            review.tap()
            XCTAssertTrue(app.buttons["catalog-plugin-enable"].waitForExistence(timeout: 20))
            XCTAssertTrue(app.staticTexts[title].firstMatch.exists)
            capture(app, named: "Quyen-plugin-\(source)")
            app.buttons["catalog-plugin-enable"].tap()
            let ready = app.descendants(matching: .any).matching(NSPredicate(
                format: "identifier == %@ OR identifier == %@", "catalog-plugin-account", "catalog-plugin-query"
            )).firstMatch
            let error = app.staticTexts["catalog-plugin-error"].firstMatch
            XCTAssertTrue(ready.waitForExistence(timeout: 40), error.exists ? error.label : "Plugin did not start")
            capture(app, named: "Danh-muc-\(source)")
            app.buttons["Xong"].tap()
        }
    }

    @MainActor
    private func capture(_ app: XCUIApplication, named name: String) {
        let attachment = XCTAttachment(screenshot: app.screenshot())
        attachment.name = name
        attachment.lifetime = .keepAlways
        add(attachment)
    }
}
