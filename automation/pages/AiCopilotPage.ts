import { expect, type Page } from '@playwright/test';

export class AiCopilotPage {
  constructor(private readonly page: Page) {}

  async expectLoaded() {
    await expect(this.page.getByText('Daily Market Regime & Briefing')).toBeVisible();
    await expect(this.page.getByText('NORMAL_TRENDING')).toBeVisible();
  }

  async clickSuggestedPrompt(prompt: string) {
    await this.page.getByRole('button', { name: prompt }).click();
  }

  async askCustomQuestion(text: string) {
    await this.page
      .getByPlaceholder('Ask about any NSE stock, EMA crossover, RSI, or risk sizing...')
      .fill(text);
    await this.page.getByRole('button', { name: 'Send' }).click();
  }

  async expectReplyContaining(text: string | RegExp) {
    await expect(this.page.getByText(text).first()).toBeVisible();
  }

  async openGroundedStock(symbol: string) {
    await this.page.getByRole('button', { name: `Open ${symbol} Chart →` }).click();
  }
}
