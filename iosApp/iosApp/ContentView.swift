// Copyright (C) 2026 Kingkor Roy Tirtho and Spotube Contributors
//
// This program is free software: you can redistribute it and/or modify
// it under the terms of the GNU Affero General Public License as published by
// the Free Software Foundation, either version 3 of the License, or
// (at your option) any later version.
//
// This program is distributed in the hope that it will be useful,
// but WITHOUT ANY WARRANTY; without even the implied warranty of
// MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
// GNU Affero General Public License for more details.
//
// You should have received a copy of the GNU Affero General Public License
// along with this program.  If not, see <https://www.gnu.org/licenses/>.

import UIKit
import AVFoundation
import MediaPlayer
import SwiftUI
import ComposeApp

private final class GlassKit: NSObject, ZhinUIKit {
    #if DEBUG && targetEnvironment(simulator)
    private var exercisedTools = false
    #endif

    func settingsSearch(catalog: String, query: String, light: Bool, sink: ZhinSettingsSink) -> UIViewController {
        let field = ZhinSettingsSearch(index: ZhinSettingsIndex(catalog), sink: sink, light: light, query: query)
        let host = UIHostingController(rootView: field)
        if #available(iOS 16.4, *) { host.safeAreaRegions = [] }
        host.overrideUserInterfaceStyle = light ? .light : .dark
        host.view.backgroundColor = .clear
        host.view.isOpaque = false
        return host
    }

    func glassOptions() -> Int32 {
        let defaults = UserDefaults.standard
        let ocean = defaults.object(forKey: ZhinGlassKeys.ocean) as? Bool ?? true
        return (ocean ? 1 : 0) | (defaults.bool(forKey: ZhinGlassKeys.clear) ? 2 : 0)
    }

    func createIsland(toolbar: Bool, sink: ZhinActionSink) -> UIViewController {
        makeIsland(ZhinIslandState(toolbar: toolbar, sink: sink))
    }

    func createLyricsControls(sink: ZhinActionSink, seeker: ZhinSeekSink) -> UIViewController {
        let controls = ZhinLyricsDeck(model: ZhinLyricsModel(), sink: sink, seeker: seeker)
        let host = UIHostingController(rootView: controls)
        if #available(iOS 16.4, *) { host.safeAreaRegions = [] }
        host.overrideUserInterfaceStyle = .dark
        host.view.backgroundColor = .clear
        host.view.isOpaque = false
        return host
    }

    func updateLyricsControls(controller: UIViewController, labels: [String], playing: Bool,
                              guest: Bool, position: Float, buffered: Float, durationMs: Int64) {
        guard let host = controller as? UIHostingController<ZhinLyricsDeck>, labels.count == 4 else { return }
        let value = ZhinLyricsModel.Value(labels: labels, playing: playing, guest: guest,
            progress: position.isFinite ? min(1, max(0, CGFloat(position))) : 0,
            buffered: buffered.isFinite ? min(1, max(0, CGFloat(buffered))) : 0,
            seconds: CGFloat(max(0, durationMs)) / 1000)
        let model = host.rootView.model
        if model.value != value { model.value = value }
    }

    func createTransport(sink: ZhinActionSink) -> UIViewController {
        let model = ZhinIslandState(toolbar: false, sink: sink, surface: .transport)
        model.labels = Array(repeating: "", count: 5)
        model.selected = 0
        let host = makeIsland(model)
        host.overrideUserInterfaceStyle = .dark
        return host
    }

    func setTransport(controller: UIViewController, flags: Int32, labels: [String]) {
        guard let host = controller as? UIHostingController<ZhinIslandView>, labels.count == 5 else { return }
        let state = host.rootView.model
        if state.labels != labels { state.labels = labels }
        if state.selected != Int(flags) { state.selected = Int(flags) }
    }

    func createPlayerIsland(toggle: Bool, sink: ZhinActionSink) -> UIViewController {
        makeIsland(ZhinIslandState(toolbar: false, sink: sink, surface: toggle ? .toggle : .shortcuts))
    }

    private func makeIsland(_ state: ZhinIslandState) -> UIViewController {
        let host = UIHostingController(rootView: ZhinIslandView(model: state))
        if #available(iOS 16.4, *) { host.safeAreaRegions = [] }
        host.view.backgroundColor = .clear
        host.view.isOpaque = false
        return host
    }

    func applyIsland(controller: UIViewController, selected: Int32, first: String, second: String,
                     third: String, light: Bool) {
        guard let host = controller as? UIHostingController<ZhinIslandView> else { return }
        let state = host.rootView.model
        let labels = [first, second, third]
        if state.light != light { state.light = light }
        if state.labels != labels { state.labels = labels }
        if state.selected != Int(selected) { state.selected = Int(selected) }
        let style: UIUserInterfaceStyle = light ? .light : .dark
        if host.overrideUserInterfaceStyle != style { host.overrideUserInterfaceStyle = style }
        #if DEBUG && targetEnvironment(simulator)
        if state.toolbar, UserDefaults.standard.string(forKey: "ZhinReview") == "glass" {
            if !exercisedTools && selected == 0 {
                exercisedTools = true
                DispatchQueue.main.async { state.sink.action(code: 0) }
            } else if exercisedTools && selected == 1,
                      let dir = FileManager.default.urls(for: .cachesDirectory, in: .userDomainMask).first {
                try? Data("expanded".utf8).write(to: dir.appendingPathComponent("zhin-glass-state.txt"), options: .atomic)
            }
        }
        #endif
    }

