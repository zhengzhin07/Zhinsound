// Zhinsound • SPDX-License-Identifier: AGPL-3.0-or-later
import AVFoundation
import SwiftUI
import UIKit

/// The launch screen stays static. This local clip runs once after the app has a window.
struct ZhinIntro: UIViewRepresentable {
    let done: () -> Void

    func makeUIView(context: Context) -> SnowVideoView {
        let view = SnowVideoView()
        view.onFinish = done
        return view
    }

    func updateUIView(_ view: SnowVideoView, context: Context) {
        view.onFinish = done
    }

    static func dismantleUIView(_ view: SnowVideoView, coordinator: ()) {
        view.dispose()
    }
}

final class SnowVideoView: UIView {
    override class var layerClass: AnyClass { AVPlayerLayer.self }
    private var videoLayer: AVPlayerLayer { layer as! AVPlayerLayer }
    private var statusObservation: NSKeyValueObservation?
    private var started = false
    private var ending = false
    private var reachedEnd = false
    private var faded = false
    private var fade: UIViewPropertyAnimator?
    private var exitObserver: Any?
    private var durationObservation: NSKeyValueObservation?
    var onFinish: (() -> Void)?

    #if DEBUG && targetEnvironment(simulator)
    private var titleObserver: Any?
    private func proof(_ state: String) {
        guard ["first", "tap"].contains(UserDefaults.standard.string(forKey: "ZhinReview") ?? ""),
              let cache = FileManager.default.urls(for: .cachesDirectory, in: .userDomainMask).first else { return }
        try? Data(state.utf8).write(to: cache.appendingPathComponent("zhin-intro-\(state).txt"), options: .atomic)
    }
    #endif

