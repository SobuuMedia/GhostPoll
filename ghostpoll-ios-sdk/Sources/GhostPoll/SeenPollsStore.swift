import Foundation

/// Tracks which polls the current user has already seen.
/// Uses UserDefaults for persistence across app launches.
final class SeenPollsStore: @unchecked Sendable {
    private let defaults = UserDefaults.standard
    private let keyPrefix = "ghostpoll_seen_"

    func hasSeen(_ pollId: String) -> Bool {
        defaults.bool(forKey: keyPrefix + pollId)
    }

    func markAsSeen(_ pollId: String) {
        defaults.set(true, forKey: keyPrefix + pollId)
    }
}
