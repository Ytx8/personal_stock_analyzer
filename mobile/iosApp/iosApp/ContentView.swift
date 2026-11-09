import SwiftUI

struct ContentView: View {
    @State private var totalEquity: Double = 100000.00
    @State private var cashBalance: Double = 100000.00
    @State private var killSwitchActive: Bool = false
    
    var body: some View {
        NavigationView {
            ZStack {
                Color(red: 0.06, green: 0.08, blue: 0.11)
                    .edgesIgnoringSafeArea(.all)
                
                ScrollView {
                    VStack(alignment: .leading, spacing: 16) {
                        // Emergency Kill Switch
                        HStack {
                            VStack(alignment: .leading) {
                                Text("Emergency Kill Switch")
                                    .font(.headline)
                                    .foregroundColor(.white)
                                Text(killSwitchActive ? "HALTED: Trades blocked" : "ACTIVE: Controls nominal")
                                    .font(.caption)
                                    .foregroundColor(killSwitchActive ? .red : .green)
                            }
                            Spacer()
                            Toggle("", isOn: $killSwitchActive)
                                .labelsHidden()
                        }
                        .padding()
                        .background(Color(red: 0.10, green: 0.12, blue: 0.17))
                        .cornerRadius(12)
                        
                        // Valuation Card
                        VStack(alignment: .leading, spacing: 8) {
                            Text("TOTAL PORTFOLIO EQUITY")
                                .font(.caption)
                                .fontWeight(.semibold)
                                .foregroundColor(.gray)
                            
                            Text(String(format: "₹%.2f", totalEquity))
                                .font(.system(size: 28, weight: .bold))
                                .foregroundColor(.white)
                            
                            Divider().background(Color.gray.opacity(0.3))
                            
                            HStack {
                                VStack(alignment: .leading) {
                                    Text("Cash Balance").font(.caption).foregroundColor(.gray)
                                    Text(String(format: "₹%.2f", cashBalance))
                                        .font(.subheadline)
                                        .fontWeight(.semibold)
                                        .foregroundColor(.white)
                                }
                                Spacer()
                                VStack(alignment: .trailing) {
                                    Text("Today's P&L").font(.caption).foregroundColor(.gray)
                                    Text("+₹0.00")
                                        .font(.subheadline)
                                        .fontWeight(.semibold)
                                        .foregroundColor(.green)
                                }
                            }
                        }
                        .padding()
                        .background(Color(red: 0.10, green: 0.12, blue: 0.17))
                        .cornerRadius(12)
                        
                        // Active Signals Title
                        HStack {
                            Text("AI TRADING SIGNALS")
                                .font(.caption)
                                .fontWeight(.bold)
                                .foregroundColor(.gray)
                            Spacer()
                            Text("Human Approval Required")
                                .font(.caption2)
                                .foregroundColor(.orange)
                        }
                        
                        // Sample Signal Card
                        VStack(alignment: .leading, spacing: 12) {
                            HStack {
                                Text("RELIANCE")
                                    .font(.headline)
                                    .fontWeight(.bold)
                                    .foregroundColor(.white)
                                Text("SWING")
                                    .font(.caption2)
                                    .fontWeight(.bold)
                                    .padding(.horizontal, 6)
                                    .padding(.vertical, 2)
                                    .background(Color.blue.opacity(0.2))
                                    .foregroundColor(.blue)
                                    .cornerRadius(4)
                                Spacer()
                                Text("R:R 1:2.4")
                                    .font(.caption)
                                    .fontWeight(.bold)
                                    .foregroundColor(.green)
                            }
                            
                            HStack {
                                VStack(alignment: .leading) {
                                    Text("Entry").font(.caption2).foregroundColor(.gray)
                                    Text("₹1,285.00").font(.caption).fontWeight(.bold).foregroundColor(.white)
                                }
                                Spacer()
                                VStack(alignment: .center) {
                                    Text("Stop Loss").font(.caption2).foregroundColor(.gray)
                                    Text("₹1,260.00").font(.caption).fontWeight(.bold).foregroundColor(.red)
                                }
                                Spacer()
                                VStack(alignment: .trailing) {
                                    Text("Target").font(.caption2).foregroundColor(.gray)
                                    Text("₹1,345.00").font(.caption).fontWeight(.bold).foregroundColor(.green)
                                }
                            }
                            
                            Text("Bullish momentum breakout above 20 EMA on 1.8x volume with RSI bouncing from 52.")
                                .font(.caption)
                                .foregroundColor(.gray)
                            
                            HStack(spacing: 12) {
                                Button(action: {}) {
                                    Text("Reject")
                                        .font(.caption)
                                        .fontWeight(.semibold)
                                        .frame(maxWidth: .infinity)
                                        .padding(.vertical, 8)
                                        .background(Color.clear)
                                        .overlay(RoundedRectangle(cornerRadius: 8).stroke(Color.gray, lineWidth: 1))
                                        .foregroundColor(.gray)
                                }
                                
                                Button(action: {}) {
                                    Text("Approve & Execute")
                                        .font(.caption)
                                        .fontWeight(.bold)
                                        .frame(maxWidth: .infinity)
                                        .padding(.vertical, 8)
                                        .background(Color.green)
                                        .foregroundColor(.white)
                                        .cornerRadius(8)
                                }
                            }
                        }
                        .padding()
                        .background(Color(red: 0.10, green: 0.12, blue: 0.17))
                        .cornerRadius(12)
                    }
                    .padding()
                }
            }
            .navigationTitle("Stock Assistant")
            .navigationBarTitleDisplayMode(.inline)
        }
    }
}
