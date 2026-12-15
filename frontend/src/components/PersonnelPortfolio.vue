<template>
  <div class="portfolio" role="group" aria-label="作品选辑">
    <div class="collage" :aria-hidden="skeleton ? 'true' : undefined">
      <figure v-if="skeleton" class="collage-hero collage-placeholder"></figure>
      <figure v-else class="collage-hero">
        <img
          v-if="hero && !heroBroken"
          :src="hero.src"
          :srcset="hero.srcset || undefined"
          :sizes="hero.srcset ? hero.sizes : undefined"
          :width="hero.width"
          :height="hero.height"
          :alt="hero.alt"
          loading="eager"
          fetchpriority="high"
          decoding="async"
          @error="handleHeroError"
        />
      </figure>

      <div class="collage-tiles">
        <template v-if="skeleton">
          <div v-for="index in 6" :key="`skeleton-${index}`" class="collage-tile collage-placeholder"></div>
        </template>
        <template v-else>
          <button
            v-for="(tile, index) in visibleTiles"
            :key="`${tile.src}-${index}`"
            type="button"
            class="collage-tile"
            :aria-label="`查看作品 ${index + 1}`"
            @click="openLightbox(index)"
          >
            <img
              :src="tile.src"
              :srcset="tile.srcset || undefined"
              :sizes="tile.srcset ? tile.sizes : undefined"
              :width="tile.width"
              :height="tile.height"
              :alt="tile.alt"
              loading="lazy"
              decoding="async"
              @error="handleTileError(tile)"
            />
            <span class="collage-index numeric" aria-hidden="true">{{ formatIndex(index + 1) }}</span>
          </button>
        </template>
      </div>
    </div>

    <Teleport to="body">
      <Transition name="lightbox-fade">
        <div
          v-if="lightboxOpen && activeTile"
          ref="lightboxRef"
          class="lightbox"
          role="dialog"
          aria-modal="true"
          aria-label="作品查看"
          tabindex="-1"
          @click.self="dismissLightbox"
        >
          <button
            ref="closeButtonRef"
            type="button"
            class="lightbox-close"
            @click="dismissLightbox"
          >
            关闭 ×
          </button>

          <button
            v-if="visibleTiles.length > 1"
            type="button"
            class="lightbox-nav lightbox-nav--prev"
            aria-label="上一张"
            @click="stepLightbox(-1)"
          >
            ←
          </button>

          <figure class="lightbox-figure">
            <img
              class="lightbox-image"
              :src="activeTile.src"
              :srcset="activeTile.srcset || undefined"
              :sizes="activeTile.srcset ? activeTile.sizes : undefined"
              :width="activeTile.width"
              :height="activeTile.height"
              :alt="activeTile.alt"
              decoding="async"
            />
            <figcaption class="lightbox-caption">
              <span class="lightbox-index numeric">
                {{ formatIndex(lightboxIndex + 1) }} / {{ formatIndex(visibleTiles.length) }}
              </span>
              <span class="lightbox-alt">{{ activeTile.alt }}</span>
            </figcaption>
          </figure>

          <button
            v-if="visibleTiles.length > 1"
            type="button"
            class="lightbox-nav lightbox-nav--next"
            aria-label="下一张"
            @click="stepLightbox(1)"
          >
            →
          </button>
        </div>
      </Transition>
    </Teleport>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, ref, watch } from 'vue'
import { EDITORIAL_IMAGES, getPersonnelFallback, getPersonnelPortfolioSet, parseImageList } from '@/assets/images'
import { bindPortfolioCatalog, resolvePersonnelPortfolio } from '@/utils/personnelPortfolio'

bindPortfolioCatalog({
  editorial: EDITORIAL_IMAGES,
  getPersonnelFallback,
  parseImageList,
  getPersonnelPortfolioSet
})

const props = defineProps({
  person: {
    type: Object,
    default: () => ({})
  },
  resourceType: {
    type: String,
    default: 'PHOTOGRAPHER'
  },
  skeleton: {
    type: Boolean,
    default: false
  }
})

