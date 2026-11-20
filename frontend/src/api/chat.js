import api from './axios'

export const askChat = (message) => api.post('/chat', { message })
