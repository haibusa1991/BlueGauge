import { onMounted, onUnmounted, ref } from 'vue'
import type { Ref } from 'vue'

export function useElementFullscreen(
  target: Ref<HTMLElement | null>,
  { lockLandscapeOnMobile = false } = {},
) {
  const canFullscreen = ref(false)
  const isFullscreen = ref(false)

  function syncFullscreen() {
    isFullscreen.value = target.value !== null && document.fullscreenElement === target.value
  }

  onMounted(() => {
    canFullscreen.value =
      document.fullscreenEnabled && typeof target.value?.requestFullscreen === 'function'
    if (canFullscreen.value) document.addEventListener('fullscreenchange', syncFullscreen)
  })

  onUnmounted(() => {
    if (canFullscreen.value) document.removeEventListener('fullscreenchange', syncFullscreen)
  })

  async function toggleFullscreen() {
    const element = target.value
    if (!element || !canFullscreen.value) return

    try {
      if (document.fullscreenElement === element) {
        await document.exitFullscreen()
        return
      }

      await element.requestFullscreen()

      const orientation = window.screen.orientation
      if (
        lockLandscapeOnMobile &&
        document.fullscreenElement === element &&
        typeof orientation?.lock === 'function' &&
        window.matchMedia('(pointer: coarse)').matches
      ) {
        // The browser releases the orientation lock when fullscreen ends.
        await orientation.lock('landscape')
      }
    } catch {
      // The browser can reject a request. Keep the current mode usable.
    }
  }

  return { canFullscreen, isFullscreen, toggleFullscreen }
}
