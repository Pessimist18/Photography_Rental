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
