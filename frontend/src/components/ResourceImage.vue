<template>
  <div
    class="resource-image"
    :class="{ 'resource-image--equipment': variant === 'equipment' }"
    :style="{ aspectRatio: ratio }"
  >
    <img
      v-if="!broken"
      :src="currentSrc"
      :srcset="currentSrcset"
      :sizes="currentSrcset ? currentSizes : undefined"
      :alt="alt"
      class="resource-image__img"
      :width="dimensions.width"
      :height="dimensions.height"
      :loading="priority ? 'eager' : 'lazy'"
      :fetchpriority="priority ? 'high' : 'auto'"
      decoding="async"
      @error="handleError"
    />
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { getEquipmentFallback, getPersonnelFallback } from '@/assets/images'
import { buildWhiteEquipmentSources, toWhiteEquipmentImage } from '@/utils/equipmentImages'

const props = defineProps({
  images: {
    type: String,
    default: ''
  },
  alt: {
    type: String,
    default: ''
  },
  fit: {
    type: String,
    default: 'cover'
  },
  ratio: {
    type: String,
    default: '4 / 3'
  },
  variant: {
    type: String,
    default: 'generic'
  },
  resource: {
    type: Object,
    default: () => ({})
  },
  priority: {
    type: Boolean,
    default: false
  }
})

const failed = ref(false)
const broken = ref(false)

const currentSrc = computed(() => {
  if (!failed.value) {
    const uploadedImage = selectImageUrl(props.images, props.ratio)
    if (uploadedImage) return uploadedImage
  }
  return resolveFallback().src
})

const currentSrcset = computed(() => {
  if (failed.value || !props.images) return resolveFallback().srcset || ''
  return buildResponsiveSources(currentSrc.value)
})

const currentSizes = '(max-width: 480px) 480px, (max-width: 960px) 960px, 1200px'

const dimensions = computed(() => {
  const [width = 4, height = 3] = props.ratio.split('/').map(part => Number(part.trim()))
  const baseWidth = width >= height ? 1200 : 960
  return { width: baseWidth, height: Math.round((baseWidth * height) / width) }
})

watch([() => props.images, () => props.variant, () => props.resource], () => {
  failed.value = false
  broken.value = false
})

function resolveFallback() {
  if (props.variant === 'photographer' || props.variant === 'makeup') {
    return getPersonnelFallback(
      props.resource?.resourceType || props.resource?.type,
      'main',
      props.resource?.id
    )
  }
  if (props.variant === 'equipment') return getEquipmentFallback(props.resource, props.ratio)
  return getEquipmentFallback({ name: props.alt }, props.ratio)
}

function handleError() {
  if (failed.value) {
    broken.value = true
    return
  }
  failed.value = true
}

function parseImageUrls(images) {
  if (!images) return ''
  const value = String(images).trim()
  if (!value) return ''
  if (value.startsWith('http') || value.startsWith('/') || value.startsWith('blob:') || value.startsWith('data:')) return [value]
  try {
    const parsed = JSON.parse(value)
    return Array.isArray(parsed) ? parsed.filter(Boolean).map(String) : typeof parsed === 'string' ? [parsed] : []
  } catch {
    return value.split(',').map(part => part.trim()).filter(Boolean)
  }
}

function selectImageUrl(images, ratio) {
  const urls = parseImageUrls(images)
  if (!urls.length) return ''

  const primary = urls[0]
  const [width = 4, height = 3] = ratio.split('/').map(part => Number(part.trim()))
  const queryIndex = primary.indexOf('?')
  const baseUrl = queryIndex === -1 ? primary : primary.slice(0, queryIndex)
  const query = queryIndex === -1 ? '' : primary.slice(queryIndex)

  if (height > width && /\/uploads\/equipment--\d+--[^/?]+-1600\.webp$/.test(baseUrl)) {
    return toWhiteEquipmentImage(baseUrl.replace('-1600.webp', '-portrait-1600.webp') + query)
  }
  return toWhiteEquipmentImage(primary)
}

function buildResponsiveSources(url) {
  const queryIndex = url ? url.indexOf('?') : -1
  const baseUrl = queryIndex === -1 ? url || '' : url.slice(0, queryIndex)
  const whiteEquipmentSources = buildWhiteEquipmentSources(baseUrl)
  const isEquipment = Boolean(whiteEquipmentSources)
  const isPersonnel = /\/uploads\/personnel--(?:photographer|makeup-artist)--\d+--[^/?]+-(?:480|960|1600)\.webp$/.test(baseUrl)
  if (!url || (!isEquipment && !isPersonnel)) return ''
  if (isEquipment) return whiteEquipmentSources

  const query = queryIndex === -1 ? '' : url.slice(queryIndex)
  const baseName = baseUrl.replace(/-(?:480|960|1600)\.webp$/, '')
  return [480, 960, 1600]
    .map(width => `/uploads/${baseName.split('/').pop()}-${width}.webp${query} ${width}w`)
    .join(', ')
}
</script>

<style scoped>
.resource-image {
  width: 100%;
  min-width: 0;
  overflow: hidden;
  background: var(--color-surface-deep);
}

.resource-image--equipment {
  background-color: #ffffff;
}

.resource-image--equipment .resource-image__img {
  filter: none;
}

.resource-image__img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: v-bind(fit);
  object-position: center center;
  filter: saturate(0.72);
}
</style>