    override func didMoveToWindow() {
        super.didMoveToWindow()
        guard window != nil, !started else { return }
        started = true
        backgroundColor = .black
        videoLayer.videoGravity = .resizeAspect
        isAccessibilityElement = true
        accessibilityTraits = .button
        accessibilityIdentifier = "zhin-skip-intro"
        accessibilityLabel = Locale.preferredLanguages.first?.hasPrefix("vi") == true
            ? "Bỏ qua giới thiệu, mở Zhinsound" : "Skip intro and open Zhinsound"
        isUserInteractionEnabled = true
        addGestureRecognizer(UITapGestureRecognizer(target: self, action: #selector(skipIntro)))
        DispatchQueue.main.async { [weak self] in self?.start() }
    }

    @objc private func skipIntro() {
        guard onFinish != nil else { return }
        #if DEBUG && targetEnvironment(simulator)
        proof("skipped")
        #endif
        finish()
    }

    override func accessibilityActivate() -> Bool {
        guard onFinish != nil else { return false }
        skipIntro()
        return true
    }

    private func start() {
        guard onFinish != nil else { return }
        guard let url = Bundle.main.url(forResource: "ZhinsoundSnow", withExtension: "mp4") else {
            finish()
            return
        }
        // Ambient respects the silent switch. VLC sets its own playback category when music starts.
        let session = AVAudioSession.sharedInstance()
        var quiet = session.isOtherAudioPlaying || session.secondaryAudioShouldBeSilencedHint
        if session.category == .soloAmbient || session.category == .ambient {
            do { try session.setCategory(.ambient, mode: .default) }
            catch { quiet = true }
        } else {
            quiet = true
        }

        let item = AVPlayerItem(url: url)
        let player = AVPlayer(playerItem: item)
        player.allowsExternalPlayback = false
        player.isMuted = quiet
        player.volume = 0.35
        player.actionAtItemEnd = .pause
        videoLayer.player = player
        durationObservation = item.observe(\.duration, options: [.initial, .new]) { [weak self] item, _ in
            let seconds = item.duration.seconds
            guard seconds.isFinite, seconds > 0.6 else { return }
            DispatchQueue.main.async { [weak self] in
                guard let self, self.exitObserver == nil, !self.ending,
                      let active = self.videoLayer.player else { return }
                let lead = UIAccessibility.isReduceMotionEnabled ? 0.08 : 0.28
                let boundary = CMTime(seconds: seconds - lead, preferredTimescale: 600)
                self.exitObserver = active.addBoundaryTimeObserver(
                    forTimes: [NSValue(time: boundary)], queue: .main
                ) { [weak self] in self?.beginExit() }
            }
        }

        let center = NotificationCenter.default
        center.addObserver(self, selector: #selector(completed(_:)), name: .AVPlayerItemDidPlayToEndTime, object: item)
        center.addObserver(self, selector: #selector(failed(_:)), name: .AVPlayerItemFailedToPlayToEndTime, object: item)
        center.addObserver(self, selector: #selector(pause(_:)), name: UIApplication.willResignActiveNotification, object: nil)
        center.addObserver(self, selector: #selector(resume(_:)), name: UIApplication.didBecomeActiveNotification, object: nil)
        center.addObserver(self, selector: #selector(audioChanged(_:)), name: AVAudioSession.interruptionNotification, object: nil)
        statusObservation = item.observe(\.status, options: [.initial, .new]) { [weak self] item, _ in
            if item.status == .failed {
                DispatchQueue.main.async { self?.finish() }
            }
        }
        #if DEBUG && targetEnvironment(simulator)
        titleObserver = player.addBoundaryTimeObserver(
            forTimes: [NSValue(time: CMTime(seconds: 4.0, preferredTimescale: 600))], queue: .main
        ) { [weak self] in
            guard let self, self.videoLayer.isReadyForDisplay else { return }
            self.proof("title")
        }
        #endif
        resumeIfActive()
    }

    private func resumeIfActive() {
        guard UIApplication.shared.applicationState == .active else { return }
        if !reachedEnd { videoLayer.player?.play() }
        if let fade, fade.state == .active, !fade.isRunning { fade.startAnimation() }
    }

    private func freeze() {
        videoLayer.player?.pause()
        if fade?.isRunning == true { fade?.pauseAnimation() }
    }
    @objc private func pause(_ notification: Notification) { freeze() }
    @objc private func resume(_ notification: Notification) { resumeIfActive() }

    @objc private func audioChanged(_ notification: Notification) {
        guard let type = notification.userInfo?[AVAudioSessionInterruptionTypeKey] as? NSNumber else { return }
        DispatchQueue.main.async { [weak self] in
            if type.uintValue == AVAudioSession.InterruptionType.began.rawValue {
                self?.freeze()
            } else {
                self?.resumeIfActive()
            }
        }
    }

    // A missing or undecodable local resource should never lock the user out.
    @objc private func failed(_ notification: Notification) { finish() }

    // Keep the player attached for the entire dissolve. The previous version cleared
    // the video first, so SwiftUI faded an empty black rectangle over Home.
    private func beginExit() {
        guard !ending, onFinish != nil else { return }
        ending = true
        let reduced = UIAccessibility.isReduceMotionEnabled
        let duration = reduced ? 0.19 : (reachedEnd ? 0.33 : 0.54)
        let animator = UIViewPropertyAnimator(duration: duration, curve: .easeInOut) { [weak self] in
            self?.alpha = 0
            if !reduced { self?.transform = CGAffineTransform(scaleX: 1.025, y: 1.025) }
        }
        fade = animator
        animator.addCompletion { [weak self] _ in
            guard let self else { return }
            self.faded = true
            self.completeExitIfReady()
        }
        animator.startAnimation()
    }

    private func completeExitIfReady() {
        guard reachedEnd, faded, onFinish != nil else { return }
        #if DEBUG && targetEnvironment(simulator)
        proof("dissolved")
        #endif
        finish()
    }

    @objc private func completed(_ notification: Notification) {
        guard Thread.isMainThread else {
            DispatchQueue.main.async { [weak self] in self?.completed(notification) }
            return
        }
        reachedEnd = true
        #if DEBUG && targetEnvironment(simulator)
        proof("completed")
        #endif
        beginExit()
        completeExitIfReady()
    }

    private func finish() {
        if !Thread.isMainThread {
            DispatchQueue.main.async { [weak self] in self?.finish() }
            return
        }
        guard let callback = onFinish else { return }
        dispose()
        callback()
    }

    func dispose() {
        onFinish = nil
        if fade?.state == .active { fade?.stopAnimation(true) }
        fade = nil
        durationObservation?.invalidate()
        durationObservation = nil
        if let token = exitObserver { videoLayer.player?.removeTimeObserver(token) }
        exitObserver = nil
        statusObservation?.invalidate()
        statusObservation = nil
        NotificationCenter.default.removeObserver(self)
        #if DEBUG && targetEnvironment(simulator)
        if let token = titleObserver { videoLayer.player?.removeTimeObserver(token) }
        titleObserver = nil
        #endif
        videoLayer.player?.pause()
        videoLayer.player = nil
    }
}
