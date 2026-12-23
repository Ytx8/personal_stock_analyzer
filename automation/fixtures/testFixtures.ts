import { test as base, expect } from '@playwright/test';
import { AppShellPage } from '../pages/AppShellPage';
import { AiCopilotPage } from '../pages/AiCopilotPage';
import { BacktestPage } from '../pages/BacktestPage';
import { DashboardPage } from '../pages/DashboardPage';
import { MarketsPage } from '../pages/MarketsPage';
import { SettingsPage } from '../pages/SettingsPage';
import { SignalsPage } from '../pages/SignalsPage';
import { StockDetailPage } from '../pages/StockDetailPage';
import { installMockApi, type MockApiOptions } from './mockApi';

interface AppFixtures {
  appShell: AppShellPage;
  dashboardPage: DashboardPage;
  marketsPage: MarketsPage;
  stockDetailPage: StockDetailPage;
  signalsPage: SignalsPage;
  backtestPage: BacktestPage;
  aiCopilotPage: AiCopilotPage;
  settingsPage: SettingsPage;
  setupMockApi: (options?: MockApiOptions) => ReturnType<typeof installMockApi>;
}

export const test = base.extend<AppFixtures>({
  page: async ({ page }, use) => {
    const errors: string[] = [];
    page.on('pageerror', (err) => errors.push(`pageerror: ${err.message}`));
    page.on('console', (msg) => {
      if (msg.type() === 'error') {
        const text = msg.text();
        // Ignore intentionally simulated 4xx/5xx browser fetch logs during negative tests
        if (!text.includes('Failed to load resource: the server responded with a status of')) {
          errors.push(`console.error: ${text}`);
        }
      }
    });

    await use(page);
    expect(errors, `Unexpected browser runtime errors: ${errors.join('\n')}`).toEqual([]);
  },

  setupMockApi: async ({ page }, use) => {
    await use((options?: MockApiOptions) => installMockApi(page, options));
  },

  appShell: async ({ page }, use) => use(new AppShellPage(page)),
  dashboardPage: async ({ page }, use) => use(new DashboardPage(page)),
  marketsPage: async ({ page }, use) => use(new MarketsPage(page)),
  stockDetailPage: async ({ page }, use) => use(new StockDetailPage(page)),
  signalsPage: async ({ page }, use) => use(new SignalsPage(page)),
  backtestPage: async ({ page }, use) => use(new BacktestPage(page)),
  aiCopilotPage: async ({ page }, use) => use(new AiCopilotPage(page)),
  settingsPage: async ({ page }, use) => use(new SettingsPage(page)),
});

export { expect };