    func createMini(sink: ZhinActionSink) -> UIViewController {
        let host = UIHostingController(rootView: ZhinNativeMini(model: ZhinMiniModel(sink: sink)))
        if #available(iOS 16.4, *) { host.safeAreaRegions = [] }
        host.view.backgroundColor = .clear
        host.view.isOpaque = false
        return host
    }

    func applyMini(controller: UIViewController, title: String, artist: String, playing: Bool,
                   tight: Bool, light: Bool, canSkip: Bool, toggleText: String, nextText: String) {
        guard let host = controller as? UIHostingController<ZhinNativeMini> else { return }
        let model = host.rootView.model
        let info = ZhinMiniInfo(title: title, artist: artist, playing: playing, tight: tight,
                                light: light, canSkip: canSkip, toggleText: toggleText, nextText: nextText)
        if model.info != info { model.info = info }
        let style: UIUserInterfaceStyle = light ? .light : .dark
        if host.overrideUserInterfaceStyle != style { host.overrideUserInterfaceStyle = style }
    }

    func miniArtwork(controller: UIViewController, image: UIImage?) {
        guard let host = controller as? UIHostingController<ZhinNativeMini> else { return }
        host.rootView.model.artwork = image
    }

    func miniProgress(controller: UIViewController, elapsed: Float, buffered: Float) {
        guard let host = controller as? UIHostingController<ZhinNativeMini> else { return }
        host.rootView.model.ring.progress = (CGFloat(elapsed), CGFloat(buffered))
    }

    func mediaArtwork(image: UIImage?) -> Any? {
        guard let source = image ?? UIImage(named: "ZhinLogo") else { return nil }
        #if DEBUG && targetEnvironment(simulator)
        if image != nil, UserDefaults.standard.string(forKey: "ZhinReview") == "player",
           let dir = FileManager.default.urls(for: .cachesDirectory, in: .userDomainMask).first {
            try? Data("decoded".utf8).write(to: dir.appendingPathComponent("zhin-artwork.txt"), options: .atomic)
        }
        #endif
        let cache = NSCache<NSNumber, UIImage>()
        cache.totalCostLimit = 6 * 1024 * 1024
        return MPMediaItemArtwork(boundsSize: source.size) { requested in
            let dimension = min(requested.width, requested.height)
            guard dimension.isFinite, dimension > 0, source.size.width > 0, source.size.height > 0 else { return source }
            let pixels = Int(min(1024, max(1, dimension.rounded(.up))))
            let key = NSNumber(value: pixels)
            if let hit = cache.object(forKey: key) { return hit }
            let side = CGFloat(pixels)
            let format = UIGraphicsImageRendererFormat()
            format.scale = 1
            format.opaque = true
            let square = UIGraphicsImageRenderer(size: CGSize(width: side, height: side), format: format).image { ctx in
                UIColor.black.setFill()
                ctx.fill(CGRect(x: 0, y: 0, width: side, height: side))
                let scale = side / min(source.size.width, source.size.height)
                let w = source.size.width * scale, h = source.size.height * scale
                source.draw(in: CGRect(x: (side-w)/2, y: (side-h)/2, width: w, height: h))
            }
            cache.setObject(square, forKey: key, cost: pixels * pixels * 4)
            return square
        }
    }

    func localVideo(audioPath: String) -> String? {
        let url = audioPath.hasPrefix("/") ? URL(fileURLWithPath: audioPath) : URL(string: audioPath)
        guard let audio = url, audio.isFileURL else { return nil }
        for ext in ["mp4", "mov", "m4v"] {
            let candidate = audio.deletingPathExtension().appendingPathExtension(ext)
            if candidate != audio, FileManager.default.isReadableFile(atPath: candidate.path) {
                return candidate.absoluteString
            }
        }
        return nil
    }

    func videoView(url: String, sink: ZhinActionSink) -> UIView {
        ZhinMotionCover(url: url, sink: sink)
    }

    func syncVideo(view: UIView, playing: Bool, elapsed: Double) {
        (view as? ZhinMotionCover)?.sync(playing, elapsed)
    }

    func stopVideo(view: UIView) {
        (view as? ZhinMotionCover)?.stop()
    }

    func createGlass() -> UIView {
        let effect: UIVisualEffect
        if #available(iOS 26.0, *) {
            let options = glassOptions()
            let treatment = UIGlassEffect(style: options & 2 == 2 ? .clear : .regular)
            if options & 1 == 1 {
                treatment.tintColor = UIColor(red: 0.09, green: 0.57, blue: 0.91, alpha: 0.16)
            }
            effect = treatment
        } else {
            effect = UIBlurEffect(style: .systemUltraThinMaterial)
        }
        let glass = UIVisualEffectView(effect: effect)
        glass.layer.cornerCurve = .continuous
        glass.isUserInteractionEnabled = false
        glass.accessibilityElementsHidden = true
        return glass
    }

    func feedback() {
        UIImpactFeedbackGenerator(style: .light).impactOccurred(intensity: 0.65)
    }
}

