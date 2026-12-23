import { expect, type Page } from '@playwright/test';

export class DashboardPage {
  constructor(private readonly page: Page) {}

  async expectLoaded(timeout = 15_000) {
    await expect(
      this.page.getByText('Total Portfolio', { exact: false }).first()
    ).toBeVisible({ timeout });
    await expect(this.page.getByText('Portfolio Performance')).toBeVisible({ timeout });
    await expect(this.page.getByText('Asset Allocation')).toBeVisible({ timeout });
    await expect(this.page.getByText('Market Sentiment')).toBeVisible({ timeout });
  }

  async expectWarmupVisible() {
    await expect(
      this.page.getByRole('heading', {
        name: /Initializing Trading Terminal|Waking Cloud Market|Warming Up Quant Scanner/i,
      })
    ).toBeVisible();
  }

  async toggleKillSwitch() {
    const killBtn = this.page.getByRole('button', {
      name: /Activate Kill Switch|Resume Trading/i,
    });
    await killBtn.click();
  }

  async expectKillSwitchHalted() {
    await expect(
      this.page.getByText('HALTED: Deterministic Risk Engine has blocked all order executions.')
    ).toBeVisible();
  }

  async selectPortfolioTimeframe(tf: '1H' | '1D' | '1W' | '1M' | '3M' | '1Y') {
    const chartCard = this.page
      .locator('.cyber-card')
      .filter({ hasText: 'Portfolio Performance' });
    await chartCard.getByRole('button', { name: tf, exact: true }).click();
  }

  async openStockFromTopMarkets(symbol: string) {
    const topMarketsCard = this.page.locator('.cyber-card').filter({ hasText: 'Top Markets' });
    await topMarketsCard.getByText(symbol, { exact: true }).first().click();
  }
}
