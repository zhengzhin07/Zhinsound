import Foundation

public enum RepeatMode: String, CaseIterable, Codable, Sendable { case off, all, one }

public struct MusicQueue: Equatable, Sendable {
    public private(set) var current: UUID?
    public private(set) var upcoming: [UUID] = []
    public private(set) var history: [UUID] = []
    public var repeatMode: RepeatMode = .off
    public private(set) var isShuffled = false
    private var unshuffled: [UUID] = []

    public init() {}

    public mutating func start(_ ids: [UUID], at selected: UUID) {
        guard let index = ids.firstIndex(of: selected) else { return }
        current = selected
        upcoming = Array(ids.dropFirst(index + 1))
        unshuffled = upcoming
        history = Array(ids.prefix(index))
        if isShuffled { upcoming.shuffle() }
    }

    public mutating func add(_ id: UUID) {
        upcoming.append(id)
        unshuffled.append(id)
    }

    public mutating func next(manual: Bool = false) -> UUID? {
        if repeatMode == .one && !manual { return current }
        if upcoming.isEmpty && repeatMode == .all, let current {
            upcoming = history + [current]
            unshuffled = upcoming
            history = []
            if isShuffled { upcoming.shuffle() }
            currentCycleAdvance()
            return self.current
        }
        guard !upcoming.isEmpty else { return nil }
        if let current { history.append(current) }
        currentCycleAdvance()
        return current
    }

    private mutating func currentCycleAdvance() {
        let id = upcoming.removeFirst()
        if let index = unshuffled.firstIndex(of: id) { unshuffled.remove(at: index) }
        current = id
    }

    public mutating func previous() -> UUID? {
        guard let last = history.popLast() else { return nil }
        if let current {
            upcoming.insert(current, at: 0)
            unshuffled.insert(current, at: 0)
        }
        current = last
        return last
    }

    public mutating func toggleShuffle() {
        isShuffled.toggle()
        upcoming = isShuffled ? upcoming.shuffled() : unshuffled
    }

    public mutating func removeUpcoming(at indexes: IndexSet) {
        for index in indexes.reversed() where upcoming.indices.contains(index) {
            let id = upcoming.remove(at: index)
            if let original = unshuffled.firstIndex(of: id) { unshuffled.remove(at: original) }
        }
    }

    public mutating func moveUpcoming(from indexes: IndexSet, to target: Int) {
        let selected = indexes.filter { upcoming.indices.contains($0) }
        let moved = selected.map { upcoming[$0] }
        guard !moved.isEmpty else { return }
        let insertion = min(max(target - selected.filter { $0 < target }.count, 0), upcoming.count - selected.count)
        for index in selected.reversed() { upcoming.remove(at: index) }
        upcoming.insert(contentsOf: moved, at: insertion)
        unshuffled = upcoming
    }

    public mutating func playUpcoming(at index: Int) -> UUID? {
        guard upcoming.indices.contains(index) else { return nil }
        moveUpcoming(from: IndexSet(integer: index), to: 0)
        return next(manual: true)
    }

    public mutating func removeTrack(_ id: UUID) {
        upcoming.removeAll { $0 == id }
        unshuffled.removeAll { $0 == id }
        history.removeAll { $0 == id }
        if current == id { current = nil }
    }
}
