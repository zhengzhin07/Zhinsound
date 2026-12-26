import Foundation

public struct LyricLine: Identifiable, Equatable, Sendable {
    public let id: Int
    public let time: Double
    public let text: String
}

public struct Lyrics: Equatable, Sendable {
    public let lines: [LyricLine]

    public init(_ content: String) {
        let input = content.first == "\u{FEFF}" ? String(content.dropFirst()) : content
        let rows = input.components(separatedBy: .newlines)
        let offset = rows.compactMap { line -> Double? in
            let trimmed = line.trimmingCharacters(in: .whitespaces)
            guard trimmed.lowercased().hasPrefix("[offset:"), trimmed.hasSuffix("]") else { return nil }
            guard let milliseconds = Double(trimmed.dropFirst(8).dropLast()), milliseconds.isFinite
            else { return nil }
            return milliseconds / 1000
        }.last ?? 0
        var entries: [(Double, String)] = []
        for row in rows {
            var remaining = row[...]
            var times: [Double] = []
            while remaining.first == "[", let close = remaining.firstIndex(of: "]") {
                let stamp = remaining[remaining.index(after: remaining.startIndex)..<close]
                let parts = stamp.split(separator: ":", maxSplits: 1)
                guard parts.count == 2, let minutes = Double(parts[0]),
                      let seconds = Double(parts[1].replacingOccurrences(of: ",", with: ".")),
                      minutes.isFinite, (0..<60).contains(seconds), minutes >= 0 else { break }
                let time = minutes * 60 + seconds + offset
                guard time.isFinite else { break }
                times.append(max(0, time))
                remaining = remaining[remaining.index(after: close)...]
            }
            let words = remaining.trimmingCharacters(in: .whitespaces)
            for time in times { entries.append((time, words)) }
        }
        lines = entries.enumerated().map { LyricLine(id: $0.offset, time: $0.element.0, text: $0.element.1) }
            .sorted { $0.time == $1.time ? $0.id < $1.id : $0.time < $1.time }
    }

    public func activeLine(at time: Double) -> LyricLine? {
        var lower = 0
        var upper = lines.count
        while lower < upper {
            let middle = (lower + upper) / 2
            if lines[middle].time <= time { lower = middle + 1 } else { upper = middle }
        }
        return lower == 0 ? nil : lines[lower - 1]
    }
}
