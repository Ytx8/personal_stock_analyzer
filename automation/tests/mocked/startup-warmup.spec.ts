import { test, expect } from '../../fixtures/testFixtures';

test.describe('Startup Warmup & Cold-Start UX', () => {
  test('shows clean warmup loader while backend wakes from 503 and transitions to dashboard without exposing raw URLs', async ({
    page,
    appShell,
    dashboardPage,
    setupMockApi,
  }) => {
    const mock = await setupMockApi({ healthFailuresBeforeReady: 2 });

    await appShell.goto();
    await dashboardPage.expectWarmupVisible();

    // Ensure no raw cloud URL or attempt counter leaks into the loading card
    await expect(page.getByText('onrender.com')).toHaveCount(0);
    await expect(page.getByText(/Attempt #/i)).toHaveCount(0);

    // After retries succeed, dashboard loads automatically
    await dashboardPage.expectLoaded();
    expect(mock.getHealthCallCount()).toBeGreaterThanOrEqual(2);
  });

  test('renders error recovery card when authentication fails with 401', async ({
    page,
    appShell,
    setupMockApi,
  }) => {
    await setupMockApi();
    await page.route(
      (url) => url.pathname === '/health',
      async (route) => {
        await route.fulfill({ status: 401, contentType: 'application/json', body: '{}' });
      }
    );

    await appShell.goto();
    await expect(page.getByText('Backend Connection Error')).toBeVisible();
    await expect(page.getByRole('button', { name: 'Retry Connection' })).toBeVisible();
    await expect(page.getByRole('button', { name: 'Configure Server URL' })).toBeVisible();
  });
});
