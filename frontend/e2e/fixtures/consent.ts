import type { Page } from '@playwright/test'

export async function agreeToStorage(page: Page) {
  await page.getByRole('dialog').getByRole('button', { name: 'Agree', exact: true }).click()
}

export async function openDashboard(page: Page) {
  await page.goto('/')
  await agreeToStorage(page)
}