const heroFailed = ref(false)
const heroBroken = ref(false)
const failedTileSources = ref([])
const lightboxOpen = ref(false)
const lightboxIndex = ref(0)
const lightboxRef = ref(null)
const closeButtonRef = ref(null)

let lastTrigger = null
let previousOverflow = ''

const portfolio = computed(() => {
  if (props.skeleton) return { hero: null, tiles: [] }
  return resolvePersonnelPortfolio(props.person || {}, props.resourceType)
})

const hero = computed(() => {
  const base = portfolio.value.hero
  if (!base) return null
  if (!heroFailed.value) return base
  const fallback = getPersonnelFallback(props.resourceType, 'main', props.person?.id) || {}
  if (!fallback.src || fallback.src === base.src) return base
  return {
    ...fallback,
    srcset: fallback.srcset || '',
    sizes: fallback.sizes || '',
    alt: base.alt
  }
})

const visibleTiles = computed(() => (
  portfolio.value.tiles.filter(tile => !failedTileSources.value.includes(tile.src))
))

const activeTile = computed(() => {
  if (!lightboxOpen.value) return null
  const tiles = visibleTiles.value
  if (!tiles.length) return null
  return tiles[Math.min(lightboxIndex.value, tiles.length - 1)] || null
})

function formatIndex(value) {
  return String(value).padStart(2, '0')
}

function handleHeroError() {
  if (!heroFailed.value) {
    heroFailed.value = true
    return
  }
  heroBroken.value = true
}

function handleTileError(tile) {
  if (!tile?.src || failedTileSources.value.includes(tile.src)) return
  failedTileSources.value = [...failedTileSources.value, tile.src]
}

function resetState() {
  heroFailed.value = false
  heroBroken.value = false
  failedTileSources.value = []
  if (lightboxOpen.value) closeLightbox(false)
}

async function openLightbox(index) {
  if (!visibleTiles.value.length) return
  lastTrigger = document.activeElement instanceof HTMLElement ? document.activeElement : null
  lightboxIndex.value = Math.max(0, Math.min(index, visibleTiles.value.length - 1))
  previousOverflow = document.body.style.overflow
  document.body.style.overflow = 'hidden'
  lightboxOpen.value = true
  window.addEventListener('keydown', handleKeydown)
  await nextTick()
  const target = closeButtonRef.value || lightboxRef.value
  target?.focus()
}

function closeLightbox(restoreFocus) {
  if (!lightboxOpen.value) return
  lightboxOpen.value = false
  window.removeEventListener('keydown', handleKeydown)
  document.body.style.overflow = previousOverflow
  previousOverflow = ''
  const trigger = lastTrigger
  lastTrigger = null
  if (restoreFocus && trigger && document.contains(trigger)) {
    trigger.focus()
  }
}

function dismissLightbox() {
  closeLightbox(true)
}

function stepLightbox(delta) {
  const total = visibleTiles.value.length
  if (total <= 1) return
  lightboxIndex.value = (lightboxIndex.value + delta + total) % total
}

function handleKeydown(event) {
  if (!lightboxOpen.value) return
  if (event.key === 'Escape') {
    event.preventDefault()
    closeLightbox(true)
    return
  }
  if (event.key === 'ArrowLeft') {
    event.preventDefault()
    stepLightbox(-1)
    return
  }
  if (event.key === 'ArrowRight') {
    event.preventDefault()
    stepLightbox(1)
    return
  }
  if (event.key === 'Tab') {
    trapFocus(event)
  }
}

function trapFocus(event) {
  const root = lightboxRef.value
  if (!root) return
  const focusables = Array.from(root.querySelectorAll('button:not([disabled])'))
  if (!focusables.length) return
  const first = focusables[0]
  const last = focusables[focusables.length - 1]
  const current = document.activeElement
  if (event.shiftKey && (current === first || !root.contains(current))) {
    event.preventDefault()
    last.focus()
    return
  }
  if (!event.shiftKey && (current === last || !root.contains(current))) {
    event.preventDefault()
    first.focus()
  }
}

