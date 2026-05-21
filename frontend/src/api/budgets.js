import api from './axios'

export const getBudgets = (month) => api.get('/budgets', { params: { month } })
export const saveBudget = (data) => api.post('/budgets', data)
