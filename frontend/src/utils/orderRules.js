export function canCancelOrder(order) {
  return order?.status === 'PENDING'
}

export function canCompleteOrder(order) {
  return order?.status === 'RENTING' || order?.status === 'OVERDUE'
}

export function canReviewOrder(order) {
  return order?.status === 'PENDING'
}

export function canAdminCompleteOrder(order) {
  return order?.status === 'RENTING' || order?.status === 'OVERDUE'
}

export const RESOURCE_TYPE_LABELS = {
  EQUIPMENT: '器材',
  PHOTOGRAPHER: '摄影师',
  MAKEUP_ARTIST: '化妆师'
}

export function getOrderResources(order) {
  if (Array.isArray(order?.resources) && order.resources.length) {
    return order.resources.filter(resource => resource?.resourceType || resource?.resourceName)
  }
  if (order?.primaryResourceType || order?.primaryResourceName) {
    return [{
      resourceType: order.primaryResourceType,
      resourceName: order.primaryResourceName
    }]
  }
  return []
}

export function getOrderResourceTypesText(order) {
  const types = [...new Set(
    getOrderResources(order).map(resource => resource.resourceType).filter(Boolean)
  )]
  return types.map(type => RESOURCE_TYPE_LABELS[type] || type).join(' / ') || '—'
}

export function getOrderResourceNamesText(order) {
  const names = getOrderResources(order).map(resource => resource.resourceName).filter(Boolean)
  return names.length ? names.join('、') : '—'
}
