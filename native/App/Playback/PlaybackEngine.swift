import AVFoundation
import Combine
import MediaPlayer
import UIKit
import ZhinsoundCore

enum SleepChoice: Equatable {
    case minutes(Int)
    case endOfTrack
}

@MainActor
final class PlaybackTimeline: ObservableObject {
    @Published fileprivate(set) var elapsed = 0.0
}

@MainActor
final class PlaybackEngine: ObservableObject {
    @Published private(set) var queue = MusicQueue()
    @Published private(set) var track: Track?
    let timeline = PlaybackTimeline()
    var elapsed: Double { timeline.elapsed }
    @Published private(set) var isPlaying = false
    @Published private(set) var sleepChoice: SleepChoice?
    @Published private(set) var sleepDeadline: Date?
    @Published var errorText: String?

    private let library: MusicLibrary
    private let player = AVPlayer()
    private var tick: Any?
    private var itemStatus: NSKeyValueObservation?
    private var itemEnd: AnyCancellable?
    private var itemError: AnyCancellable?
    private var notifications: [AnyCancellable] = []
    private var remoteTargets: [(MPRemoteCommand, Any)] = []
    private var sleepTask: Task<Void, Never>?
    private var resumeAfterInterruption = false
    private var onlineTrack: (track: Track, url: URL)?

    init(library: MusicLibrary) {
        self.library = library
        player.audiovisualBackgroundPlaybackPolicy = .continuesIfPossible
        observeAudioSession()
        installRemoteCommands()
        tick = player.addPeriodicTimeObserver(forInterval: CMTime(seconds: 0.20, preferredTimescale: 600),
                                              queue: .main) { [weak self] time in
            guard time.seconds.isFinite else { return }
            Task { @MainActor [weak self] in
                guard let self, self.track != nil else { return }
                let current = self.player.currentTime().seconds
                guard current.isFinite, abs(current - time.seconds) < 0.45 else { return }
                self.timeline.elapsed = max(0, current)
            }
        }
    }

    deinit {
        if let tick { player.removeTimeObserver(tick) }
        for (command, token) in remoteTargets { command.removeTarget(token) }
        sleepTask?.cancel()
    }

    var isStreaming: Bool { track != nil && track?.id == onlineTrack?.track.id }
    var duration: Double { track?.duration ?? 0 }
    var canNext: Bool { track != nil && (!queue.upcoming.isEmpty || queue.repeatMode == .all) }

    #if !ZHINSOUND_ONLINE
    func play(_ chosen: Track, from tracks: [Track]) {
        onlineTrack = nil
        let list = tracks.contains(where: { $0.id == chosen.id }) ? tracks : [chosen]
        queue.start(list.map(\.id), at: chosen.id)
        load(chosen)
    }
    #endif

    func playStream(_ track: Track, url: URL) {
        onlineTrack = (track, url)
        queue.start([track.id], at: track.id)
        load(track)
    }

    func stopStream() {
        guard let onlineTrack else { return }
        removeTrack(onlineTrack.track)
        self.onlineTrack = nil
    }

    func queuedTrack(id: UUID) -> Track? {
        if let onlineTrack, onlineTrack.track.id == id { return onlineTrack.track }
        #if ZHINSOUND_ONLINE
        return nil
        #else
        return library.track(id: id)
        #endif
    }

    #if !ZHINSOUND_ONLINE
    func enqueue(_ track: Track) {
        if self.track == nil { play(track, from: [track]) } else { queue.add(track.id) }
        syncRemoteAvailability()
    }
    #endif

    func togglePlay() {
        if isPlaying { pause() } else { resume() }
    }

    private func resume() {
        guard track != nil else { return }
        if duration > 0 && elapsed >= duration - 0.08 { seek(to: 0) }
        do {
            let session = AVAudioSession.sharedInstance()
            try session.setCategory(.playback, mode: .default)
            try session.setActive(true)
            player.play()
            isPlaying = true
            publishNowPlaying()
        } catch {
            errorText = error.localizedDescription
        }
    }

    func pause(restoreOtherAudio: Bool = false) {
        player.pause()
        isPlaying = false
        publishNowPlaying()
        if restoreOtherAudio {
            try? AVAudioSession.sharedInstance().setActive(false, options: .notifyOthersOnDeactivation)
        }
    }

