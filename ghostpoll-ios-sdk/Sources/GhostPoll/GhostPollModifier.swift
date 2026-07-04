import SwiftUI

/// A SwiftUI view modifier that automatically shows a GhostPoll sheet when an
/// active, unseen poll is found.
///
/// Apply to your root view:
/// ```swift
/// ContentView().ghostPoll()
/// ```
struct GhostPollModifier: ViewModifier {
    @State private var activePoll: ActivePoll?

    func body(content: Content) -> some View {
        content
        .sheet(item: $activePoll) { poll in
            GhostPollSheetContent(poll: poll) {
                activePoll = nil
            }
            .presentationDetents([.medium, .large])
        }
        .task {
            activePoll = try? await GhostPoll.shared.fetchActivePoll()
        }
    }
}

// MARK: - Sheet wrapper

private struct GhostPollSheetContent: View {
    let poll: ActivePoll
    let onComplete: () -> Void

    var body: some View {
        GhostPollView(
            poll: poll,
            onDismiss: {
                Task {
                    await GhostPoll.shared.markAsSeen(pollId: poll.id)
                }
                onComplete()
            },
            onSubmit: { answers, otherText in
                Task {
                    try? await GhostPoll.shared.submit(
                        pollId: poll.id, answers: answers, otherText: otherText
                    )
                    onComplete()
                }
            }
        )
    }
}

// MARK: - View extension

public extension View {
    /// Automatically shows a GhostPoll dialog when an active, unseen poll is found.
    ///
    /// Place on your root view:
    /// ```swift
    /// ContentView().ghostPoll()
    /// ```
    func ghostPoll() -> some View {
        modifier(GhostPollModifier())
    }
}
