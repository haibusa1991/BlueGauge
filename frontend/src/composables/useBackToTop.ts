import { onMounted, onUnmounted, ref } from 'vue'

const scrollThresholdRem = 6

export function useBackToTop() {
  const isVisible = ref(false)

  function updateVisibility() {
    const rootFontSize = Number.parseFloat(getComputedStyle(document.documentElement).fontSize)
    isVisible.value = window.scrollY >= scrollThresholdRem * rootFontSize
  }

  function scrollToTop() {
    window.scrollTo({ top: 0 })
  }

  onMounted(() => {
    updateVisibility()
    window.addEventListener('scroll', updateVisibility, { passive: true })
    window.addEventListener('resize', updateVisibility)
  })

  onUnmounted(() => {
    window.removeEventListener('scroll', updateVisibility)
    window.removeEventListener('resize', updateVisibility)
  })

  return { isVisible, scrollToTop }
}