    func seek(to time: Double) {
        guard track != nil, time.isFinite else { return }
        let position = min(max(0, time), duration)
        timeline.elapsed = position
        player.seek(to: CMTime(seconds: position, preferredTimescale: 600), toleranceBefore: .zero, toleranceAfter: .zero)
        publishNowPlaying()
    }

    func next() {
        if let id = queue.next(manual: true), let following = queuedTrack(id: id) { load(following) }
        syncRemoteAvailability()
    }

    func previous() {
        if elapsed > 3 || queue.history.isEmpty {
            seek(to: 0)
        } else if let id = queue.previous(), let prior = queuedTrack(id: id) {
            load(prior)
        }
        syncRemoteAvailability()
    }

    func playUpcoming(at index: Int) {
        if let id = queue.playUpcoming(at: index), let chosen = queuedTrack(id: id) { load(chosen) }
    }

    func removeUpcoming(at indexes: IndexSet) {
        queue.removeUpcoming(at: indexes)
        syncRemoteAvailability()
    }

    func moveUpcoming(from indexes: IndexSet, to index: Int) {
        queue.moveUpcoming(from: indexes, to: index)
    }

    func toggleShuffle() { queue.toggleShuffle() }

    func cycleRepeat() {
        switch queue.repeatMode {
        case .off: queue.repeatMode = .all
        case .all: queue.repeatMode = .one
        case .one: queue.repeatMode = .off
        }
        syncRemoteAvailability()
    }

    func removeTrack(_ discarded: Track) {
        queue.removeTrack(discarded.id)
        if track?.id == discarded.id {
            pause(restoreOtherAudio: true)
            player.replaceCurrentItem(with: nil)
            track = nil
            timeline.elapsed = 0
            MPNowPlayingInfoCenter.default().nowPlayingInfo = nil
        }
        syncRemoteAvailability()
    }

    func scheduleSleep(_ choice: SleepChoice?) {
        sleepTask?.cancel()
        sleepChoice = choice
        sleepDeadline = nil
        guard case let .minutes(minutes) = choice else { return }
        sleepDeadline = Date().addingTimeInterval(Double(minutes * 60))
        sleepTask = Task { @MainActor [weak self] in
            do {
                try await Task.sleep(for: .seconds(minutes * 60))
            } catch { return }
            self?.refreshSleep()
        }
    }

    func refreshSleep() {
        guard let deadline = sleepDeadline, deadline <= Date() else { return }
        pause(restoreOtherAudio: true)
        scheduleSleep(nil)
    }

    private func load(_ chosen: Track) {
        itemEnd = nil
        itemError = nil
        itemStatus = nil
        let streamURL = onlineTrack.flatMap { $0.track.id == chosen.id ? $0.url : nil }
        #if ZHINSOUND_ONLINE
        guard let url = streamURL else {
            errorText = "Nguồn nhạc chưa cung cấp luồng phát cho bài này."
            return
        }
        #else
        let url = streamURL ?? library.mediaURL(for: chosen)
        #endif
        let item = AVPlayerItem(url: url)
        track = chosen
        timeline.elapsed = 0
        player.replaceCurrentItem(with: item)
        itemEnd = NotificationCenter.default.publisher(for: .AVPlayerItemDidPlayToEndTime, object: item)
            .receive(on: DispatchQueue.main)
            .sink { [weak self] _ in self?.finished() }
        itemError = NotificationCenter.default.publisher(for: .AVPlayerItemFailedToPlayToEndTime, object: item)
            .receive(on: DispatchQueue.main)
            .sink { [weak self] _ in self?.playbackFailed() }
        itemStatus = item.observe(\.status, options: [.new]) { [weak self] item, _ in
            guard item.status == .failed else { return }
            let message = streamURL != nil ? "Luồng phát đã hết hạn hoặc không khả dụng. Hãy mở lại bài từ nguồn nhạc."
                : item.error?.localizedDescription
            Task { @MainActor [weak self] in
                if self?.track?.id == chosen.id { self?.playbackFailed(message) }
            }
        }
        resume()
        #if !ZHINSOUND_ONLINE
        if isPlaying && streamURL == nil { library.recordPlay(chosen.id) }
        #endif
        syncRemoteAvailability()
    }

