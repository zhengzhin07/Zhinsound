// SPDX-License-Identifier: AGPL-3.0-or-later
import XCTest

final class PlaybackUITests: XCTestCase {
    @MainActor
    func testHomePlayOpensPlayer() throws {
        continueAfterFailure = false
        let app = XCUIApplication(bundleIdentifier: "app.zhinsound.player")
        app.launchArguments = ["-ZhinReview", "tap", "-AppleLanguages", "(vi)", "-AppleLocale", "vi_VN"]
        app.launch()
        let elements = app.descendants(matching: .any)
        let intro = elements.matching(identifier: "zhin-skip-intro").firstMatch
        XCTAssertTrue(intro.waitForExistence(timeout: 5))
        intro.coordinate(withNormalizedOffset: CGVector(dx: 0.75, dy: 0.3)).tap()
        let removed = XCTNSPredicateExpectation(predicate: NSPredicate(format: "exists == false"), object: intro)
        wait(for: [removed], timeout: 3)
        let button = elements.matching(identifier: "zhin-play-button").firstMatch
        let song = elements.matching(NSPredicate(format: "label CONTAINS %@", "Kiểm tra phát")).firstMatch
        // Compose accessibility sometimes merges the title and the play button into the card.
        if button.waitForExistence(timeout: 12), button.isHittable {
            button.tap()
        } else {
            XCTAssertTrue(song.waitForExistence(timeout: 15))
            song.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.5)).tap()
        }
        let expanded = elements.matching(identifier: "zhin-player-lyrics").firstMatch
        let title = elements.matching(identifier: "zhin-now-playing-title").firstMatch
        XCTAssertTrue(expanded.waitForExistence(timeout: 12) || title.exists)
        // Keep the tested process foregrounded while its VLC probe confirms both seeks.
        Thread.sleep(forTimeInterval: 3)
        let shot = XCTAttachment(screenshot: app.screenshot())
        shot.lifetime = .keepAlways
        add(shot)
    }
}
