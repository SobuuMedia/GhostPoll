import SwiftUI

/// The poll dialog content view — shared by the SwiftUI modifier and the UIKit helper.
///
/// Renders the question, selectable options (checkboxes or radio buttons depending on
/// `poll.multipleChoice`), and Cancel / Done buttons.
struct GhostPollView: View {
    let poll: ActivePoll
    let onDismiss: () -> Void
    let onSubmit: ([String], String?) -> Void

    @State private var selected: Set<String> = []
    // Free-text ("Other") write-in state, only used when poll.allowOther.
    @State private var otherSelected: Bool = false
    @State private var otherText: String = ""

    private var trimmedOther: String {
        otherText.trimmingCharacters(in: .whitespacesAndNewlines)
    }

    private var hasWriteIn: Bool {
        poll.allowOther && otherSelected && !trimmedOther.isEmpty
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            Text(poll.question)
                .font(.headline)
                .padding(.bottom, 16)

            ForEach(poll.options, id: \.self) { option in
                Button(action: { toggle(option) }) {
                    HStack(spacing: 12) {
                        Image(systemName: selectionIcon(for: option))
                            .foregroundStyle(
                                selected.contains(option) ? Color.accentColor : Color.secondary
                            )
                        Text(option)
                            .foregroundStyle(Color.primary)
                        Spacer()
                    }
                    .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .padding(.vertical, 8)
            }

            if poll.allowOther {
                Button(action: toggleOther) {
                    HStack(spacing: 12) {
                        Image(systemName: otherIcon())
                            .foregroundStyle(otherSelected ? Color.accentColor : Color.secondary)
                        Text("Other")
                            .foregroundStyle(Color.primary)
                        Spacer()
                    }
                    .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .padding(.vertical, 8)

                if otherSelected {
                    TextField("Type your answer", text: $otherText)
                        .textFieldStyle(.roundedBorder)
                        .padding(.leading, 28)
                }
            }

            Divider()
                .padding(.vertical, 16)

            HStack {
                Button("Cancel", action: onDismiss)
                    .buttonStyle(.bordered)
                Spacer()
                Button("Done") {
                    onSubmit(Array(selected), hasWriteIn ? trimmedOther : nil)
                }
                .buttonStyle(.borderedProminent)
                .disabled(selected.isEmpty && !hasWriteIn)
            }
        }
        .padding(24)
    }

    private func toggle(_ option: String) {
        if poll.multipleChoice {
            if selected.contains(option) {
                selected.remove(option)
            } else {
                selected.insert(option)
            }
        } else {
            selected = [option]
            otherSelected = false
        }
    }

    private func toggleOther() {
        if poll.multipleChoice {
            otherSelected.toggle()
        } else {
            otherSelected = true
            selected = []
        }
    }

    private func otherIcon() -> String {
        poll.multipleChoice
            ? (otherSelected ? "checkmark.square.fill" : "square")
            : (otherSelected ? "circle.fill" : "circle")
    }

    private func selectionIcon(for option: String) -> String {
        let on = selected.contains(option)
        return poll.multipleChoice
            ? (on ? "checkmark.square.fill" : "square")
            : (on ? "circle.fill" : "circle")
    }
}
