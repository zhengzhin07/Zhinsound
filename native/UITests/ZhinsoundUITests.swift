import XCTest

final class ZhinsoundUITests: XCTestCase {
    private let themes = ["liquid", "neon", "cyber", "sakura", "gold", "amoled"]

    override func setUpWithError() throws {
        continueAfterFailure = false
    }

    @MainActor
    func testOnboardingAddsThreeFormatsAndLyricsSeek() {
        let app = launch("-uiForceOnboarding")
        capture("onboarding", app)
        tap("welcome-demo", in: app)
        tap("home-featured", in: app)
        tap("mini-open", in: app)
        capture("player-demo", app)
        tap("player-lyrics", in: app)
        tap("lyrics-line-1", in: app)
        capture("lyrics-demo", app)
        app.buttons["Đóng lời bài hát"].tap()
        tap("player-queue", in: app)
        XCTAssertTrue(app.navigationBars["Hàng chờ"].waitForExistence(timeout: 5))
        capture("queue-demo", app)
        app.buttons["Xong"].tap()
        tap("player-sleep", in: app)
        let fifteen = app.buttons["15 phút"]
        XCTAssertTrue(fifteen.waitForExistence(timeout: 5))
        fifteen.tap()
        XCTAssertTrue(app.staticTexts.containing(NSPredicate(format: "label BEGINSWITH %@", "Còn")).firstMatch.waitForExistence(timeout: 5))
        capture("sleep-demo", app)
    }

    @MainActor
    func testSixThemesAcrossScreens() {
        let app = launch("-uiSkipOnboarding")
        tap("home-demo", in: app)
        XCTAssertTrue(app.buttons["home-featured"].waitForExistence(timeout: 20))
        for theme in themes {
            tap("tab-settings", in: app)
            tap("theme-\(theme)", in: app)
            capture("\(theme)-settings", app)
            tap("tab-home", in: app)
            capture("\(theme)-home", app)
            tap("home-featured", in: app)
            capture("\(theme)-mini", app)
            tap("mini-open", in: app)
            capture("\(theme)-playing", app)
            tap("player-lyrics", in: app)
            capture("\(theme)-lyrics", app)
            app.buttons["Đóng lời bài hát"].tap()
            tap("player-queue", in: app)
            capture("\(theme)-queue", app)
            app.buttons["Xong"].tap()
            tap("player-close", in: app)
            tap("tab-library", in: app)
            capture("\(theme)-library", app)
            tap("filter-albums", in: app)
            tap("album-cell", in: app)
            capture("\(theme)-album", app)
            app.navigationBars.buttons.firstMatch.tap()
            let artistFilter = app.buttons["filter-artists"].firstMatch
            if !artistFilter.isHittable { app.scrollViews.containing(.button, identifier: "filter-albums").firstMatch.swipeLeft() }
            tap("filter-artists", in: app)
            tap("artist-cell", in: app)
            capture("\(theme)-artist", app)
            app.navigationBars.buttons.firstMatch.tap()
            let playlistFilter = app.buttons["filter-playlists"].firstMatch
            if !playlistFilter.isHittable { app.scrollViews.containing(.button, identifier: "filter-artists").firstMatch.swipeRight() }
            tap("filter-playlists", in: app)
            capture("\(theme)-playlists", app)
            tap("tab-search", in: app)
            capture("\(theme)-search", app)
        }
    }

    @MainActor
    func testVietnameseSearchAndPlaylistCreation() {
        let app = launch("-uiSkipOnboarding")
        tap("home-demo", in: app)
        XCTAssertTrue(app.buttons["home-featured"].waitForExistence(timeout: 20))
        tap("tab-search", in: app)
        let query = app.textFields["search-query"]
        XCTAssertTrue(query.waitForExistence(timeout: 5))
        query.tap()
        query.typeText("duong chan troi\n")
        XCTAssertTrue(app.staticTexts["Đường Chân Trời"].firstMatch.waitForExistence(timeout: 5))
        tap("tab-library", in: app)
        let filters = app.scrollViews.containing(.button, identifier: "filter-tracks").firstMatch
        if !app.buttons["filter-playlists"].firstMatch.isHittable && filters.exists { filters.swipeLeft() }
        tap("filter-playlists", in: app)
        tap("library-create-playlist", in: app)
        app.alerts.textFields.firstMatch.typeText("Test nhạc")
        app.alerts.buttons["Tạo"].tap()
        XCTAssertTrue(app.staticTexts["Test nhạc"].waitForExistence(timeout: 5))
        capture("playlist-created", app)
    }

    @MainActor
    func testLargeTypeAndReducedEffects() {
        let app = launch("-uiSkipOnboarding", "-uiReduceEffects", "-uiLargeType")
        capture("large-type-empty-home", app)
        tap("tab-library", in: app)
        capture("large-type-empty-library", app)
        tap("tab-settings", in: app)
        capture("large-type-settings", app)
        XCTAssertTrue(app.buttons["theme-liquid"].exists)
    }

    @MainActor
    private func launch(_ arguments: String...) -> XCUIApplication {
        let app = XCUIApplication()
        app.launchArguments = ["-uiTesting"] + arguments
        app.launch()
        return app
    }

    @MainActor
    private func tap(_ identifier: String, in app: XCUIApplication, file: StaticString = #filePath, line: UInt = #line) {
        let control = app.buttons[identifier].firstMatch
        XCTAssertTrue(control.waitForExistence(timeout: 15), identifier, file: file, line: line)
        if !control.isHittable {
            let scroll = app.scrollViews.containing(.button, identifier: identifier).firstMatch
            if scroll.exists { scroll.swipeUp() }
        }
        control.tap()
    }

    @MainActor
    private func capture(_ name: String, _ app: XCUIApplication) {
        let attachment = XCTAttachment(screenshot: app.screenshot())
        attachment.name = name
        attachment.lifetime = .keepAlways
        add(attachment)
    }
}
