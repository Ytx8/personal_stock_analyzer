import { expect, type Page } from '@playwright/test';

export class StockDetailPage {
  constructor(private readonly page: Page) {}

  async expectLoaded(symbol: string) {
    await expect(this.page.locator('.topbar-title h1')).toContainText(symbol);
    await expect(this.page.getByText('Key Fundamentals')).toBeVisible();
    await expect(this.page.getByText('Technical Indicators')).toBeVisible();
  }

  watchToggleButton() {
    return this.page.getByRole('button', { name: /^Watch$|^Watched$/ });
  }

  async toggleWatchlist() {
    await this.watchToggleButton().click();
  }

  async expectWatchedState(watched: boolean) {
    await expect(this.watchToggleButton()).toHaveText(watched ? 'Watched' : 'Watch');
  }

  async switchChartMode(mode: 'Candles' | 'Area') {
    await this.page.getByRole('button', { name: mode, exact: true }).click();
  }

  async selectTimeframe(tf: '1D' | '1W' | '1M' | '1Y') {
    await this.page.getByRole('button', { name: tf, exact: true }).click();
  }

  async goBack() {
    await this.page.getByRole('button', { name: 'Back', exact: true }).click();
  }
}
