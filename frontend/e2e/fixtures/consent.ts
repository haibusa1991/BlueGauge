import type { Page } from '@playwright/test'

export const consentStorageKey = 'hasUserAcceptedCookies'

export async function agreeToStorage(page: Page) {
  await page.getByRole('dialog').getByRole('button', { name: 'Agree', exact: true }).click()
}

export async function openDashboard(page: Page) {
  await page.addInitScript((key) => localStorage.setItem(key, 'true'), consentStorageKey)
  await page.goto('/')
}
