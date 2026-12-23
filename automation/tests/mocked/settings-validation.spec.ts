import { test, expect } from '../../fixtures/testFixtures';

test.describe('Settings & Risk Guardrail Validation', () => {
  test('validates invalid risk parameters in UI before submitting', async ({
    page,
    appShell,
    settingsPage,
    setupMockApi,
  }) => {
    await setupMockApi();
    await appShell.goto();

    // Settings is always reachable on desktop sidebar; on mobile, navigate via Error/top or desktop only
    const sidebar = page.locator('aside.sidebar');
    test.skip(!(await sidebar.isVisible()), 'Settings tab is accessed from desktop sidebar');

    await appShell.navigateTo('Settings');
    await appShell.expectPageHeading('Settings');

    // Negative risk percentage
    await settingsPage.saveRiskGuardrails({ maxRiskPct: '-2' });
    await settingsPage.expectValidationAlert('Max risk per trade must be between 0.1% and 25%.');

    // Excessive allocation (> 100%)
    await settingsPage.saveRiskGuardrails({ maxRiskPct: '1.5', maxAllocPct: '150' });
    await settingsPage.expectValidationAlert('Max allocation per stock must be between 1% and 100%.');

    // Risk > Allocation
    await settingsPage.saveRiskGuardrails({ maxRiskPct: '20', maxAllocPct: '10' });
    await settingsPage.expectValidationAlert(
      'Max risk per trade (%) cannot exceed max allocation per stock (%).'
    );

    // Invalid R:R (< 1.0)
    await settingsPage.saveRiskGuardrails({ maxRiskPct: '1.5', maxAllocPct: '30', minRR: '0.5' });
    await settingsPage.expectValidationAlert('Minimum Risk:Reward ratio must be between 1.0 and 20.0.');

    // Non-integer max open positions
    await settingsPage.saveRiskGuardrails({ minRR: '2.0', maxPositions: '2.5' });
    await settingsPage.expectValidationAlert(
      'Max open positions must be a whole number between 1 and 50.'
    );

    // Valid values save cleanly
    await settingsPage.saveRiskGuardrails({
      capital: '200000',
      maxRiskPct: '2',
      maxAllocPct: '25',
      minRR: '2.5',
      maxPositions: '4',
    });
    await appShell.expectToast('Risk engine parameters saved');
    await expect(page.getByRole('alert')).toHaveCount(0);
  });

  test('displays server-returned validation errors clearly', async ({
    page,
    appShell,
    settingsPage,
    setupMockApi,
  }) => {
    await setupMockApi({
      riskSettingsServerError: 'Server rejected: excessive leverage configuration.',
    });
    await appShell.goto();

    const sidebar = page.locator('aside.sidebar');
    test.skip(!(await sidebar.isVisible()), 'Settings tab is accessed from desktop sidebar');

    await appShell.navigateTo('Settings');
    await settingsPage.saveRiskGuardrails({ maxRiskPct: '2' });
    await settingsPage.expectValidationAlert('Server rejected: excessive leverage configuration.');
  });
});
