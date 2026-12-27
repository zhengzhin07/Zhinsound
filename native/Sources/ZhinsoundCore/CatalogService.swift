import Foundation

public enum CatalogService: String, CaseIterable, Identifiable {
    case soundCloud, spotify, youTubeMusic

    public var id: Self { self }

    public var name: String {
        switch self {
        case .soundCloud: "SoundCloud"
        case .spotify: "Spotify"
        case .youTubeMusic: "YouTube Music"
        }
    }

    public func browseURL(query: String = "") -> URL? {
        let term = query.trimmingCharacters(in: .whitespacesAndNewlines)
        var url = URLComponents()
        url.scheme = "https"

        switch self {
        case .soundCloud:
            url.host = "soundcloud.com"
            if !term.isEmpty {
                url.path = "/search/sounds"
                url.queryItems = [URLQueryItem(name: "q", value: term)]
            }
        case .spotify:
            url.host = "open.spotify.com"
            if !term.isEmpty {
                let allowed = CharacterSet.urlPathAllowed.subtracting(CharacterSet(charactersIn: "/?#%"))
                guard let encoded = term.addingPercentEncoding(withAllowedCharacters: allowed) else { return nil }
                url.percentEncodedPath = "/search/" + encoded
            }
        case .youTubeMusic:
            url.host = "music.youtube.com"
            if !term.isEmpty {
                url.path = "/search"
                url.queryItems = [URLQueryItem(name: "q", value: term)]
            }
        }

        if let encodedQuery = url.percentEncodedQuery {
            url.percentEncodedQuery = encodedQuery.replacingOccurrences(of: "+", with: "%2B")
        }
        return url.url
    }

    public func trackURL(id: String) -> URL? {
        switch self {
        case .spotify:
            let prefix = "spotify:track:"
            let key = id.hasPrefix(prefix) ? String(id.dropFirst(prefix.count)) : id
            guard key.range(of: #"\A[A-Za-z0-9]{22}\z"#, options: .regularExpression) != nil else { return nil }
            return URL(string: "https://open.spotify.com/track/" + key)
        case .youTubeMusic:
            guard id.range(of: #"\A[A-Za-z0-9_-]{11}\z"#, options: .regularExpression) != nil else { return nil }
            return URL(string: "https://music.youtube.com/watch?v=" + id)
        case .soundCloud:
            return nil
        }
    }

    public static func publicSoundCloudURL(trackLink: String) -> URL? {
        let input = trackLink.trimmingCharacters(in: .whitespacesAndNewlines)
        guard let link = URLComponents(string: input),
              link.scheme?.lowercased() == "https",
              let host = link.host?.lowercased(),
              ["soundcloud.com", "www.soundcloud.com"].contains(host),
              link.user == nil, link.password == nil, link.port == nil else { return nil }

        let parts = link.path.split(separator: "/")
        guard parts.count == 2 || (parts.count == 3 && parts[1] == "sets"),
              parts.allSatisfy({ $0.range(of: #"^[A-Za-z0-9_-]{1,128}$"#, options: .regularExpression) != nil }) else {
            return nil
        }

        return URL(string: "https://soundcloud.com/" + parts.joined(separator: "/"))
    }

    public static func soundCloudPlayerURL(trackLink: String) -> URL? {
        guard let link = publicSoundCloudURL(trackLink: trackLink) else { return nil }

        var widget = URLComponents()
        widget.scheme = "https"
        widget.host = "w.soundcloud.com"
        widget.path = "/player/"
        widget.queryItems = [
            URLQueryItem(name: "url", value: link.absoluteString),
            URLQueryItem(name: "auto_play", value: "false")
        ]
        return widget.url
    }
}
