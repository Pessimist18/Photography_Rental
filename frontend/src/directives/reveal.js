const observerMap = new WeakMap()

function getObserver(el, binding) {
  const delay = Number(binding.value?.delay) || 0
  if (delay) {
    el.style.setProperty('--reveal-delay', `${delay}ms`)
  }
  el.classList.add('reveal')

  const observer = new IntersectionObserver(
    (entries) => {
      entries.forEach((entry) => {
        if (entry.isIntersecting) {
          entry.target.classList.add('is-visible')
          observer.unobserve(entry.target)
        }
      })
    },
    { threshold: 0.12, rootMargin: '0px 0px -8% 0px' }
  )
  observerMap.set(el, observer)
  observer.observe(el)
}

export default {
  mounted(el, binding) {
    getObserver(el, binding)
  },
  unmounted(el) {
    const observer = observerMap.get(el)
    if (observer) {
      observer.disconnect()
      observerMap.delete(el)
    }
  }
}
