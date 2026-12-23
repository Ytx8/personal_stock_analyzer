import { expect, type Page } from '@playwright/test';

export class SettingsPage {
  constructor(private readonly page: Page) {}

  private fieldInput(labelText: string) {
    return this.page.locator('label', { hasText: labelText }).locator('..').locator('input');
  }

  capitalInput() {
    return this.fieldInput('Paper Portfolio Capital (₹ INR)');
  }

  maxRiskInput() {
    return this.fieldInput('Max Risk / Trade (0.1–25%)');
  }

  maxAllocInput() {
    return this.fieldInput('Max Allocation / Stock (1–100%)');
  }

  minRrInput() {
    return this.fieldInput('Min Risk:Reward Ratio (1.0–20)');
  }

  maxPositionsInput() {
    return this.fieldInput('Max Open Positions (1–50)');
  }

  async updateCapital(value: string) {
    await this.capitalInput().fill(value);
    await this.page.getByRole('button', { name: 'Update Capital' }).click();
  }

  async saveRiskGuardrails(fields: {
    capital?: string;
    maxRiskPct?: string;
    maxAllocPct?: string;
    minRR?: string;
    maxPositions?: string;
  }) {
    if (fields.capital !== undefined) await this.capitalInput().fill(fields.capital);
    if (fields.maxRiskPct !== undefined) await this.maxRiskInput().fill(fields.maxRiskPct);
    if (fields.maxAllocPct !== undefined) await this.maxAllocInput().fill(fields.maxAllocPct);
    if (fields.minRR !== undefined) await this.minRrInput().fill(fields.minRR);
    if (fields.maxPositions !== undefined) await this.maxPositionsInput().fill(fields.maxPositions);
    await this.page.getByRole('button', { name: 'Save Risk Guardrails' }).click();
  }

  async expectValidationAlert(text: string | RegExp) {
    await expect(this.page.getByRole('alert')).toContainText(text);
  }
}
