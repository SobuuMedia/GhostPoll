import Foundation

// MARK: - Internal server models

private struct ServerPoll: Decodable {
    let id: String
    let translations: [ServerTranslation]
    let status: String
    let multipleChoice: Bool
    let allowOther: Bool

    enum CodingKeys: String, CodingKey {
        case id, translations, status, multipleChoice, allowOther
    }

    init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: CodingKeys.self)
        id = try c.decode(String.self, forKey: .id)
        translations = try c.decode([ServerTranslation].self, forKey: .translations)
        status = try c.decode(String.self, forKey: .status)
        // Default when the server omits the field (older/self-hosted backends).
        multipleChoice = try c.decodeIfPresent(Bool.self, forKey: .multipleChoice) ?? true
        allowOther = try c.decodeIfPresent(Bool.self, forKey: .allowOther) ?? false
    }
}

private struct ServerTranslation: Decodable {
    let language: String
    let question: String
    let options: [String]
}

private struct SubmitRequest: Encodable {
    let pollId: String
    let answer: String
    let language: String
    let isFreeText: Bool
}

// MARK: - Error type

public enum GhostPollError: Error {
    case notInitialized
    case submitFailed(statusCode: Int)
    /// The server rejected the request because the API key is missing or invalid.
    /// Check your key in GhostPoll Settings → API Keys and pass it via
    /// `GhostPoll.shared.initialize(apiKey:)`.
    case unauthorized
}

// MARK: - SDK

