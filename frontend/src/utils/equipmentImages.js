const WHITE_EQUIPMENT_PATTERN = /^\/uploads\/white\/(equipment--\d+--[^/?]+)-1600\.webp$/
const UPLOAD_EQUIPMENT_PATTERN = /^\/uploads\/(equipment--\d+--[^/?]+)-1600\.webp$/

export function toWhiteEquipmentImage(url, portrait = false) {
  if (!url) return ''
  const queryIndex = url.indexOf('?')
  const baseUrl = queryIndex === -1 ? url : url.slice(0, queryIndex)
  const query = queryIndex === -1 ? '' : url.slice(queryIndex)
  const match = baseUrl.match(UPLOAD_EQUIPMENT_PATTERN)
  if (!match) return url

  const suffix = portrait ? '-portrait-1600.webp' : '-1600.webp'
  return `/uploads/white/${match[1]}${suffix}${query}`
}

export function buildWhiteEquipmentSources(url) {
  if (!url) return ''
  const queryIndex = url.indexOf('?')
  const baseUrl = queryIndex === -1 ? url : url.slice(0, queryIndex)
  const query = queryIndex === -1 ? '' : url.slice(queryIndex)
  const match = baseUrl.match(WHITE_EQUIPMENT_PATTERN)
  if (!match) return ''

  return [480, 960, 1600]
    .map(width => `/uploads/white/${match[1]}-${width}.webp${query} ${width}w`)
    .join(', ')
}
