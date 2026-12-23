import { expect, type Page } from '@playwright/test';

export class BacktestPage {
  constructor(private readonly page: Page) {}

  async selectEquity(symbol: string) {
    await this.page.getByRole('button', { name: symbol, exact: true }).click();
  }

  async selectStrategy(strategy: 'SWING' | 'LONG_TERM' | 'INTRADAY') {
    await this.page.getByRole('button', { name: strategy, exact: true }).click();
  }

  async selectCapitalTier(label: '₹50,000' | '₹1 Lakh' | '₹2.5 Lakh' | '₹5 Lakh' | '₹10 Lakh') {
    await this.page.getByRole('button', { name: label, exact: true }).click();
  }

  async runSimulation() {
    await this.page.getByRole('button', { name: /Run .* Backtest on/ }).click();
  }

  async expectReportVisible(symbol: string, strategy: string) {
    await expect(
      this.page.getByText(`FINAL SIMULATED EQUITY · ${symbol} (${strategy})`)
    ).toBeVisible();
    await expect(this.page.getByText(/Executed Trades Ledger/i)).toBeVisible();
  }
}
