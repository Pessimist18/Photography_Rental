<template>
  <section
    class="gallery-panel"
    role="group"
    aria-label="器材图片画廊"
    tabindex="0"
    @keydown.left.prevent="showPrevious"
    @keydown.right.prevent="showNext"
  >
    <div class="gallery-main">
      <ResourceImage
        :images="activeImage"
        :alt="alt"
        variant="equipment"
        :resource="resource"
        ratio="4 / 5"
        fit="contain"
        priority
      />
      <template v-if="hasMultiple">
        <button
          type="button"
          class="gallery-nav gallery-nav--prev"
          aria-label="上一张"
          @click="showPrevious"
        >
          <ArrowLeft class="gallery-icon" aria-hidden="true" />
        </button>
        <button
          type="button"
          class="gallery-nav gallery-nav--next"
          aria-label="下一张"
          @click="showNext"
        >
          <ArrowRight class="gallery-icon" aria-hidden="true" />
        </button>
        <span class="gallery-count numeric">{{ counter }}</span>
      </template>
    </div>

    <div v-if="hasMultiple" class="thumbnail-strip">
      <button
        v-for="(image, index) in images"
        :key="`${image}-${index}`"
        type="button"
        class="thumbnail"
        :class="{ active: index === activeIndex }"
        :aria-label="`查看${name}图片 ${index + 1}`"
        :aria-current="index === activeIndex ? 'true' : undefined"
        @click="selectImage(index)"
      >
        <img
          :src="toWhiteEquipmentImage(image, true)"
          alt=""
          loading="lazy"
          decoding="async"
          width="240"
          height="300"
        />
      </button>
    </div>
  </section>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { ArrowLeft, ArrowRight } from '@element-plus/icons-vue'
import ResourceImage from '@/components/ResourceImage.vue'
import { toWhiteEquipmentImage } from '@/utils/equipmentImages'

const props = defineProps({
  images: {
    type: Array,
    default: () => []
  },
  alt: {
    type: String,
    default: ''
  },
  name: {
    type: String,
    default: ''
  },
  resource: {
    type: Object,
    default: () => ({})
  }
})

const activeIndex = ref(0)
const imageKey = computed(() => props.images.join('|'))
const hasMultiple = computed(() => props.images.length > 1)
const activeImage = computed(() => props.images[activeIndex.value] || '')
const counter = computed(() => `${pad(activeIndex.value + 1)} / ${pad(props.images.length)}`)

function pad(value) {
  return String(value).padStart(2, '0')
}

function preload(index) {
  const image = props.images[index]
  if (!image) return
  const preloader = new Image()
  preloader.decoding = 'async'
  preloader.src = toWhiteEquipmentImage(image, true)
}

function goTo(index) {
  const count = props.images.length
  if (count < 2) return
  const next = ((index % count) + count) % count
  activeIndex.value = next
  preload((next + 1) % count)
  preload((next - 1 + count) % count)
}

function selectImage(index) {
  if (index === activeIndex.value) return
  goTo(index)
}

function showPrevious() {
  if (!hasMultiple.value) return
  goTo(activeIndex.value - 1)
}

function showNext() {
  if (!hasMultiple.value) return
  goTo(activeIndex.value + 1)
}

watch(imageKey, () => {
  activeIndex.value = 0
})

watch(() => props.resource?.id, () => {
  activeIndex.value = 0
})
</script>

<style scoped>
.gallery-panel {
  min-width: 0;
  outline: none;
}

.gallery-panel:focus-visible {
  outline: 1px solid var(--color-ink);
  outline-offset: 4px;
}

.gallery-main {
  position: relative;
  min-width: 0;
  background-color: #ffffff;
}

.gallery-nav {
  position: absolute;
  top: 50%;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 44px;
  height: 44px;
  padding: 0;
  border: 0;
  background: transparent;
  color: var(--color-ink-soft);
  cursor: pointer;
  transform: translateY(-50%);
  transition: color 240ms var(--ease);
}

.gallery-nav:hover {
  color: var(--color-ink);
}

.gallery-nav--prev {
  left: 6px;
}

.gallery-nav--next {
  right: 6px;
}

.gallery-icon {
  width: 18px;
  height: 18px;
}

.gallery-count {
  position: absolute;
  right: 12px;
  bottom: 12px;
  padding: 2px 8px;
  border: 1px solid var(--color-line);
  background: var(--color-paper);
  color: var(--color-muted);
  font-size: 11px;
  line-height: 1.6;
  letter-spacing: 0.08em;
}

.thumbnail-strip {
  display: flex;
  gap: 12px;
  margin-top: 12px;
  padding-bottom: 2px;
  overflow-x: auto;
}

.thumbnail {
  flex: 0 0 88px;
  padding: 0;
  border: 1px solid var(--color-line);
  background-color: #ffffff;
  cursor: pointer;
  transition: border-color 240ms var(--ease);
}

.thumbnail:hover {
  border-color: var(--color-border-strong);
}

.thumbnail.active {
  border-color: var(--color-ink);
}

.thumbnail img {
  display: block;
  width: 100%;
  aspect-ratio: 4 / 5;
  object-fit: contain;
  object-position: center center;
  filter: none;
}
</style>