watch([() => props.person, () => props.resourceType], resetState)

onBeforeUnmount(() => {
  if (lightboxOpen.value) closeLightbox(false)
})
</script>

<style scoped>
.portfolio {
  width: 100%;
  min-width: 0;
  max-width: 1120px;
  margin-inline: auto;
}

.collage {
  display: grid;
  grid-template-columns: repeat(12, minmax(0, 1fr));
  column-gap: clamp(8px, 0.9vw, 12px);
  align-items: end;
}

.collage-hero {
  grid-column: 1 / span 8;
  grid-row: 1;
  margin: 0;
  aspect-ratio: 4 / 5;
  overflow: hidden;
  background: var(--color-surface-deep);
}

.collage-hero img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
  object-position: center 30%;
}

/* 右侧 2 列 × 3 行小图，整体压在大图右下角并底边对齐大图底边 */
.collage-tiles {
  grid-column: 7 / -1;
  grid-row: 1;
  align-self: end;
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: clamp(8px, 0.9vw, 12px);
  align-content: end;
  min-width: 0;
}

.collage-tile {
  position: relative;
  display: block;
  width: 100%;
  aspect-ratio: 10 / 9;
  padding: 0;
  border: 0;
  overflow: hidden;
  background: var(--color-surface-deep);
  cursor: zoom-in;
}

.collage-tile img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 700ms var(--ease);
}

.collage-tile:hover img,
.collage-tile:focus-visible img {
  transform: scale(1.02);
}

.collage-index {
  position: absolute;
  top: 0;
  left: 0;
  padding: 4px 8px;
  background: var(--color-ink);
  color: var(--color-paper);
  font-size: 11px;
  line-height: 1.4;
  letter-spacing: var(--tracking-wide);
  opacity: 0;
  transition: opacity 240ms var(--ease);
}

.collage-tile:hover .collage-index,
.collage-tile:focus-visible .collage-index {
  opacity: 1;
}

.collage-placeholder {
  cursor: default;
  pointer-events: none;
}

.lightbox {
  position: fixed;
  inset: 0;
  z-index: 3000;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: clamp(56px, 7vh, 88px) clamp(56px, 7vw, 104px);
  overflow: hidden;
  background: rgba(20, 20, 20, 0.92);
}

.lightbox-figure {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--space-4);
  width: 100%;
  max-width: 1080px;
  margin: 0;
}

.lightbox-image {
  display: block;
  width: auto;
  height: auto;
  max-width: 100%;
  max-height: 82vh;
  object-fit: contain;
}

.lightbox-caption {
  display: flex;
  flex-wrap: wrap;
  align-items: baseline;
  justify-content: center;
  gap: var(--space-3);
  color: var(--color-paper);
  font-size: 11px;
  line-height: 1.6;
  letter-spacing: var(--tracking-wide);
  text-align: center;
}

.lightbox-close,
.lightbox-nav {
  position: absolute;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 44px;
  min-height: 44px;
  padding: 0 var(--space-3);
  border: 0;
  background: transparent;
  color: var(--color-paper);
  font-size: 13px;
  letter-spacing: 0.08em;
  cursor: pointer;
  transition:
    background-color 240ms var(--ease),
    color 240ms var(--ease);
}

.lightbox-close:hover,
.lightbox-nav:hover {
  background: var(--color-paper);
  color: var(--color-ink);
}

.lightbox-close:focus-visible,
.lightbox-nav:focus-visible {
  outline: 1px solid var(--color-paper);
  outline-offset: 2px;
}

.lightbox-close {
  top: var(--space-5);
  right: var(--space-6);
}

.lightbox-nav {
  top: 50%;
  transform: translateY(-50%);
  font-size: 18px;
}

.lightbox-nav--prev {
  left: var(--space-4);
}

.lightbox-nav--next {
  right: var(--space-4);
}

.lightbox-fade-enter-active,
.lightbox-fade-leave-active {
  transition: opacity 200ms var(--ease);
}

.lightbox-fade-enter-from,
.lightbox-fade-leave-to {
  opacity: 0;
}
</style>
