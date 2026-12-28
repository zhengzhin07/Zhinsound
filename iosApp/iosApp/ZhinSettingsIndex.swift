// Zhinsound • SPDX-License-Identifier: AGPL-3.0-or-later
import Foundation

/// Mirrors the ordered Compose section keys without duplicating the settings themselves.
struct ZhinSettingsIndex {
    let prompt: String
    let cancel: String
    let clear: String
    private let nodes: [SettingsNode]
    private let search = DefaultSettingsSearch()

    init(_ catalog: String) {
        let rows = catalog.components(separatedBy: "\n").map { $0.components(separatedBy: "\t") }
        let labels = rows.first ?? []
        prompt = labels.first ?? ""
        cancel = labels.dropFirst().first ?? ""
        clear = labels.dropFirst(2).first ?? ""
        nodes = rows.dropFirst().prefix(30).map { fields in
            SettingsNode.item(id: UUID(), title: fields.first ?? "", tags: Array(fields.dropFirst()), searchable: true)
        }
    }

    var groups: [String] { nodes.map(\.title) }

    func mask(_ query: String) -> Int32 {
        let words = query.trimmingCharacters(in: .whitespacesAndNewlines)
        if words.isEmpty { return -1 }
        if let index = groups.firstIndex(of: words) { return 1 << index }
        let matches = Set(search.search(nodes: nodes, query: words).map(\.id))
        return nodes.enumerated().reduce(Int32(0)) { bits, element in
            matches.contains(element.element.id) ? bits | (1 << element.offset) : bits
        }
    }
}
