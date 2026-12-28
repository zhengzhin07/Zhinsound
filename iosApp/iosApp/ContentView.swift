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
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var intro: Bool = {
        #if DEBUG && targetEnvironment(simulator)
        if let scene = UserDefaults.standard.string(forKey: "ZhinReview") { return scene == "first" }
        #endif
        return true
    }()

    var body: some View {
        ZStack {
            ComposeView().ignoresSafeArea()
                .allowsHitTesting(!intro)
                .accessibilityHidden(intro)
            if intro {
                ZhinIntro {
                    withAnimation(reduceMotion ? nil : .easeOut(duration: 0.22)) { intro = false }
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .background(Color.black)
                .ignoresSafeArea()
                .transition(.opacity)
                .zIndex(1)
            }
        }
    }
}
