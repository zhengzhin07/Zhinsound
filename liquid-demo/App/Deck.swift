// SPDX-License-Identifier: AGPL-3.0-or-later
import SwiftUI
import AVFoundation

struct SceneSound: Identifiable {
    let id: Int
    let title: String
    let place: String
    let color: Color
    let cover: UIImage

    static let all: [SceneSound] = {
        let info: [(String,String,Color)] = [
            ("Sóng đêm","Nha Trang",Color(red: 0.08, green: 0.59, blue: 1)),
            ("Mưa bên ô cửa","Hà Nội",.pink), ("Gió qua rừng","Đà Lạt",.teal),
            ("Bến chiều","Hội An",.orange), ("Thành phố ngủ","Sài Gòn",.indigo),
            ("Nước chảy qua đá","Cao Bằng",.mint)
        ]
        let sheet = UIImage(named:"covers")?.cgImage
        return info.enumerated().map { i, item in
            let rect = CGRect(x: (i % 3) * 512 + 2, y: (i / 3) * 512 + 2, width: 508, height: 508)
            let tile = sheet?.cropping(to: rect).map { UIImage(cgImage: $0) }
            return SceneSound(id: i, title: item.0, place: item.1, color: item.2, cover: tile ?? UIImage())
        }
    }()
}

@MainActor
final class Deck: ObservableObject {
    let tracks = SceneSound.all
    @Published var index = 0
    @Published var saved = Set(UserDefaults.standard.array(forKey: "stars") as? [Int] ?? [0, 2])
    @Published var playing = false
    @Published var presented = false
    @Published var problem: String?
    @Published var position = 0.0
    @Published var duration = 36.0
    @Published var tinted = true
    @Published var clear = false
    @Published var repeatOne = false
    @Published var shuffle = false
    private var player: AVAudioPlayer?
    var track: SceneSound { tracks[index] }
    var accent: Color { tinted ? .init(red: 0.23, green: 0.76, blue: 1) : .white }

    func toggleSave(_ i: Int) {
        if !saved.insert(i).inserted { saved.remove(i) }
        UserDefaults.standard.set(Array(saved), forKey: "stars")
    }

    func switchTo(_ i: Int, start: Bool = true) {
        if i != index { player?.stop(); player = nil; position = 0; playing = false }
        index = i
        if start { resume() }
    }

    func toggle(_ i: Int) {
        if index == i && playing {
            player?.pause()
            playing = false
        } else { switchTo(i) }
    }

    private func resume() {
        do {
            try AVAudioSession.sharedInstance().setCategory(.playback)
            try AVAudioSession.sharedInstance().setActive(true)
            if player == nil {
                guard let url = Bundle.main.url(forResource: "s\(index)", withExtension: "m4a")
                    else { throw CocoaError(.fileNoSuchFile) }
                let sound = try AVAudioPlayer(contentsOf: url)
                duration = sound.duration
                player = sound
            }
            guard let player else { return }
            if position >= duration - 0.03 { position = 0 }
            player.currentTime = position
            playing = player.play()
            if !playing { problem = "Không thể bắt đầu phát âm thanh." }
        } catch { playing = false; problem = error.localizedDescription }
    }
    func interrupt() { player?.pause(); playing = false }
    func step(_ delta: Int) {
        let hop = (shuffle && delta > 0) ? Int.random(in: 1..<tracks.count) : delta
        switchTo((index + hop + tracks.count) % tracks.count)
    }
    func seek(_ value: Double) {
        position = min(max(0, value), duration - 0.03)
        player?.currentTime = position
    }
    func tick() {
        guard playing, let player else { return }
        if player.isPlaying { position = player.currentTime }
        else if position > duration - 0.65 {
            if repeatOne { position = 0; resume() } else { step(1) }
        } else { playing = false }
    }
}
