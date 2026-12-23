import SwiftUI

struct SettingsView: View {
    @StateObject private var viewModel: SettingsViewModel

    init(
        service: StockServiceProtocol,
        onToast: @escaping (String) -> Void,
        onMutated: @escaping () -> Void
    ) {
        _viewModel = StateObject(
            wrappedValue: SettingsViewModel(
                service: service,
                onToast: onToast,
                onMutated: onMutated
            )
        )
    }

    var body: some View {
        ScrollView {
            VStack(spacing: 16) {
                connectionCard
                riskGuardrailsCard
            }
            .padding(16)
        }
        .background(CyberColors.background.ignoresSafeArea())
        .navigationTitle("Settings")
        .navigationBarTitleDisplayMode(.inline)
        .task {
            await viewModel.loadCurrentSettings()
        }
    }

    private var connectionCard: some View {
        VStack(alignment: .leading, spacing: 12) {
            SectionHeaderLabel(text: "Cloud Backend Connection")

            Text("Backend Base URL")
                .font(.caption)
                .foregroundColor(CyberColors.textSecondary)
            TextField(ApiClient.defaultRenderURL, text: $viewModel.backendUrl)
                .foregroundColor(.white)
                .autocorrectionDisabled()
                .textInputAutocapitalization(.never)
                .padding(10)
                .background(CyberColors.elevated)
                .cornerRadius(10)
                .overlay(RoundedRectangle(cornerRadius: 10).stroke(CyberColors.border, lineWidth: 1))

            Text("Optional API Key (Saved in iOS Keychain)")
                .font(.caption)
                .foregroundColor(CyberColors.textSecondary)
            SecureField("Leave blank if not enabled on backend", text: $viewModel.apiKey)
                .foregroundColor(.white)
                .padding(10)
                .background(CyberColors.elevated)
                .cornerRadius(10)
                .overlay(RoundedRectangle(cornerRadius: 10).stroke(CyberColors.border, lineWidth: 1))

            HStack(spacing: 10) {
                Button {
                    Task { await viewModel.saveConnection() }
                } label: {
                    Text("Save & Reconnect")
                        .font(.system(size: 13, weight: .bold))
                        .foregroundColor(.black)
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 10)
                        .background(CyberColors.neonTeal)
                        .cornerRadius(10)
                }

                Button {
                    Task { await viewModel.resetToRenderDefault() }
                } label: {
                    Text("Use Render")
                        .font(.system(size: 13, weight: .semibold))
                        .foregroundColor(.white)
                        .padding(.horizontal, 14)
                        .padding(.vertical, 10)
                        .background(CyberColors.elevated)
                        .cornerRadius(10)
                        .overlay(RoundedRectangle(cornerRadius: 10).stroke(CyberColors.border, lineWidth: 1))
                }
            }
        }
        .cyberCard()
    }

    private var riskGuardrailsCard: some View {
        VStack(alignment: .leading, spacing: 12) {
            SectionHeaderLabel(text: "Portfolio Capital & Risk Guardrails")

            if let err = viewModel.validationError {
                HStack(spacing: 8) {
                    Image(systemName: "exclamationmark.circle.fill")
                    Text(err).font(.caption.bold())
                }
                .foregroundColor(CyberColors.neonRed)
                .padding(10)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(CyberColors.neonRed.opacity(0.14))
                .cornerRadius(10)
                .overlay(RoundedRectangle(cornerRadius: 10).stroke(CyberColors.neonRed.opacity(0.45), lineWidth: 1))
            }

            HStack(alignment: .bottom, spacing: 10) {
                VStack(alignment: .leading, spacing: 4) {
                    Text("Paper Capital (₹ INR)")
                        .font(.caption)
                        .foregroundColor(CyberColors.textSecondary)
                    TextField("100000", text: $viewModel.capitalInput)
                        .keyboardType(.decimalPad)
                        .foregroundColor(.white)
                        .font(.system(size: 14, design: .monospaced))
                        .padding(10)
                        .background(CyberColors.elevated)
                        .cornerRadius(10)
                        .overlay(RoundedRectangle(cornerRadius: 10).stroke(CyberColors.border, lineWidth: 1))
                }

                Button {
                    Task { await viewModel.saveCapitalOnly() }
                } label: {
                    Text("Update")
                        .font(.system(size: 13, weight: .bold))
                        .foregroundColor(.black)
                        .padding(.horizontal, 16)
                        .padding(.vertical, 11)
                        .background(CyberColors.neonTeal)
                        .cornerRadius(10)
                }
                .disabled(viewModel.isSaving)
            }

            LazyVGrid(columns: [GridItem(.flexible()), GridItem(.flexible())], spacing: 10) {
                labeledNumberField("Max Risk / Trade (0.1–25%)", text: $viewModel.maxRiskPct, decimal: true)
                labeledNumberField("Max Allocation (1–100%)", text: $viewModel.maxAllocPct, decimal: false)
                labeledNumberField("Min R:R Ratio (1.0–20)", text: $viewModel.minRR, decimal: true)
                labeledNumberField("Max Positions (1–50)", text: $viewModel.maxPositions, decimal: false)
            }

            Button {
                Task { await viewModel.saveGuardrails() }
            } label: {
                Text(viewModel.isSaving ? "Saving..." : "Save Risk Guardrails")
                    .font(.system(size: 13, weight: .bold))
                    .foregroundColor(.white)
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 10)
                    .background(CyberColors.elevated)
                    .cornerRadius(10)
                    .overlay(RoundedRectangle(cornerRadius: 10).stroke(CyberColors.neonCyan.opacity(0.45), lineWidth: 1))
            }
            .disabled(viewModel.isSaving || viewModel.loadedRiskSettings == nil)
        }
        .cyberCard()
    }

    private func labeledNumberField(_ title: String, text: Binding<String>, decimal: Bool) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(title)
                .font(.system(size: 10))
                .foregroundColor(CyberColors.textSecondary)
                .lineLimit(1)
            TextField("", text: text)
                .keyboardType(decimal ? .decimalPad : .numberPad)
                .foregroundColor(.white)
                .font(.system(size: 14, design: .monospaced))
                .padding(10)
                .background(CyberColors.elevated)
                .cornerRadius(10)
                .overlay(RoundedRectangle(cornerRadius: 10).stroke(CyberColors.border, lineWidth: 1))
        }
    }
}
