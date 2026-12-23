import { expect, type Page } from '@playwright/test';

export class SignalsPage {
  constructor(private readonly page: Page) {}

  async filterBy(status: 'ACTIVE' | 'EXECUTED' | 'REJECTED' | 'ALL') {
    await this.page.getByRole('button', { name: status, exact: true }).click();
  }

  async approveSignalFor(symbol: string) {
    const card = this.page.locator('.cyber-card').filter({ hasText: symbol }).first();
    await card.getByRole('button', { name: 'Approve & Execute' }).click();
  }

  async rejectSignalFor(symbol: string) {
    const card = this.page.locator('.cyber-card').filter({ hasText: symbol }).first();
    await card.getByRole('button', { name: 'Reject' }).click();
  }

  async expectEmptyState(status: string) {
    await expect(this.page.getByText(`No signals in status ${status}`)).toBeVisible();
  }
}
