import request from './request'

// ============ 认证接口 ============
export const login = data => request.post('/auth/login', data)
export const register = data => request.post('/auth/register', data)

// ============ 用户接口 ============
export const getUserInfo = () => request.get('/user/info')

// ============ 分类接口 ============
export const getCategoryList = () => request.get('/categories/list')

// ============ 器材接口 ============
export const getEquipmentList = params => request.get('/equipment/list', { params })
export const getEquipmentDetail = id => request.get(`/equipment/${id}`)

// ============ 订单接口 ============
export const createOrder = data => request.post('/orders/create', data)
export const cancelOrder = id => request.put(`/orders/cancel/${id}`)
export const completeOrder = id => request.put(`/orders/complete/${id}`)
export const getMyOrders = params => request.get('/orders/my', { params })

// ============ 后台接口 ============
export const getDashboard = () => request.get('/admin/dashboard')
export const getAdminEquipmentList = params => request.get('/admin/equipment/list', { params })
export const updateEquipmentStatus = (id, status) => request.put(`/admin/equipment/status/${id}`, null, { params: { status } })
export const getAdminOrderList = () => request.get('/admin/orders/list')
export const getAdminUserList = () => request.get('/admin/users/list')
export const approveOrder = id => request.put(`/orders/admin/approve/${id}`)
export const rejectOrder = id => request.put(`/orders/admin/reject/${id}`)

// ============ 图表接口 ============
export const getCharts = () => request.get('/admin/charts')

// ============ 维保接口 ============
export const getMaintenanceList = (params) => request.get('/admin/maintenance/list', { params })
export const createMaintenanceRecord = data => request.post('/admin/maintenance/create', data)
export const updateMaintenanceStatus = (id, status) => request.put(`/admin/maintenance/status/${id}`, null, { params: { status } })

// ============ 文件上传 ============
export const uploadImage = formData => {
  return request.post('/upload', formData)
}
