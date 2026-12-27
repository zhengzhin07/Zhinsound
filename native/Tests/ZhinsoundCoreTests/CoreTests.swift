import Foundation
import XCTest
@testable import ZhinsoundCore

final class CoreTests: XCTestCase {
    func testRepeatDoesNotInterceptManualNext() {
        let ids = (0..<3).map { _ in UUID() }
        var queue = MusicQueue()
        queue.start(ids, at: ids[0])
        queue.repeatMode = .one
        XCTAssertEqual(queue.next(), ids[0])
        XCTAssertEqual(queue.next(manual: true), ids[1])
        XCTAssertEqual(queue.previous(), ids[0])
    }

    func testRepeatAllWrapAndQueueEditing() {
        let ids = (0..<4).map { _ in UUID() }
        var queue = MusicQueue()
        queue.start(ids, at: ids[0])
        queue.moveUpcoming(from: IndexSet(integer: 2), to: 0)
        queue.removeUpcoming(at: IndexSet(integer: 2))
        XCTAssertEqual(queue.upcoming, [ids[3], ids[1]])
        XCTAssertEqual(queue.next(), ids[3])
        XCTAssertEqual(queue.next(), ids[1])
        XCTAssertNil(queue.next())
        queue.repeatMode = .all
        XCTAssertEqual(queue.next(), ids[0])
    }

    func testLyricsHonorOffsetAndRepeatedTags() {
        let lyrics = Lyrics("[ar:Tên]\n[offset:-500]\n[00:05.00][00:11.000]Mưa\n[00:02,50]Gió")
        XCTAssertEqual(lyrics.lines.map(\.time), [2, 4.5, 10.5])
        XCTAssertNil(lyrics.activeLine(at: 1.9))
        XCTAssertEqual(lyrics.activeLine(at: 2)?.text, "Gió")
        XCTAssertEqual(lyrics.activeLine(at: 10.5)?.text, "Mưa")
    }

    func testVietnameseSearchAndRemoval() {
        let track = Track(fileName: "test.flac", title: "Đường Chân Trời", artist: "Mưa", album: "Đêm", duration: 20)
        XCTAssertTrue(track.matches("  duong chan troi  "))
        XCTAssertTrue(track.matches("DEM"))
        XCTAssertFalse(track.matches("ngày"))
        var library = LibrarySnapshot()
        library.tracks = [track]
        library.favorites.insert(track.id)
        library.playlists = [Playlist(name: "Nhạc", trackIDs: [track.id, track.id])]
        library.lyrics[track.id] = "[00:01]Mưa"
        library.recordPlay(of: track.id)
        library.remove(track.id)
        XCTAssertTrue(library.favorites.isEmpty && library.recent.isEmpty && library.lyrics.isEmpty)
        XCTAssertEqual(library.playlists.first?.trackIDs, [])
    }

    func testShuffleRestoresOrderAfterAnUpcomingRemoval() throws {
        let ids = (0..<5).map { _ in UUID() }
        var queue = MusicQueue()
        queue.start(ids, at: ids[0])
        queue.toggleShuffle()
        XCTAssertEqual(queue.current, ids[0])
        let removedIndex = try XCTUnwrap(queue.upcoming.firstIndex(of: ids[3]))
        queue.removeUpcoming(at: IndexSet(integer: removedIndex))
        queue.toggleShuffle()
        XCTAssertEqual(queue.upcoming, [ids[1], ids[2], ids[4]])
    }

    func testQueueSelectionPreservesRemainingTracks() {
        let ids = (0..<4).map { _ in UUID() }
        var queue = MusicQueue()
        queue.start(ids, at: ids[0])
        XCTAssertEqual(queue.playUpcoming(at: 1), ids[2])
        XCTAssertEqual(queue.upcoming, [ids[1], ids[3]])
        XCTAssertEqual(queue.previous(), ids[0])
        queue.removeTrack(ids[0])
        XCTAssertNil(queue.current)
        XCTAssertEqual(queue.next(), ids[2])
    }

    func testNonfiniteLyricMetadataCannotBreakSeeking() {
        let lyrics = Lyrics("\u{FEFF}[00:01]Mưa\n[offset:inf]\n[00:02]Gió")
        XCTAssertEqual(lyrics.lines.map(\.time), [1, 2])
        XCTAssertEqual(lyrics.activeLine(at: 2)?.text, "Gió")
    }

    func testSavedLibraryRoundTripsUnicodeAndPlaylist() throws {
        let track = Track(fileName: "local.m4a", title: "Cơn mưa", artist: "Mai", album: "Phố", duration: 19)
        var library = LibrarySnapshot()
        library.tracks = [track]
        library.favorites = [track.id]
        library.playlists = [Playlist(name: "Nhạc đêm", trackIDs: [track.id])]
        library.lyrics[track.id] = "[00:03.00]Mây"
        library.recordPlay(of: track.id)
        let restored = try JSONDecoder().decode(LibrarySnapshot.self, from: JSONEncoder().encode(library))
        XCTAssertEqual(restored.tracks, [track])
        XCTAssertEqual(restored.playlists, library.playlists)
        XCTAssertEqual(restored.favorites, library.favorites)
        XCTAssertEqual(restored.lyrics, library.lyrics)
        XCTAssertEqual(restored.recent, [track.id])
    }
}