/// The main GhostPoll SDK actor. All interactions go through `GhostPoll.shared`.
///
/// ## Quick start
///
/// **SwiftUI:**
/// ```swift
/// // Init once (e.g. App.init or scene delegate)
/// await GhostPoll.shared.initialize(serverUrl: "https://your.server")
///
/// // Magic mode — wrap your root view
/// ContentView().ghostPoll()
/// ```
///
/// **UIKit:**
/// ```swift
/// await GhostPoll.shared.initialize(serverUrl: "https://your.server")
/// GhostPollUIKit.attach(to: self) // in viewDidLoad
/// ```
///
/// **Custom UI (headless):**
/// ```swift
/// let poll = await GhostPoll.shared.fetchActivePoll()
/// // render poll.question, poll.options, poll.multipleChoice yourself
/// try await GhostPoll.shared.submit(pollId: poll.id, answers: ["Yes"])
/// ```
public actor GhostPoll {

    public static let shared = GhostPoll()

    private var serverUrl: String = ""
    private var language: String = "en"
    private var apiKey: String? = nil
    internal let seenPolls = SeenPollsStore()

    private static let supportedLanguages: Set<String> = [
        "en", "es", "fr", "de", "pt", "it", "zh", "ja", "ko", "ar"
    ]

    private init() {
    }

    // MARK: - Public API

    /// Initializes the SDK. Call this once before using any other SDK function.
    ///
    /// - Parameters:
    ///   - serverUrl: Base URL of your GhostPoll server (no trailing slash).
    ///   - apiKey: SDK API key from your GhostPoll dashboard (Settings → API Keys).
    ///             Required in cloud/SaaS mode; pass `nil` for self-hosted servers.
    ///   - language: Optional IETF language tag (e.g. `"en"`, `"es"`).
    ///               Auto-detected from device locale when `nil`.
    public func initialize(serverUrl: String, apiKey: String? = nil, language: String? = nil) {
        self.serverUrl = serverUrl.hasSuffix("/")
            ? String(serverUrl.dropLast())
            : serverUrl
        let trimmedKey = apiKey?.trimmingCharacters(in: .whitespaces)
        self.apiKey = (trimmedKey?.isEmpty == false) ? trimmedKey : nil
        if let lang = language?.lowercased(), Self.supportedLanguages.contains(lang) {
            self.language = lang
        } else {
            self.language = Self.detectLanguage()
        }
    }

    /// Returns the first active poll the user has not yet seen, or `nil` if there
    /// is no active unseen poll or a network error occurs.
    ///
    /// Network errors are suppressed — the poll dialog is best-effort and should
    /// never crash the host app.
    ///
    /// - Throws: `GhostPollError.unauthorized` if the server rejects the API key.
    public func fetchActivePoll() async throws -> ActivePoll? {
        guard !serverUrl.isEmpty else {
            return nil
        }
        do {
            let polls = try await fetchServerPolls()
            return polls
            .filter {
                $0.status == "active" && !seenPolls.hasSeen($0.id)
            }
            .compactMap {
                toActivePoll($0)
            }
            .first
        } catch GhostPollError.unauthorized {
            throw GhostPollError.unauthorized
        } catch {
            return nil
        }
    }

    /// Submits the user's selected answers for [pollId] and marks the poll as seen.
    ///
    /// For single-choice polls `answers` contains one item; for multiple-choice,
    /// pass all selected options. The server records one response per answer.
    ///
    /// When the poll allows a write-in ("Other") answer, pass the typed text via
    /// `otherText`; it is submitted as an additional free-text response. A `nil` or
    /// blank `otherText` is ignored. Do not include the "Other" label itself in
    /// `answers` — only the fixed options the user selected.
    public func submit(pollId: String, answers: [String], otherText: String? = nil) async throws {
        guard !serverUrl.isEmpty else {
            throw GhostPollError.notInitialized
        }
        for answer in answers {
            try await submitAnswer(pollId: pollId, answer: answer)
        }
        if let writeIn = otherText?.trimmingCharacters(in: .whitespacesAndNewlines),
           !writeIn.isEmpty {
            try await submitAnswer(pollId: pollId, answer: writeIn, isFreeText: true)
        }
        seenPolls.markAsSeen(pollId)
    }

    /// Marks a poll as seen without submitting an answer (e.g. when the user dismisses).
    public func markAsSeen(pollId: String) {
        seenPolls.markAsSeen(pollId)
    }

    // MARK: - Private

    private func fetchServerPolls() async throws -> [ServerPoll] {
        guard let url = URL(string: "\(serverUrl)/polls?lang=\(language)") else {
            throw GhostPollError.notInitialized
        }
        var request = URLRequest(url: url)
        if let key = apiKey {
            request.setValue(key, forHTTPHeaderField: "X-GhostPoll-Key")
        }
        let (data, response) = try await URLSession.shared.data(for: request)
        if let http = response as? HTTPURLResponse, http.statusCode == 401 {
            throw GhostPollError.unauthorized
        }
        return try JSONDecoder().decode([ServerPoll].self, from: data)
    }

    private func submitAnswer(pollId: String, answer: String, isFreeText: Bool = false) async throws {
        guard let url = URL(string: "\(serverUrl)/polls/\(pollId)/responses") else {
            return
        }
        var request = URLRequest(url: url)
        request.httpMethod = "POST"
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        if let key = apiKey {
            request.setValue(key, forHTTPHeaderField: "X-GhostPoll-Key")
        }
        request.httpBody = try JSONEncoder().encode(
            SubmitRequest(pollId: pollId, answer: answer, language: language, isFreeText: isFreeText)
        )
        let (_, response) = try await URLSession.shared.data(for: request)
        if let http = response as? HTTPURLResponse {
            if http.statusCode == 401 {
                throw GhostPollError.unauthorized
            }
            if http.statusCode != 200 {
                throw GhostPollError.submitFailed(statusCode: http.statusCode)
            }
        }
    }

    private func toActivePoll(_ serverPoll: ServerPoll) -> ActivePoll? {
        let translation = serverPoll.translations.first {
            $0.language == language
        }
            ?? serverPoll.translations.first {
            $0.language == "en"
        }
            ?? serverPoll.translations.first
        guard let t = translation else {
            return nil
        }
        return ActivePoll(
            id: serverPoll.id,
            question: t.question,
            options: t.options,
            multipleChoice: serverPoll.multipleChoice,
            allowOther: serverPoll.allowOther
        )
    }

    private static func detectLanguage() -> String {
        let lang = Locale.current.languageCode?.lowercased() ?? "en"
        return supportedLanguages.contains(lang) ? lang : "en"
    }
}
