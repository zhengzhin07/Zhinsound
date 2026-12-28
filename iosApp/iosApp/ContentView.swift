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
    func createGlass() -> UIView {
        let effect: UIVisualEffect
        if #available(iOS 26.0, *) {
            let treatment = UIGlassEffect(style: .regular)
            treatment.tintColor = UIColor(red: 0.14, green: 0.11, blue: 0.23, alpha: 0.30)
            effect = treatment
        } else {
            effect = UIBlurEffect(style: .systemThinMaterial)
        }
        let glass = UIVisualEffectView(effect: effect)
        glass.overrideUserInterfaceStyle = .dark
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
    @State private var intro = true

    var body: some View {
        ZStack {
            ComposeView().ignoresSafeArea()
            if intro {
                ZhinIntro { intro = false }.zIndex(1)
            }
        }
    }
}
