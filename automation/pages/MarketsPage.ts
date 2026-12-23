import { expect, type Page } from '@playwright/test';

export class MarketsPage {
  constructor(private readonly page: Page) {}

  async searchWatchlist(query: string) {
    await this.page
      .getByPlaceholder('Filter watchlist by symbol, company, or sector...')
      .fill(query);
  }

  async inspectSymbol(symbol: string) {
    await this.page.getByPlaceholder('Analyze any NSE symbol...').fill(symbol);
    await this.page.getByRole('button', { name: 'Inspect', exact: true }).click();
  }

  async quickAddSymbol(symbol: string) {
    await this.page.getByRole('button', { name: symbol, exact: true }).click();
  }

  async removeSymbol(symbol: string) {
    await this.page.getByTitle(`Remove ${symbol}`).click();
  }

  async openRow(symbol: string) {
    await this.page.locator('tbody tr').filter({ hasText: symbol }).first().click();
  }

  async expectSymbolVisible(symbol: string) {
    await expect(this.page.locator('tbody tr').filter({ hasText: symbol })).toBeVisible();
  }

  async expectSymbolHidden(symbol: string) {
    await expect(this.page.locator('tbody tr').filter({ hasText: symbol })).toHaveCount(0);
  }
}
