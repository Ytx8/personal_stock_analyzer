import { test, expect } from '../../fixtures/testFixtures';

test.describe('Watchlist & Stock Detail Terminal', () => {
  test('filters watchlist, opens stock chart, and switches candle/area modes', async ({
    appShell,
    marketsPage,
    stockDetailPage,
    setupMockApi,
  }) => {
    await setupMockApi();
    await appShell.goto();
    await appShell.navigateTo('Markets');

    await marketsPage.expectSymbolVisible('RELIANCE');
    await marketsPage.searchWatchlist('TCS');
    await marketsPage.expectSymbolVisible('TCS');
    await marketsPage.expectSymbolHidden('RELIANCE');

    await marketsPage.openRow('TCS');
    await stockDetailPage.expectLoaded('TCS');

    await stockDetailPage.switchChartMode('Area');
    await stockDetailPage.selectTimeframe('1Y');
    await stockDetailPage.switchChartMode('Candles');

    await stockDetailPage.goBack();
    await appShell.expectPageHeading('Markets');
  });

  test('does NOT flip Watched state when watchlist mutation fails (PR #3 regression)', async ({
    appShell,
    dashboardPage,
    stockDetailPage,
    setupMockApi,
  }) => {
    await setupMockApi({ failWatchlistMutations: true });
    await appShell.goto();
    await dashboardPage.expectLoaded();

    // Open RELIANCE (currently watched)
    await dashboardPage.openStockFromTopMarkets('RELIANCE');
    await stockDetailPage.expectLoaded('RELIANCE');
    await stockDetailPage.expectWatchedState(true);

    // Attempt to remove from watchlist while API fails with 500
    await stockDetailPage.toggleWatchlist();
    await appShell.expectToast(/Simulated watchlist delete failure|Could not remove RELIANCE/i);

    // State must remain Watched rather than flipping optimistically
    await stockDetailPage.expectWatchedState(true);
  });
});