// A silent, optional picture layer. VLC retains the queue, audio session and remote commands.
private final class ZhinMotionCover: UIView {
    override class var layerClass: AnyClass { AVPlayerLayer.self }
    private var screen: AVPlayerLayer { layer as! AVPlayerLayer }
    private let player = AVPlayer()
    private var observation: NSKeyValueObservation?
    private var failure: ZhinActionSink?
    private var requested = false
    private var target: Double = 0
    private var inactive = false
    private var previousSeek = -10.0

    init(url: String, sink: ZhinActionSink) {
        super.init(frame: .zero)
        failure = sink
        isUserInteractionEnabled = false
        accessibilityElementsHidden = true
        layer.masksToBounds = true
        layer.cornerRadius = 22
        layer.cornerCurve = .continuous
        player.isMuted = true
        player.volume = 0
        player.allowsExternalPlayback = false
        player.preventsDisplaySleepDuringVideoPlayback = false
        player.audiovisualBackgroundPlaybackPolicy = .pauses
        screen.videoGravity = .resizeAspect
        screen.player = player
        guard let address = URL(string: url), address.scheme == "https" || address.isFileURL else {
            DispatchQueue.main.async { [weak self] in self?.failed() }
            return
        }
        let item = AVPlayerItem(url: address)
        observation = item.observe(\.status, options: [.new]) { [weak self] _, _ in
            DispatchQueue.main.async { self?.refresh() }
        }
        let center = NotificationCenter.default
        center.addObserver(self, selector: #selector(suspendVideo), name: UIApplication.willResignActiveNotification, object: nil)
        center.addObserver(self, selector: #selector(resumeVideo), name: UIApplication.didBecomeActiveNotification, object: nil)
        center.addObserver(self, selector: #selector(failed), name: .AVPlayerItemFailedToPlayToEndTime, object: item)
        player.replaceCurrentItem(with: item)
        DispatchQueue.main.asyncAfter(deadline: .now() + 15) { [weak self] in
            guard let self, !self.inactive, self.requested, !self.screen.isReadyForDisplay else { return }
            self.failed()
        }
    }
    required init?(coder: NSCoder) { nil }

    func sync(_ playing: Bool, _ elapsed: Double) {
        requested = playing
        target = elapsed.isFinite ? max(0, elapsed) : 0
        refresh()
    }
    @objc private func suspendVideo() { inactive = true; player.pause() }
    @objc private func resumeVideo() { inactive = false; refresh() }
    @objc private func failed() {
        let sink = failure
        stop()
        sink?.action(code: 1)
    }
    private func refresh() {
        guard let item = player.currentItem else { return }
        if item.status == .failed { failed(); return }
        guard item.status == .readyToPlay, !inactive else { player.pause(); return }
        if !requested { player.pause() }
        let length = item.duration.seconds
        let seek = length.isFinite && length > 0 ? target.truncatingRemainder(dividingBy: length) : target
        let time = CACurrentMediaTime()
        if abs(player.currentTime().seconds - seek) > 0.8 && time - previousSeek > 0.4 {
            previousSeek = time
            player.seek(to: CMTime(seconds: seek, preferredTimescale: 600))
        }
        if requested, player.timeControlStatus == .paused { player.play() }
    }
    func stop() {
        failure = nil
        observation = nil
        NotificationCenter.default.removeObserver(self)
        player.pause()
        player.replaceCurrentItem(with: nil)
        screen.player = nil
    }
}

struct ComposeView: UIViewControllerRepresentable {
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @Environment(\.accessibilityReduceTransparency) private var reduceTransparency

    func makeCoordinator() -> ZhinAppearance {
        var scene: String?
        #if DEBUG && targetEnvironment(simulator)
        scene = UserDefaults.standard.string(forKey: "ZhinReview")
        #endif
        return ZhinAppearance(kit: GlassKit(), review: scene)
    }

    func makeUIViewController(context: Context) -> UIViewController {
        context.coordinator.updateAccessibility(motion: reduceMotion, transparency: reduceTransparency)
        return MainViewControllerKt.MainViewController(appearance: context.coordinator)
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {
        context.coordinator.updateAccessibility(motion: reduceMotion, transparency: reduceTransparency)
    }
}

struct ContentView: View {
    // Once per launch; returning from the background does not replay it.
    @State private var intro: Bool = {
        #if DEBUG && targetEnvironment(simulator)
        if let scene = UserDefaults.standard.string(forKey: "ZhinReview") { return scene == "first" || scene == "tap" }
        #endif
        return true
    }()

    var body: some View {
        ZStack {
            ComposeView().ignoresSafeArea()
                .allowsHitTesting(!intro)
                .accessibilityHidden(intro)
            if intro {
                ZhinIntro { intro = false }
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .ignoresSafeArea()
                .transition(.identity)
                .zIndex(1)
            }
        }
    }
}
