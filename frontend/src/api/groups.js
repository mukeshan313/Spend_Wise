import api from './axios'

// Groups + membership
export const getMyGroups = () => api.get('/groups')
export const getPendingInvites = () => api.get('/groups/invites/pending')
export const createGroup = (data) => api.post('/groups', data)
export const getGroup = (id) => api.get(`/groups/${id}`)
export const deleteGroup = (id) => api.delete(`/groups/${id}`)
export const inviteMember = (id, email) => api.post(`/groups/${id}/invite`, { email })
export const acceptInvite = (id) => api.post(`/groups/${id}/accept`)
export const declineInvite = (id) => api.post(`/groups/${id}/decline`)
export const removeMember = (id, memberId) => api.delete(`/groups/${id}/members/${memberId}`)

// Shared expenses
export const getGroupExpenses = (id) => api.get(`/groups/${id}/expenses`)
export const addGroupExpense = (id, data) => api.post(`/groups/${id}/expenses`, data)
export const deleteGroupExpense = (id, expId) => api.delete(`/groups/${id}/expenses/${expId}`)

// Shared budgets
export const getGroupBudgets = (id, month) => api.get(`/groups/${id}/budgets`, { params: { month } })
export const saveGroupBudget = (id, data) => api.post(`/groups/${id}/budgets`, data)
