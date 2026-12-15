import { useToast } from 'sit-onyx'

export function useErrorToast() {
  const { show } = useToast()

  function showError(message: string) {
    show({ headline: message, color: 'danger', duration: 0 })
  }

  return { showError }
}
