import Foundation

/// A simplified poll model exposed to SDK consumers.
/// Contains only the data needed to render and submit a poll.
public struct ActivePoll: Identifiable, Sendable {
    /// Unique poll identifier — pass this to ``GhostPoll/submit(pollId:answers:)``.
    public let id: String
    /// The poll question in the user's language.
    public let question: String
    /// The available answer options.
    public let options: [String]
    /// When `true` the user may select multiple options; when `false` only one.
    public let multipleChoice: Bool
}
