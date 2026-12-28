// Zhinsound • SPDX-License-Identifier: AGPL-3.0-or-later
import SwiftUI

/// Short opening animation over the app, which loads underneath. A tap skips it.
struct ZhinIntro: View {
    let done: () -> Void
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var shown = false
    @State private var ripple = false
    @State private var titled = false
    @State private var leaving = false

    private let night = Color(red: 0 / 255, green: 6 / 255, blue: 41 / 255)
    private let neon = Color(red: 0.0, green: 0.62, blue: 1.0)

    var body: some View {
        GeometryReader { screen in
            let side = min(min(screen.size.width, screen.size.height) * 0.82, 440)
            ZStack {
                night
                VStack(spacing: 8) {
                    ZStack {
                        if !reduceMotion {
                            ForEach(0..<3, id: \.self) { ring in
                                Circle()
                                    .stroke(neon.opacity(0.55), lineWidth: 1.5)
                                    .frame(width: side * 0.72, height: side * 0.72)
                                    .scaleEffect(ripple ? 1.75 : 0.9)
                                    .opacity(ripple ? 0 : 0.8)
                                    .animation(.easeOut(duration: 1.3).delay(0.25 + Double(ring) * 0.22), value: ripple)
                            }
                        }
                        Image("ZhinLogo")
                            .resizable()
                            .scaledToFit()
                            .frame(width: side, height: side)
                            // Feather the artwork's edges into the backdrop.
                            .mask(RadialGradient(gradient: Gradient(colors: [.black, .black, .clear]),
                                                 center: .center, startRadius: 0, endRadius: side * 0.56))
                            .scaleEffect(shown || reduceMotion ? 1 : 0.62)
                            .rotationEffect(.degrees(shown || reduceMotion ? 0 : -24))
                            .opacity(shown ? 1 : 0)
                    }
                    Text("Zhinsound")
                        .font(.system(size: 32, weight: .heavy, design: .rounded))
                        .foregroundColor(.white)
                        .shadow(color: neon.opacity(0.8), radius: 12)
                        .opacity(titled ? 1 : 0)
                        .offset(y: titled || reduceMotion ? 0 : 14)
                }
                .scaleEffect(leaving && !reduceMotion ? 1.14 : 1)
            }
        }
        .ignoresSafeArea()
        .opacity(leaving ? 0 : 1)
        .contentShape(Rectangle())
        .onTapGesture { leave() }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("Zhinsound")
        .onAppear {
            withAnimation(.spring(response: 0.7, dampingFraction: 0.68)) { shown = true }
            ripple = true
            withAnimation(.easeOut(duration: 0.45).delay(0.45)) { titled = true }
            DispatchQueue.main.asyncAfter(deadline: .now() + (reduceMotion ? 1.0 : 2.1)) { leave() }
        }
    }

    private func leave() {
        guard !leaving else { return }
        withAnimation(.easeInOut(duration: 0.4)) { leaving = true }
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.4) { done() }
    }
}
