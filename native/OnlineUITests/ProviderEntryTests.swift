import XCTest

final class ProviderEntryTests: XCTestCase {
    @MainActor
    func testSearchOpensZhinsoundProviderSheet() throws {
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
        let enabled = XCTNSPredicateExpectation(predicate: NSPredicate(format: "enabled == true"), object: jellyfin)
        XCTAssertEqual(XCTWaiter.wait(for: [enabled], timeout: 15), .completed)
        XCTAssertTrue(app.buttons["provider-import"].exists)
        let screenshot = XCTAttachment(screenshot: app.screenshot())
        screenshot.name = "nguon-nhac-zhinsound"
        screenshot.lifetime = .keepAlways
        add(screenshot)
        app.buttons["Xong"].tap()
        XCTAssertTrue(app.textFields["search-query"].waitForExistence(timeout: 5))
    }
}
