import { expect, type Page } from '@playwright/test';

export type NavTabLabel =
  | 'Dashboard'
  | 'Markets'
  | 'AI Signals'
  | 'Backtest'
  | 'AI Copilot'
  | 'Settings';

export class AppShellPage {
  constructor(private readonly page: Page) {}

  async goto() {
    await this.page.goto('/');
  }

  async navigateTo(tab: NavTabLabel) {
    const sidebar = this.page.locator('aside.sidebar');
    if (await sidebar.isVisible()) {
      await sidebar.getByRole('button', { name: tab }).click();
    } else {
      await this.page.locator('nav.mobile-nav-bar').getByRole('button', { name: tab }).click();
    }
  }

  async expectPageHeading(title: string | RegExp) {
    await expect(this.page.locator('.topbar-title h1')).toContainText(title);
  }

  async expectToast(message: string | RegExp) {
    await expect(
      this.page.locator('main .cyber-card').filter({ hasText: message }).first()
    ).toBeVisible();
  }

  async clickScanMarket() {
    await this.page.locator('header.topbar').getByRole('button', { name: 'Scan Market' }).click();
  }

  async clickRefresh() {
    await this.page.locator('header.topbar').getByRole('button', { name: 'Refresh' }).click();
  }
}
