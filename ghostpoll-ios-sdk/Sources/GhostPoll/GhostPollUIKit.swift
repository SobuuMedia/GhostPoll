import UIKit
import SwiftUI

// MARK: - UIKit attach helper

/// UIKit helper for attaching GhostPoll to a `UIViewController`.
///
/// ```swift
/// // In viewDidLoad:
/// GhostPollUIKit.attach(to: self)
/// ```
///
/// The SDK checks for an active poll immediately on attach and again each time
/// the app returns to the foreground.
public final class GhostPollUIKit {

    // Keyed by ObjectIdentifier so multiple view controllers can each attach.
    private static var observers: [ObjectIdentifier: NSObjectProtocol] = [:]

    /// Attaches GhostPoll to a `UIViewController`. Shows a poll sheet immediately if
    /// an active poll is found, and re-checks each time the app becomes active.
    ///
    /// - Parameter viewController: The view controller from which to present the poll.
    public static func attach(to viewController: UIViewController) {
        // Check immediately
        presentIfNeeded(from: viewController)

        // Re-check on every app-foreground event
        let key = ObjectIdentifier(viewController)
        let observer = NotificationCenter.default.addObserver(
            forName: UIApplication.didBecomeActiveNotification,
            object: nil,
            queue: .main
        ) { [weak viewController] _ in
            guard let vc = viewController else {
                // View controller was deallocated — remove the observer
                if let obs = observers[key] {
                    NotificationCenter.default.removeObserver(obs)
                    observers.removeValue(forKey: key)
                }
                return
            }
            presentIfNeeded(from: vc)
        }
        observers[key] = observer
    }

    private static func presentIfNeeded(from viewController: UIViewController) {
        Task {
            guard let poll = try? await GhostPoll.shared.fetchActivePoll() else {
                return
            }
            await MainActor.run {
                // Don't stack sheets
                guard viewController.presentedViewController == nil else {
                    return
                }
                let pollVC = GhostPollViewController(poll: poll)
                viewController.present(pollVC, animated: true)
            }
        }
    }
}

// MARK: - GhostPollViewController

/// A `UIViewController` that presents the GhostPoll UI as a page sheet.
/// Created internally by `GhostPollUIKit.attach(to:)`.
final class GhostPollViewController: UIViewController {

    private let poll: ActivePoll

    init(poll: ActivePoll) {
        self.poll = poll
        super.init(nibName: nil, bundle: nil)
        modalPresentationStyle = .pageSheet
        if let sheet = sheetPresentationController {
            sheet.detents = [.medium(), .large()]
            sheet.prefersGrabberVisible = true
        }
    }

    required init?(coder: NSCoder) {
        fatalError("init(coder:) not supported")
    }

    override func viewDidLoad() {
        super.viewDidLoad()

        let pollView = GhostPollView(
            poll: poll,
            onDismiss: { [weak self] in
                guard let id = self?.poll.id else {
                    return
                }
                Task {
                    await GhostPoll.shared.markAsSeen(pollId: id)
                }
                self?.dismiss(animated: true)
            },
            onSubmit: { [weak self] answers, otherText in
                guard let id = self?.poll.id else {
                    return
                }
                Task {
                    try? await GhostPoll.shared.submit(
                        pollId: id, answers: answers, otherText: otherText
                    )
                    await MainActor.run {
                        self?.dismiss(animated: true)
                    }
                }
            }
        )

        let hosting = UIHostingController(rootView: pollView)
        addChild(hosting)
        view.addSubview(hosting.view)
        hosting.view.translatesAutoresizingMaskIntoConstraints = false
        NSLayoutConstraint.activate([
                                        hosting.view.topAnchor.constraint(equalTo: view.topAnchor),
                                        hosting.view.leadingAnchor.constraint(equalTo: view.leadingAnchor),
                                        hosting.view.trailingAnchor.constraint(equalTo: view.trailingAnchor),
                                        hosting.view.bottomAnchor.constraint(equalTo: view.bottomAnchor)
                                    ])
        hosting.didMove(toParent: self)
    }
}
