import { useEffect, useState } from 'react'
import { getBudgets, saveBudget } from '../api/budgets'
import toast from 'react-hot-toast'
import { format } from 'date-fns'

const CATEGORIES = ['FOOD', 'TRAVEL', 'BILLS', 'SHOPPING', 'OTHERS']

const CATEGORY_ICONS = {
  FOOD: '🍔', TRAVEL: '✈️', BILLS: '📄', SHOPPING: '🛍️', OTHERS: '📦',
}

const CATEGORY_COLORS = {
  FOOD: 'bg-blue-500',
  TRAVEL: 'bg-purple-500',
  BILLS: 'bg-yellow-500',
  SHOPPING: 'bg-green-500',
  OTHERS: 'bg-gray-500',
}

export default function BudgetPage() {
  const currentMonth = format(new Date(), 'yyyy-MM')
  const [month, setMonth] = useState(currentMonth)
  const [budgets, setBudgets] = useState([])
  const [loading, setLoading] = useState(true)
  const [showForm, setShowForm] = useState(false)
  const [form, setForm] = useState({ category: 'FOOD', limitAmount: '', month: currentMonth })
  const [saving, setSaving] = useState(false)

  const fetchBudgets = async () => {
    setLoading(true)
    try {
      const { data } = await getBudgets(month)
      setBudgets(data)
    } catch {
      toast.error('Failed to load budgets')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { fetchBudgets() }, [month])

  const handleSubmit = async (e) => {
    e.preventDefault()
    setSaving(true)
    try {
      await saveBudget({ ...form, limitAmount: parseFloat(form.limitAmount) })
      toast.success('Budget saved')
      setShowForm(false)
      setForm({ category: 'FOOD', limitAmount: '', month: currentMonth })
      fetchBudgets()
    } catch (err) {
      toast.error(err.response?.data?.message || 'Failed to save budget')
    } finally {
      setSaving(false)
    }
  }

  const totalBudget = budgets.reduce((s, b) => s + Number(b.limitAmount), 0)
  const totalSpent = budgets.reduce((s, b) => s + Number(b.spent), 0)
  const exceededCount = budgets.filter((b) => b.exceeded).length

  return (
    <div className="space-y-5">
      {/* Header */}
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-gray-900 dark:text-white">Budgets</h1>
          <p className="text-sm text-gray-500 dark:text-gray-400">Manage your monthly spending limits</p>
        </div>
        <div className="flex items-center gap-3">
          <input
            type="month"
            value={month}
            onChange={(e) => setMonth(e.target.value)}
            className="input text-sm w-auto"
          />
          <button onClick={() => setShowForm(true)} className="btn-primary text-sm flex items-center gap-2">
            <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 4v16m8-8H4" />
            </svg>
            Set Budget
          </button>
        </div>
      </div>

      {/* Summary cards */}
      <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
        <div className="card text-center">
          <p className="text-sm text-gray-500 dark:text-gray-400">Total Budget</p>
          <p className="text-2xl font-bold text-gray-900 dark:text-white mt-1">${totalBudget.toFixed(2)}</p>
        </div>
        <div className="card text-center">
          <p className="text-sm text-gray-500 dark:text-gray-400">Total Spent</p>
          <p className={`text-2xl font-bold mt-1 ${totalSpent > totalBudget ? 'text-red-500' : 'text-gray-900 dark:text-white'}`}>
            ${totalSpent.toFixed(2)}
          </p>
        </div>
        <div className="card text-center">
          <p className="text-sm text-gray-500 dark:text-gray-400">Exceeded</p>
          <p className={`text-2xl font-bold mt-1 ${exceededCount > 0 ? 'text-red-500' : 'text-green-500'}`}>
            {exceededCount} {exceededCount === 1 ? 'category' : 'categories'}
          </p>
        </div>
      </div>

      {/* Budget cards */}
      {loading ? (
        <div className="flex items-center justify-center h-48">
          <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-blue-600" />
        </div>
      ) : budgets.length === 0 ? (
        <div className="card flex flex-col items-center justify-center py-16 text-gray-400">
          <span className="text-5xl mb-3">💰</span>
          <p className="font-medium">No budgets set for {month}</p>
          <button onClick={() => setShowForm(true)} className="text-blue-500 text-sm mt-2 hover:underline">
            Set your first budget
          </button>
        </div>
      ) : (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
          {budgets.map((budget) => {
            const pct = budget.limitAmount > 0
              ? Math.min((Number(budget.spent) / Number(budget.limitAmount)) * 100, 100)
              : 0
            const remaining = Number(budget.limitAmount) - Number(budget.spent)

            return (
              <div key={budget.id} className={`card border-l-4 ${budget.exceeded ? 'border-l-red-500' : 'border-l-green-500'}`}>
                <div className="flex items-center justify-between mb-3">
                  <div className="flex items-center gap-2">
                    <span className="text-2xl">{CATEGORY_ICONS[budget.category]}</span>
                    <span className="font-semibold text-gray-900 dark:text-white">{budget.category}</span>
                  </div>
                  {budget.exceeded && (
                    <span className="text-xs bg-red-100 dark:bg-red-900/30 text-red-600 dark:text-red-400 px-2 py-0.5 rounded-full font-medium">
                      Exceeded
                    </span>
                  )}
                </div>

                {/* Progress bar */}
                <div className="mb-3">
                  <div className="flex justify-between text-xs text-gray-500 dark:text-gray-400 mb-1">
                    <span>${Number(budget.spent).toFixed(2)} spent</span>
                    <span>${Number(budget.limitAmount).toFixed(2)} limit</span>
                  </div>
                  <div className="w-full bg-gray-200 dark:bg-gray-700 rounded-full h-2">
                    <div
                      className={`h-2 rounded-full transition-all ${budget.exceeded ? 'bg-red-500' : CATEGORY_COLORS[budget.category]}`}
                      style={{ width: `${pct}%` }}
                    />
                  </div>
                  <div className="text-xs mt-1 text-right">
                    <span className={budget.exceeded ? 'text-red-500' : 'text-green-500'}>
                      {budget.exceeded
                        ? `$${Math.abs(remaining).toFixed(2)} over budget`
                        : `$${remaining.toFixed(2)} remaining`}
                    </span>
                  </div>
                </div>

                <div className="text-xs text-gray-400 dark:text-gray-500">
                  {pct.toFixed(0)}% used
                </div>
              </div>
            )
          })}
        </div>
      )}

      {/* Set budget modal */}
      {showForm && (
        <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 px-4">
          <div className="card max-w-sm w-full">
            <h3 className="text-lg font-semibold text-gray-900 dark:text-white mb-4">Set Budget</h3>
            <form onSubmit={handleSubmit} className="space-y-4">
              <div>
                <label className="label">Category</label>
                <select
                  value={form.category}
                  onChange={(e) => setForm({ ...form, category: e.target.value })}
                  className="input"
                >
                  {CATEGORIES.map((c) => (
                    <option key={c} value={c}>{CATEGORY_ICONS[c]} {c}</option>
                  ))}
                </select>
              </div>
              <div>
                <label className="label">Monthly Limit ($)</label>
                <input
                  type="number"
                  value={form.limitAmount}
                  onChange={(e) => setForm({ ...form, limitAmount: e.target.value })}
                  className="input"
                  placeholder="0.00"
                  step="0.01"
                  min="1"
                  required
                />
              </div>
              <div>
                <label className="label">Month</label>
                <input
                  type="month"
                  value={form.month}
                  onChange={(e) => setForm({ ...form, month: e.target.value })}
                  className="input"
                  required
                />
              </div>
              <div className="flex gap-3 pt-2">
                <button type="button" onClick={() => setShowForm(false)} className="btn-secondary flex-1 text-sm">
                  Cancel
                </button>
                <button type="submit" disabled={saving} className="btn-primary flex-1 text-sm">
                  {saving ? 'Saving...' : 'Save Budget'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  )
}
