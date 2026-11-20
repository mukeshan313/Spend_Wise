import api from './axios'

// Returns a Blob (PDF). Use responseType: 'blob' and trigger download in the page.
export const downloadMonthlyReport = (month) =>
  api.get('/reports/monthly', { params: { month }, responseType: 'blob' })
