import { useState, useEffect } from 'react'
import { useNavigate, useParams, Link } from 'react-router-dom'
import { createExpense, updateExpense, getExpenses } from '../api/expenses'
import { getBudgets } from '../api/budgets'
import toast from 'react-hot-toast'

const CATEGORIES = ['FOOD', 'TRAVEL', 'BILLS', 'SHOPPING', 'OTHERS']

const CATEGORY_ICONS = {
  FOOD: '🍔',
  TRAVEL: '✈️',
  BILLS: '📄',
  SHOPPING: '🛍️',
  OTHERS: '📦',
}

export default function AddExpensePage() {
  const { id } = useParams()
  const isEdit = !!id
  const navigate = useNavigate()

  const [form, setForm] = useState({
    amount: '',
    category: 'FOOD',
    date: new Date().toISOString().split('T')[0],
    description: '',
  })
  const [loading, setLoading] = useState(false)
  const [fetching, setFetching] = useState(isEdit)

  // Load existing expense for edit
  useEffect(() => {
    if (!isEdit) return
    getExpenses({ page: 0, size: 100 })
      .then(({ data }) => {
        const exp = data.content.find((e) => String(e.id) === id)
        if (exp) {
          setForm({
            amount: exp.amount,
            category: exp.category,
            date: exp.date,
            description: exp.description || '',
          })
        } else {
          toast.error('Expense not found')
          navigate('/expenses')
        }
      })
      .catch(() => toast.error('Failed to load expense'))
      .finally(() => setFetching(false))
  }, [id, isEdit, navigate])

  const handleChange = (e) => setForm({ ...form, [e.target.name]: e.target.value })

  const handleSubmit = async (e) => {
    e.preventDefault()
    setLoading(true)
    try {
      const payload = { ...form, amount: parseFloat(form.amount) }
      if (isEdit) {
        await updateExpense(id, payload)
        toast.success('Expense updated')
      } else {
        await createExpense(payload)
        toast.success('Expense added')

        // --- Budget limit check after adding a new expense ---
        const month = form.date.slice(0, 7) // "YYYY-MM"
        try {
          const { data: budgets } = await getBudgets(month)
          const matched = budgets.find((b) => b.category === form.category)
          if (matched) {
            const spent = Number(matched.spent)
            const limit = Number(matched.limitAmount)
            const pct = ((spent / limit) * 100).toFixed(0)

            if (matched.exceeded) {
              // Over budget
              toast(
                `⚠️ Budget exceeded for ${form.category}!\nSpent $${spent.toFixed(2)} of $${limit.toFixed(2)} limit.`,
                {
                  duration: 6000,
                  style: {
                    background: '#fef2f2',
                    color: '#991b1b',
                    border: '1px solid #fca5a5',
                    fontWeight: '500',
                  },
                  icon: '🚨',
                }
              )
            } else if (pct >= 80) {
              // Approaching limit (80%+)
              toast(
                `⚠️ ${form.category} budget at ${pct}%\n$${(limit - spent).toFixed(2)} remaining of $${limit.toFixed(2)}.`,
                {
                  duration: 5000,
                  style: {
                    background: '#fffbeb',
                    color: '#92400e',
                    border: '1px solid #fcd34d',
                    fontWeight: '500',
                  },
                  icon: '⚠️',
                }
              )
            }
          }
        } catch {
          // Budget check failure is non-critical, ignore silently
        }
      }
      navigate('/expenses')
    } catch (err) {
      const errors = err.response?.data?.errors
      if (errors) {
        Object.values(errors).forEach((msg) => toast.error(msg))
      } else {
        toast.error(err.response?.data?.message || 'Failed to save expense')
      }
    } finally {
      setLoading(false)
    }
  }

  if (fetching) {
    return (
      <div className="flex items-center justify-center h-64">
        <div className="animate-spin rounded-full h-10 w-10 border-b-2 border-blue-600" />
      </div>
    )
  }

  return (
    <div className="max-w-lg mx-auto space-y-5">
      {/* Header */}
      <div className="flex items-center gap-3">
        <Link to="/expenses" className="p-2 rounded-lg hover:bg-gray-100 dark:hover:bg-gray-700 transition-colors">
          <svg className="w-5 h-5 text-gray-600 dark:text-gray-400" fill="none" stroke="currentColor" viewBox="0 0 24 24">
            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M15 19l-7-7 7-7" />
          </svg>
        </Link>
        <div>
          <h1 className="text-2xl font-bold text-gray-900 dark:text-white">
            {isEdit ? 'Edit Expense' : 'Add Expense'}
          </h1>
          <p className="text-sm text-gray-500 dark:text-gray-400">
            {isEdit ? 'Update expense details' : 'Record a new expense'}
          </p>
        </div>
      </div>

      <div className="card">
        <form onSubmit={handleSubmit} className="space-y-5">
          {/* Amount */}
          <div>
            <label className="label">Amount ($)</label>
            <input
              type="number"
              name="amount"
              value={form.amount}
              onChange={handleChange}
              className="input"
              placeholder="0.00"
              step="0.01"
              min="0.01"
              required
            />
          </div>

          {/* Category */}
          <div>
            <label className="label">Category</label>
            <div className="grid grid-cols-5 gap-2">
              {CATEGORIES.map((cat) => (
                <button
                  key={cat}
                  type="button"
                  onClick={() => setForm({ ...form, category: cat })}
                  className={`flex flex-col items-center gap-1 p-3 rounded-xl border-2 transition-all text-xs font-medium ${
                    form.category === cat
                      ? 'border-blue-500 bg-blue-50 dark:bg-blue-900/20 text-blue-600 dark:text-blue-400'
                      : 'border-gray-200 dark:border-gray-600 hover:border-gray-300 dark:hover:border-gray-500 text-gray-600 dark:text-gray-400'
                  }`}
                >
                  <span className="text-xl">{CATEGORY_ICONS[cat]}</span>
                  <span>{cat}</span>
                </button>
              ))}
            </div>
          </div>

          {/* Date */}
          <div>
            <label className="label">Date</label>
            <input
              type="date"
              name="date"
              value={form.date}
              onChange={handleChange}
              className="input"
              required
            />
          </div>

          {/* Description */}
          <div>
            <label className="label">Description <span className="text-gray-400 font-normal">(optional)</span></label>
            <textarea
              name="description"
              value={form.description}
              onChange={handleChange}
              className="input resize-none"
              rows={3}
              placeholder="What was this expense for?"
            />
          </div>

          {/* Actions */}
          <div className="flex gap-3 pt-2">
            <Link to="/expenses" className="btn-secondary flex-1 text-center text-sm">
              Cancel
            </Link>
            <button type="submit" disabled={loading} className="btn-primary flex-1 text-sm">
              {loading ? 'Saving...' : isEdit ? 'Update Expense' : 'Add Expense'}
            </button>
          </div>
        </form>
      </div>
    </div>
  )
}
