import api from './axios'

export const getProfile = () => api.get('/profile')
export const updateIncome = (monthlyIncome) => api.put('/profile/income', { monthlyIncome })
