import api from './axios'

export const getGoals = () => api.get('/goals')
export const getGoal = (id) => api.get(`/goals/${id}`)
export const createGoal = (data) => api.post('/goals', data)
export const updateGoal = (id, data) => api.put(`/goals/${id}`, data)
export const deleteGoal = (id) => api.delete(`/goals/${id}`)
export const contribute = (id, data) => api.post(`/goals/${id}/contributions`, data)
export const getContributions = (id) => api.get(`/goals/${id}/contributions`)
