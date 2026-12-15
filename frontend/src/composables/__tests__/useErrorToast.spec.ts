import { createToastProvider, TOAST_PROVIDER_INJECTION_KEY } from 'sit-onyx'
import { expect, it } from 'vitest'
import { createApp } from 'vue'

import { useErrorToast } from '../useErrorToast'

it('shows a persistent danger toast through the Onyx provider', () => {
  const provider = createToastProvider()
  const app = createApp({})
  app.provide(TOAST_PROVIDER_INJECTION_KEY, provider)

  app.runWithContext(useErrorToast).showError('Unable to save.')

  expect(provider.toasts.value).toMatchObject([
    { headline: 'Unable to save.', color: 'danger', duration: 0 },
  ])
  provider.toasts.value[0]?.onClose()
  expect(provider.toasts.value).toHaveLength(0)
})
