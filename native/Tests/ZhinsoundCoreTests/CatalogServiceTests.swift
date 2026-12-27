import Foundation
import XCTest
@testable import ZhinsoundCore

final class CatalogServiceTests: XCTestCase {
    func testCatalogTrackLinksStayOnTheOfficialServices() {
        let spotifyID = String(repeating: "a", count: 22)
        XCTAssertEqual(CatalogService.spotify.trackURL(id: "spotify:track:" + spotifyID)?.absoluteString,
                       "https://open.spotify.com/track/" + spotifyID)
        XCTAssertEqual(CatalogService.youTubeMusic.trackURL(id: "aB_c-D12345")?.absoluteString,
                       "https://music.youtube.com/watch?v=aB_c-D12345")
        XCTAssertNil(CatalogService.spotify.trackURL(id: "https://example.org/track"))
        XCTAssertNil(CatalogService.youTubeMusic.trackURL(id: "aB_c-D12345\n"))
        XCTAssertNil(CatalogService.soundCloud.trackURL(id: "aB_c-D12345"))
    }

    func testCatalogSearchUsesOfficialHostsAndEncodesSearchText() throws {
        let query = "nhạc Việt + live / remix"
        let spotify = try XCTUnwrap(CatalogService.spotify.browseURL(query: query))
        XCTAssertEqual(spotify.host, "open.spotify.com")
        XCTAssertTrue(spotify.absoluteString.contains("live%20%2F%20remix"))

        for (service, host) in [(CatalogService.youTubeMusic, "music.youtube.com"),
                                (CatalogService.soundCloud, "soundcloud.com")] {
            let url = try XCTUnwrap(service.browseURL(query: query))
            XCTAssertEqual(url.host, host)
            XCTAssertTrue(url.absoluteString.contains("%2B"))
            let components = URLComponents(url: url, resolvingAgainstBaseURL: false)
            XCTAssertEqual(components?.queryItems?.first?.value, query)
        }
    }

    func testPublicSoundCloudTracksAndSetsLoadTheOfficialWidget() throws {
        for path in ["/artist/track", "/artist/sets/playlist"] {
            let sharedLink = "https://www.soundcloud.com\(path)?utm_source=clipboard"
            XCTAssertEqual(CatalogService.publicSoundCloudURL(trackLink: sharedLink)?.absoluteString,
                           "https://soundcloud.com\(path)")
            let url = try XCTUnwrap(CatalogService.soundCloudPlayerURL(
                trackLink: sharedLink
            ))
            let parameters = URLComponents(url: url, resolvingAgainstBaseURL: false)?.queryItems
            XCTAssertEqual(url.host, "w.soundcloud.com")
            XCTAssertEqual(parameters?.first(where: { $0.name == "url" })?.value, "https://soundcloud.com\(path)")
            XCTAssertEqual(parameters?.first(where: { $0.name == "auto_play" })?.value, "false")
        }
        XCTAssertNil(CatalogService.soundCloudPlayerURL(trackLink: "https://soundcloud.com.example.org/artist/track"))
        XCTAssertNil(CatalogService.soundCloudPlayerURL(trackLink: "https://soundcloud.com@other.example/artist/track"))
        XCTAssertNil(CatalogService.soundCloudPlayerURL(trackLink: "file:///music/track.mp3"))
        XCTAssertNil(CatalogService.publicSoundCloudURL(trackLink: "https://example.org/artist/track"))
    }
}
