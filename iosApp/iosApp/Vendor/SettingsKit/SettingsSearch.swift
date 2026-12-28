// SettingsKit • MIT • https://github.com/aeastr/SettingsKit/blob/924464a44436695a87fdabe7d7e8f0c219736156/Sources/SettingsKit/Search/SettingsSearch.swift
// Copyright and terms in NOTICE.txt
import Foundation

// MARK: - Protocol

/// A type that defines how settings search behaves.
public protocol SettingsSearch {
    /// Searches through settings nodes and returns matching results.
    /// - Parameters:
    ///   - nodes: The settings tree to search through
    ///   - query: The search query string
    /// - Returns: Array of search results, sorted by relevance
    func search(nodes: [SettingsNode], query: String) -> [SettingsSearchResult]
}
