import { useState } from 'react'
import { downloadMonthlyReport } from '../api/reports'
import toast from 'react-hot-toast'
import { format } from 'date-fns'

export default function ReportsPage() {
  const [month, setMonth] = useState(format(new Date(), 'yyyy-MM'))
  const [downloading, setDownloading] = useState(false)

  const handleDownload = async () => {
    setDownloading(true)
    try {
      const { data: blob } = await downloadMonthlyReport(month)
      // Build a download URL from the blob and click it
      const url = window.URL.createObjectURL(blob)
      const link = document.createElement('a')
      link.href = url
      link.download = `cashcompass-report-${month}.pdf`
      document.body.appendChild(link)
      link.click()
      document.body.removeChild(link)
      window.URL.revokeObjectURL(url)
      toast.success('Report downloaded')
    } catch (err) {
      toast.error('Failed to generate report')
    } finally {
      setDownloading(false)
    }
  }

  const sections = [
    { icon: '📊', title: 'Summary', desc: 'Total spent, total budget, remaining vs budget, and month-over-month change' },
    { icon: '🏷️', title: 'Spending by Category', desc: 'Each category with spent vs budget and within/over status' },
    { icon: '💸', title: 'Top Expenses', desc: 'The 5 biggest expenses of the month' },
    { icon: '🎯', title: 'Savings Goals', desc: 'Every goal with saved, target, progress %, and status' },
  ]

  return (
    <div className="space-y-5">
      {/* Header */}
      <div>
        <h1 className="text-2xl font-bold text-gray-900 dark:text-white">Monthly Report</h1>
        <p className="text-sm text-gray-500 dark:text-gray-400">
          Generate a PDF summary of your spending for any month
        </p>
      </div>

      {/* Generator card */}
      <div className="card">
        <div className="flex flex-wrap items-end justify-between gap-4">
          <div className="flex-1 min-w-[200px]">
            <label className="label">Select Month</label>
            <input
              type="month"
              value={month}
              onChange={(e) => setMonth(e.target.value)}
              className="input"
            />
          </div>
          <button
            onClick={handleDownload}
            disabled={downloading}
            className="btn-primary text-sm flex items-center gap-2"
          >
            {downloading ? (
              <>
                <div className="animate-spin rounded-full h-4 w-4 border-b-2 border-white" />
                Generating...
              </>
            ) : (
              <>
                <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                  <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M4 16v1a3 3 0 003 3h10a3 3 0 003-3v-1m-4-4l-4 4m0 0l-4-4m4 4V4" />
                </svg>
                Download PDF
              </>
            )}
          </button>
        </div>
      </div>

      {/* What's inside */}
      <div className="card">
        <h2 className="text-lg font-semibold text-gray-900 dark:text-white mb-4">What's inside the report</h2>
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          {sections.map((s) => (
            <div key={s.title} className="flex items-start gap-3 p-3 rounded-lg bg-gray-50 dark:bg-gray-700/30">
              <span className="text-2xl">{s.icon}</span>
              <div>
                <p className="font-medium text-gray-900 dark:text-white text-sm">{s.title}</p>
                <p className="text-xs text-gray-500 dark:text-gray-400 mt-0.5">{s.desc}</p>
              </div>
            </div>
          ))}
        </div>
      </div>

      {/* Tip */}
      <div className="card bg-blue-50 dark:bg-blue-900/20 border-blue-200 dark:border-blue-800">
        <p className="text-sm text-blue-700 dark:text-blue-300">
          💡 The PDF uses your real data for {month ? format(new Date(month + '-01'), 'MMMM yyyy') : 'this month'}.
          Pick any month to generate that month's report.
        </p>
      </div>
    </div>
  )
}
