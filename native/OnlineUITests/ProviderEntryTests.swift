import XCTest

final class ProviderEntryTests: XCTestCase {
    @MainActor
    func testJellyfinSignInStreamsAndSignsOutFromSearch() {
        continueAfterFailure = false
        let app = XCUIApplication()
        app.launchArguments = ["-uiTesting", "-uiSkipOnboarding"]
        app.launch()
        let search = app.buttons["tab-search"]
        XCTAssertTrue(search.waitForExistence(timeout: 15))
        search.tap()
        let provider = app.buttons["search-provider"]
        XCTAssertTrue(provider.waitForExistence(timeout: 5))
        provider.tap()
        XCTAssertTrue(app.navigationBars["Nguồn nhạc"].waitForExistence(timeout: 10))
        let jellyfin = app.buttons["provider-jellyfin"]
        XCTAssertTrue(jellyfin.waitForExistence(timeout: 15))
        waitUntilEnabled(jellyfin)
        XCTAssertTrue(app.buttons["provider-import"].exists)
        capture("nguon-nhac-zhinsound", app)
        app.buttons["Xong"].tap()
        XCTAssertTrue(app.textFields["search-query"].waitForExistence(timeout: 5))
        provider.tap()

        jellyfin.tap()
        let confirm = app.buttons["Cài"]
        XCTAssertTrue(confirm.waitForExistence(timeout: 45))
        confirm.tap()
        let account = app.buttons["provider-account-action"]
        XCTAssertTrue(account.waitForExistence(timeout: 45))
        XCTAssertEqual(account.label, "Đăng nhập")
        waitUntilEnabled(account)
        account.tap()

        let web = app.webViews.firstMatch
        XCTAssertTrue(web.waitForExistence(timeout: 20))
        enter("https://127.0.0.1:18443", into: web.textFields.element(boundBy: 0))
        enter("Fixture", into: web.textFields.element(boundBy: 1))
        enter("demo", into: web.secureTextFields.firstMatch)
        web.buttons["Sign in"].tap()
        XCTAssertTrue(app.staticTexts["Đã đăng nhập"].waitForExistence(timeout: 30))
        capture("nguon-nhac-da-dang-nhap", app)

        let query = app.textFields["provider-search-query"]
        enter("fixture\n", into: query)
        let track = app.buttons.matching(NSPredicate(format: "label CONTAINS %@", "Zhin Fixture Audio")).firstMatch
        XCTAssertTrue(track.waitForExistence(timeout: 25))
        track.tap()
        let player = app.buttons["mini-open"]
        XCTAssertTrue(player.waitForExistence(timeout: 25))
        player.tap()
        let progress = app.descendants(matching: .any)
            .matching(NSPredicate(format: "label == %@", "Tua bài hát")).firstMatch
        XCTAssertTrue(progress.waitForExistence(timeout: 10))
        let moving = XCTNSPredicateExpectation(
            predicate: NSPredicate(format: "(value BEGINSWITH %@) AND NOT (value BEGINSWITH %@)", "0:", "0:00"),
            object: progress
        )
        XCTAssertEqual(XCTWaiter.wait(for: [moving], timeout: 20), .completed)
        capture("nguon-nhac-dang-phat", app)

        let beforeBackground = elapsedSeconds(progress)
        XCUIDevice.shared.press(.home)
        XCTAssertTrue(app.wait(for: .runningBackground, timeout: 10))
        Thread.sleep(forTimeInterval: 5)
        app.activate()
        XCTAssertTrue(progress.waitForExistence(timeout: 10))
        XCTAssertGreaterThanOrEqual(elapsedSeconds(progress) - beforeBackground, 4,
                                    "The Jellyfin stream must advance while the app is in the background.")
        capture("nguon-nhac-phat-nen", app)

        app.buttons["player-close"].tap()
        provider.tap()
        XCTAssertTrue(account.waitForExistence(timeout: 15))
        XCTAssertEqual(account.label, "Đăng xuất")
        waitUntilEnabled(account)
        account.tap()
        XCTAssertTrue(app.staticTexts["Cần đăng nhập"].waitForExistence(timeout: 20))
        app.buttons["Xong"].tap()
        XCTAssertFalse(player.exists)
    }

    @MainActor
    private func elapsedSeconds(_ element: XCUIElement) -> Int {
        let time = (element.value as? String)?.split(separator: " ").first
        let components = time?.split(separator: ":").compactMap { Int($0) }
        guard let components, components.count == 2 else {
            XCTFail("Cannot read elapsed time from the playback progress.")
            return 0
        }
        return components[0] * 60 + components[1]
    }

    @MainActor
    private func enter(_ text: String, into field: XCUIElement, file: StaticString = #filePath, line: UInt = #line) {
        XCTAssertTrue(field.waitForExistence(timeout: 10), file: file, line: line)
        field.tap()
        field.typeText(text)
    }

    @MainActor
    private func waitUntilEnabled(_ button: XCUIElement, file: StaticString = #filePath, line: UInt = #line) {
        let enabled = XCTNSPredicateExpectation(predicate: NSPredicate(format: "enabled == true"), object: button)
        XCTAssertEqual(XCTWaiter.wait(for: [enabled], timeout: 20), .completed, file: file, line: line)
    }

    @MainActor
    private func capture(_ name: String, _ app: XCUIApplication) {
        let screenshot = XCTAttachment(screenshot: app.screenshot())
        screenshot.name = name
        screenshot.lifetime = .keepAlways
        add(screenshot)
    }
}
