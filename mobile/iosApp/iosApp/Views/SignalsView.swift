import SwiftUI

struct SignalsView: View {
    @ObservedObject var viewModel: SignalsViewModel
    let refreshGeneration: Int
    let onSelectStock: (String) -> Void

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 14) {
                HStack {
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 6) {
                            ForEach(viewModel.filters, id: \.self) { f in
                                Button {
                                    viewModel.statusFilter = f
                                } label: {
                                    Text(f)
                                        .font(.system(size: 11, weight: .bold))
                                        .foregroundColor(viewModel.statusFilter == f ? CyberColors.neonTeal : CyberColors.textMuted)
                                        .padding(.horizontal, 10)
                                        .padding(.vertical, 6)
                                        .background(viewModel.statusFilter == f ? CyberColors.neonTeal.opacity(0.16) : CyberColors.elevated)
                                        .cornerRadius(8)
                                }
                            }
                        }
                    }

                    Spacer()

                    Button {
                        Task { await viewModel.triggerScan() }
                    } label: {
                        HStack(spacing: 5) {
                            Image(systemName: "arrow.clockwise")
                            Text(viewModel.isScanning ? "Scanning" : "Scan")
                        }
                        .font(.system(size: 12, weight: .bold))
                        .foregroundColor(.black)
                        .padding(.horizontal, 12)
                        .padding(.vertical, 7)
                        .background(CyberColors.neonTeal)
                        .cornerRadius(8)
                    }
                    .disabled(viewModel.isScanning)
                }
                .cyberCard(padding: 12)

                if viewModel.filteredSignals.isEmpty {
                    Text("No signals in status \(viewModel.statusFilter). Tap Scan to evaluate the 35+ NSE universe.")
                        .font(.caption)
                        .foregroundColor(CyberColors.textSecondary)
                        .frame(maxWidth: .infinity)
                        .cyberCard(padding: 28)
                } else {
                    ForEach(viewModel.filteredSignals) { sig in
                        SignalItemCard(
                            signal: sig,
                            onOpenStock: { onSelectStock(sig.symbol) },
                            onApprove: { Task { await viewModel.actOnSignal(id: sig.id, action: "APPROVE") } },
                            onReject: { Task { await viewModel.actOnSignal(id: sig.id, action: "REJECT") } }
                        )
                    }
                }
            }
            .padding(16)
        }
        .refreshable {
            await viewModel.loadSignals()
        }
        .background(CyberColors.background.ignoresSafeArea())
        .navigationTitle("AI Signals")
        .navigationBarTitleDisplayMode(.inline)
        .task(id: refreshGeneration) {
            await viewModel.loadSignals()
        }
    }
}
