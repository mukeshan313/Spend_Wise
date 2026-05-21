import api from './axios'

export const getPrediction = (balance) =>
  api.get('/prediction', { params: { balance } })
