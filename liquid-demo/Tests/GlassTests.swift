import XCTest

final class GlassTests: XCTestCase {
    @MainActor
    func testGlassAndTransport() {
        let app = XCUIApplication()
        app.launch()
        let tools = app.buttons["Tùy chỉnh kính"].firstMatch
        XCTAssertTrue(tools.waitForExistence(timeout: 15))
        tools.tap()
        let clear = app.buttons["Đổi độ trong của kính"].firstMatch
        XCTAssertTrue(clear.waitForExistence(timeout: 4))
        clear.tap()
        app.buttons["Đổi màu kính"].firstMatch.tap()
        app.buttons["Đóng tùy chỉnh"].firstMatch.tap()
        let mini = app.buttons["mini-song"].firstMatch
        XCTAssertTrue(mini.waitForExistence(timeout: 5))
        mini.tap()
        let play = app.buttons["player-play"].firstMatch
        XCTAssertTrue(play.waitForExistence(timeout: 6))
        play.tap()
        let isPlaying = NSPredicate(format: "label == %@", "Tạm dừng")
        XCTAssertEqual(XCTWaiter.wait(for:[XCTNSPredicateExpectation(predicate:isPlaying,object:play)],timeout:6),.completed)
        play.tap()
        app.buttons["Tiếp"].firstMatch.tap()
        XCTAssertTrue(app.staticTexts["Mưa bên ô cửa"].firstMatch.waitForExistence(timeout: 5))
        app.buttons["Thu nhỏ"].firstMatch.tap()
        XCTAssertTrue(mini.waitForExistence(timeout: 4))
        app.swipeUp()
        app.swipeDown()
        XCTAssertTrue(app.wait(for:.runningForeground, timeout: 3))
    }
}
