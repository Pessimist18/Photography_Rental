import request from './request'

// ============ 认证接口 ============
export const login = data => request.post('/auth/login', data, { headers: { Authorization: '' } })
export const register = data => request.post('/auth/register', data)

// ============ 用户接口 ============
export const getUserInfo = () => request.get('/user/info')

// ============ 分类接口 ============
export const getCategoryList = () => request.get('/categories/list')

// ============ 器材接口 ============
export const getEquipmentList = params => request.get('/equipment/list', { params })
export const getEquipmentDetail = (id, params) => request.get(`/equipment/${id}`, { params })
export const getEquipmentAvailability = (id, params) => request.get(`/equipment/${id}/availability`, { params })

// ============ 人员服务接口 ============
export const getPhotographerList = params => request.get('/photographers/list', { params })
export const getPhotographerDetail = id => request.get(`/photographers/${id}`)
export const getMakeupArtistList = params => request.get('/makeup-artists/list', { params })
export const getMakeupArtistDetail = id => request.get(`/makeup-artists/${id}`)

// ============ 订单接口 ============
export const createOrder = data => request.post('/orders/create', data)
export const cancelOrder = id => request.put(`/orders/cancel/${id}`)
export const completeOrder = id => request.put(`/orders/complete/${id}`)
export const getMyOrders = params => request.get('/orders/my', { params })
export const getOrderDetail = id => request.get(`/orders/${id}`)

// ============ 后台接口 ============
export const getDashboard = () => request.get('/admin/dashboard')
export const getAdminEquipmentList = params => request.get('/admin/equipment/list', { params })
export const createEquipment = data => request.post('/admin/equipment', data)
export const updateEquipment = (id, data) => request.put(`/admin/equipment/${id}`, data)
export const adjustEquipmentStock = (id, stock) => request.put(`/admin/equipment/${id}/stock`, { stock })
export const updateEquipmentStatus = (id, status) => request.put(`/admin/equipment/status/${id}`, null, { params: { status } })
export const getAdminCategoryList = () => request.get('/admin/categories/list')
export const createCategory = data => request.post('/admin/categories', data)
export const updateCategory = (id, data) => request.put(`/admin/categories/${id}`, data)
export const deleteCategory = id => request.delete(`/admin/categories/${id}`)
export const getAdminPhotographerList = params => request.get('/admin/photographers/list', { params })
export const createPhotographer = data => request.post('/admin/photographers', data)
export const updatePhotographer = (id, data) => request.put(`/admin/photographers/${id}`, data)
export const deletePhotographer = id => request.delete(`/admin/photographers/${id}`)
export const getAdminMakeupArtistList = params => request.get('/admin/makeup-artists/list', { params })
export const createMakeupArtist = data => request.post('/admin/makeup-artists', data)
export const updateMakeupArtist = (id, data) => request.put(`/admin/makeup-artists/${id}`, data)
export const deleteMakeupArtist = id => request.delete(`/admin/makeup-artists/${id}`)
export const getAdminOrderList = params => request.get('/admin/orders/list', { params })
export const getAdminUserList = params => request.get('/admin/users/list', { params })
export const approveOrder = id => request.put(`/admin/orders/approve/${id}`)
export const rejectOrder = id => request.put(`/admin/orders/reject/${id}`)
export const adminCompleteOrder = id => request.put(`/admin/orders/complete/${id}`)
export const getAdminOrderDetail = id => request.get(`/admin/orders/${id}`)

// ============ 图表接口 ============
export const getCharts = () => request.get('/admin/charts')

// ============ 维保接口 ============
export const getMaintenanceList = params => request.get('/admin/maintenance/list', { params })
export const createMaintenanceRecord = data => request.post('/admin/maintenance/create', data)
export const updateMaintenanceStatus = (id, status) => request.put(`/admin/maintenance/status/${id}`, null, { params: { status } })

// ============ 文件上传 ============
export const uploadImage = formData => {
  return request.post('/upload', formData)
}