    private func playbackFailed(_ message: String? = nil) {
        pause(restoreOtherAudio: true)
        errorText = message ?? (isStreaming ? "Không mở được luồng. Hãy mở lại bài từ nguồn nhạc."
                                           : "Không phát được bài này. Hãy kiểm tra lại tệp âm thanh.")
    }

    private func finished() {
        if sleepChoice == .endOfTrack {
            pause(restoreOtherAudio: true)
            timeline.elapsed = duration
            scheduleSleep(nil)
            publishNowPlaying()
        } else if let id = queue.next(), let next = queuedTrack(id: id) {
            if track?.id == id {
                seek(to: 0)
                resume()
            } else {
                load(next)
            }
        } else {
            timeline.elapsed = duration
            pause(restoreOtherAudio: true)
        }
    }

    private func observeAudioSession() {
        let center = NotificationCenter.default
        notifications.append(center.publisher(for: AVAudioSession.interruptionNotification)
            .receive(on: DispatchQueue.main)
            .sink { [weak self] notification in
                guard let self,
                      let raw = notification.userInfo?[AVAudioSessionInterruptionTypeKey] as? UInt,
                      let type = AVAudioSession.InterruptionType(rawValue: raw) else { return }
                if type == .began {
                    self.resumeAfterInterruption = self.isPlaying
                    self.pause()
                } else {
                    let rawOptions = notification.userInfo?[AVAudioSessionInterruptionOptionKey] as? UInt ?? 0
                    let mayResume = AVAudioSession.InterruptionOptions(rawValue: rawOptions).contains(.shouldResume)
                    if self.resumeAfterInterruption && mayResume { self.resume() }
                    self.resumeAfterInterruption = false
                }
            })
        notifications.append(center.publisher(for: AVAudioSession.routeChangeNotification)
            .receive(on: DispatchQueue.main)
            .sink { [weak self] notification in
                if let raw = notification.userInfo?[AVAudioSessionRouteChangeReasonKey] as? UInt,
                   AVAudioSession.RouteChangeReason(rawValue: raw) == .oldDeviceUnavailable {
                    self?.pause()
                }
            })
    }

    private func installRemoteCommands() {
        let remote = MPRemoteCommandCenter.shared()
        register(remote.playCommand) { engine, _ in engine.resume() }
        register(remote.pauseCommand) { engine, _ in engine.pause() }
        register(remote.togglePlayPauseCommand) { engine, _ in engine.togglePlay() }
        register(remote.nextTrackCommand) { engine, _ in engine.next() }
        register(remote.previousTrackCommand) { engine, _ in engine.previous() }
        register(remote.changePlaybackPositionCommand) { engine, event in
            if let event = event as? MPChangePlaybackPositionCommandEvent { engine.seek(to: event.positionTime) }
        }
        syncRemoteAvailability()
    }

    private func register(_ command: MPRemoteCommand, _ action: @escaping @MainActor (PlaybackEngine, MPRemoteCommandEvent) -> Void) {
        let token = command.addTarget { [weak self] event in
            Task { @MainActor [weak self] in
                guard let self, self.track != nil else { return }
                action(self, event)
            }
            return .success
        }
        remoteTargets.append((command, token))
    }

    private func syncRemoteAvailability() {
        let remote = MPRemoteCommandCenter.shared()
        remote.playCommand.isEnabled = track != nil
        remote.pauseCommand.isEnabled = track != nil
        remote.togglePlayPauseCommand.isEnabled = track != nil
        remote.changePlaybackPositionCommand.isEnabled = track != nil
        remote.previousTrackCommand.isEnabled = track != nil
        remote.nextTrackCommand.isEnabled = canNext
    }

    private func publishNowPlaying() {
        guard let track else { return }
        var info: [String: Any] = [
            MPMediaItemPropertyTitle: track.title,
            MPMediaItemPropertyArtist: track.artist,
            MPMediaItemPropertyAlbumTitle: track.album,
            MPMediaItemPropertyPlaybackDuration: track.duration,
            MPNowPlayingInfoPropertyElapsedPlaybackTime: elapsed,
            MPNowPlayingInfoPropertyPlaybackRate: isPlaying ? 1.0 : 0.0,
        ]
        if let cover = library.artwork(for: track) {
            info[MPMediaItemPropertyArtwork] = MPMediaItemArtwork(boundsSize: cover.size) { _ in cover }
        }
        MPNowPlayingInfoCenter.default().nowPlayingInfo = info
    }
}
