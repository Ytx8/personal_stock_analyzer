import { test, expect } from '../../fixtures/testFixtures';

test.describe('Dashboard & Navigation', () => {
  test('renders KPI cards, market indices, charts, and toggles Emergency Kill Switch', async ({
    page,
    appShell,
    dashboardPage,
    setupMockApi,
  }) => {
    await setupMockApi();
    await appShell.goto();
    await dashboardPage.expectLoaded();

    await expect(page.getByText('NIFTY 50')).toBeVisible();
    await expect(page.getByText('NIFTY BANK')).toBeVisible();
    await expect(page.getByText('SENSEX')).toBeVisible();

    // Switch portfolio performance chart timeframe
    await dashboardPage.selectPortfolioTimeframe('1Y');
    await expect(page.getByText('Jan')).toBeVisible();

    // Activate Emergency Kill Switch
    await dashboardPage.toggleKillSwitch();
    await dashboardPage.expectKillSwitchHalted();
    await expect(page.getByRole('button', { name: 'Resume Trading' })).toBeVisible();

    // Resume trading
    await dashboardPage.toggleKillSwitch();
    await expect(page.getByRole('button', { name: 'Activate Kill Switch' })).toBeVisible();
  });

  test('navigates across all primary tabs cleanly', async ({ appShell, setupMockApi }) => {
    await setupMockApi();
    await appShell.goto();

    await appShell.navigateTo('Markets');
    await appShell.expectPageHeading('Markets');

    await appShell.navigateTo('AI Signals');
    await appShell.expectPageHeading('AI Signals');

    await appShell.navigateTo('Backtest');
    await appShell.expectPageHeading('Backtest');

    await appShell.navigateTo('AI Copilot');
    await appShell.expectPageHeading('AI Copilot');

    await appShell.navigateTo('Dashboard');
    await appShell.expectPageHeading('Dashboard');
  });
});
