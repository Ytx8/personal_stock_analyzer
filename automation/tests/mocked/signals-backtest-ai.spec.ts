import { test, expect } from '../../fixtures/testFixtures';

test.describe('Signals, Backtesting & AI Copilot', () => {
  test('handles signal approval veto and rejection cleanly', async ({
    appShell,
    signalsPage,
    setupMockApi,
  }) => {
    await setupMockApi({ vetoSignalApproval: true });
    await appShell.goto();
    await appShell.navigateTo('AI Signals');

    // Attempt approval -> backend returns 422 VETO
    await signalsPage.approveSignalFor('RELIANCE');
    await appShell.expectToast(/VETO:/i);

    // Reject TCS -> moves out of ACTIVE filter
    await signalsPage.rejectSignalFor('TCS');
    await appShell.expectToast(/REJECTED/i);

    await signalsPage.filterBy('REJECTED');
    await appShell.expectPageHeading('AI Signals');
  });

  test('runs backtest with ₹5 Lakh tier and renders trade ledger', async ({
    appShell,
    backtestPage,
    setupMockApi,
  }) => {
    await setupMockApi();
    await appShell.goto();
    await appShell.navigateTo('Backtest');

    await backtestPage.selectEquity('INFY');
    await backtestPage.selectStrategy('INTRADAY');
    await backtestPage.selectCapitalTier('₹5 Lakh');
    await backtestPage.runSimulation();

    await backtestPage.expectReportVisible('INFY', 'INTRADAY');
  });

  test('submits AI prompt and navigates to grounded stock chart', async ({
    appShell,
    aiCopilotPage,
    stockDetailPage,
    setupMockApi,
  }) => {
    await setupMockApi();
    await appShell.goto();
    await appShell.navigateTo('AI Copilot');
    await aiCopilotPage.expectLoaded();

    await aiCopilotPage.clickSuggestedPrompt('Analyse Reliance Industries');
    await aiCopilotPage.expectReplyContaining(/Comprehensive Analysis for RELIANCE/);

    await aiCopilotPage.openGroundedStock('RELIANCE');
    await stockDetailPage.expectLoaded('RELIANCE');
  });
});
