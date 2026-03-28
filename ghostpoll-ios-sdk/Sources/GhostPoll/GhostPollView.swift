import SwiftUI

/// The poll dialog content view — shared by the SwiftUI modifier and the UIKit helper.
///
/// Renders the question, selectable options (checkboxes or radio buttons depending on
/// `poll.multipleChoice`), and Cancel / Done buttons.
struct GhostPollView: View {
    let poll: ActivePoll
    let onDismiss: () -> Void
    let onSubmit: ([String]) -> Void

    @State private var selected: Set<String> = []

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

            Divider()
                .padding(.vertical, 16)

            HStack {
                Button("Cancel", action: onDismiss)
                    .buttonStyle(.bordered)
                Spacer()
                Button("Done") {
                    onSubmit(Array(selected))
                }
                .buttonStyle(.borderedProminent)
                .disabled(selected.isEmpty)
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
        }
    }

    private func selectionIcon(for option: String) -> String {
        let on = selected.contains(option)
        return poll.multipleChoice
            ? (on ? "checkmark.square.fill" : "square")
            : (on ? "circle.fill" : "circle")
    }
}
