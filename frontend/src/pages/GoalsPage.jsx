import { useEffect, useState } from 'react'
import {
  getGoals, createGoal, updateGoal, deleteGoal,
  contribute, getContributions,
} from '../api/goals'
import toast from 'react-hot-toast'
import { format } from 'date-fns'

export default function GoalsPage() {
  const [goals, setGoals] = useState([])
  const [loading, setLoading] = useState(true)

  // Goal form modal
  const [showGoalForm, setShowGoalForm] = useState(false)
  const [editingGoal, setEditingGoal] = useState(null)
  const [goalForm, setGoalForm] = useState({ title: '', targetAmount: '', targetDate: '', notes: '' })
  const [savingGoal, setSavingGoal] = useState(false)

  // Contribution modal
  const [contribGoal, setContribGoal] = useState(null)
  const [contribType, setContribType] = useState('ADD')
  const [contribAmount, setContribAmount] = useState('')
  const [contribNote, setContribNote] = useState('')
  const [contributions, setContributions] = useState([])
  const [savingContrib, setSavingContrib] = useState(false)

  const fetchGoals = async () => {
    setLoading(true)
    try {
      const { data } = await getGoals()
      setGoals(data)
    } catch {
      toast.error('Failed to load goals')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { fetchGoals() }, [])

  const totalTarget = goals.reduce((s, g) => s + Number(g.targetAmount), 0)
  const totalSaved = goals.reduce((s, g) => s + Number(g.savedAmount), 0)
  const completedCount = goals.filter((g) => g.completed).length
  const overallPct = totalTarget > 0 ? Math.min((totalSaved / totalTarget) * 100, 100) : 0

  // ---- Goal create / edit ----
  const openAddGoal = () => {
    setEditingGoal(null)
    setGoalForm({ title: '', targetAmount: '', targetDate: '', notes: '' })
    setShowGoalForm(true)
  }

  const openEditGoal = (goal) => {
    setEditingGoal(goal)
    setGoalForm({
      title: goal.title,
      targetAmount: goal.targetAmount,
      targetDate: goal.targetDate || '',
      notes: goal.notes || '',
    })
    setShowGoalForm(true)
  }

  const handleGoalSubmit = async (e) => {
    e.preventDefault()
    setSavingGoal(true)
    try {
      const payload = {
        title: goalForm.title,
        targetAmount: parseFloat(goalForm.targetAmount),
        targetDate: goalForm.targetDate || null,
        notes: goalForm.notes || null,
      }
      if (editingGoal) {
        await updateGoal(editingGoal.id, payload)
        toast.success('Goal updated')
      } else {
        await createGoal(payload)
        toast.success('Goal created')
      }
      setShowGoalForm(false)
      fetchGoals()
    } catch (err) {
      toast.error(err.response?.data?.message || 'Failed to save goal')
    } finally {
      setSavingGoal(false)
    }
  }

  const handleDeleteGoal = async (id) => {
    if (!confirm('Delete this goal and all its contributions?')) return
    try {
      await deleteGoal(id)
      toast.success('Goal deleted')
      fetchGoals()
    } catch (err) {
      toast.error(err.response?.data?.message || 'Failed to delete goal')
    }
  }

  // ---- Contributions ----
  const openContribute = async (goal) => {
    setContribGoal(goal)
    setContribType('ADD')
    setContribAmount('')
    setContribNote('')
    try {
      const { data } = await getContributions(goal.id)
      setContributions(data)
    } catch {
      setContributions([])
    }
  }

  const handleContribSubmit = async (e) => {
    e.preventDefault()
    setSavingContrib(true)
    try {
      const { data } = await contribute(contribGoal.id, {
        amount: parseFloat(contribAmount),
        type: contribType,
        note: contribNote || null,
      })
      toast.success(contribType === 'ADD' ? 'Money added' : 'Withdrawn from goal')
      setContribGoal(data) // update the open goal with refreshed totals
      const { data: hist } = await getContributions(data.id)
      setContributions(hist)
      setContribAmount('')
      setContribNote('')
      fetchGoals()
    } catch (err) {
      toast.error(err.response?.data?.message || 'Failed to save contribution')
    } finally {
      setSavingContrib(false)
    }
  }

  return (
    <div className="space-y-5">
      {/* Header */}
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-gray-900 dark:text-white">Savings Goals</h1>
          <p className="text-sm text-gray-500 dark:text-gray-400">Set targets and track your progress</p>
        </div>
        <button onClick={openAddGoal} className="btn-primary text-sm flex items-center gap-2">
          <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 4v16m8-8H4" />
          </svg>
          Add Goal
        </button>
      </div>

      {/* Summary cards */}
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        <div className="card text-center">
          <p className="text-sm text-gray-500 dark:text-gray-400">Total Target</p>
          <p className="text-2xl font-bold text-gray-900 dark:text-white mt-1">₹{totalTarget.toFixed(2)}</p>
        </div>
        <div className="card text-center">
          <p className="text-sm text-gray-500 dark:text-gray-400">Total Saved</p>
          <p className="text-2xl font-bold text-green-500 mt-1">₹{totalSaved.toFixed(2)}</p>
        </div>
        <div className="card text-center">
          <p className="text-sm text-gray-500 dark:text-gray-400">Overall Progress</p>
          <p className="text-2xl font-bold text-blue-600 dark:text-blue-400 mt-1">{overallPct.toFixed(0)}%</p>
        </div>
        <div className="card text-center">
          <p className="text-sm text-gray-500 dark:text-gray-400">Completed</p>
          <p className="text-2xl font-bold mt-1 text-gray-900 dark:text-white">
            {completedCount}/{goals.length}
          </p>
        </div>
      </div>

      {/* Goals grid */}
      {loading ? (
        <div className="flex items-center justify-center h-48">
          <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-blue-600" />
        </div>
      ) : goals.length === 0 ? (
        <div className="card flex flex-col items-center justify-center py-16 text-gray-400">
          <span className="text-5xl mb-3">🎯</span>
          <p className="font-medium">No savings goals yet</p>
          <button onClick={openAddGoal} className="text-blue-500 text-sm mt-2 hover:underline">
            Create your first goal
          </button>
        </div>
      ) : (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
          {goals.map((goal) => (
            <div
              key={goal.id}
              className={`card border-l-4 ${goal.completed ? 'border-l-green-500' : 'border-l-blue-500'}`}
            >
              <div className="flex items-start justify-between mb-2">
                <div>
                  <h3 className="font-semibold text-gray-900 dark:text-white">{goal.title}</h3>
                  {goal.targetDate && (
                    <p className="text-xs text-gray-400 dark:text-gray-500 mt-0.5">
                      Target: {format(new Date(goal.targetDate), 'MMM dd, yyyy')}
                      {goal.daysRemaining !== null && (
                        <span className="ml-2">
                          {goal.daysRemaining >= 0
                            ? `(${goal.daysRemaining} days left)`
                            : `(${Math.abs(goal.daysRemaining)} days overdue)`}
                        </span>
                      )}
                    </p>
                  )}
                </div>
                {goal.completed && (
                  <span className="text-xs bg-green-100 dark:bg-green-900/30 text-green-600 dark:text-green-400 px-2 py-0.5 rounded-full font-medium whitespace-nowrap">
                    ✓ Done
                  </span>
                )}
              </div>

              {/* Progress bar */}
              <div className="mb-3">
                <div className="flex justify-between text-xs text-gray-500 dark:text-gray-400 mb-1">
                  <span>₹{Number(goal.savedAmount).toFixed(2)} saved</span>
                  <span>₹{Number(goal.targetAmount).toFixed(2)} target</span>
                </div>
                <div className="w-full bg-gray-200 dark:bg-gray-700 rounded-full h-2.5">
                  <div
                    className={`h-2.5 rounded-full transition-all ${goal.completed ? 'bg-green-500' : 'bg-blue-500'}`}
                    style={{ width: `${goal.progressPct}%` }}
                  />
                </div>
                <div className="text-xs mt-1 text-right text-blue-500 font-medium">
                  {goal.progressPct.toFixed(0)}% • ₹{Number(goal.remaining).toFixed(2)} to go
                </div>
              </div>

              {goal.notes && (
                <p className="text-xs text-gray-500 dark:text-gray-400 mb-3 line-clamp-2">{goal.notes}</p>
              )}

              {/* Actions */}
              <div className="flex gap-2">
                <button
                  onClick={() => openContribute(goal)}
                  className="btn-primary flex-1 text-xs py-1.5"
                >
                  {goal.completed ? 'Adjust' : 'Add Money'}
                </button>
                <button
                  onClick={() => openEditGoal(goal)}
                  className="btn-secondary text-xs py-1.5 px-2"
                  title="Edit"
                >
                  ✎
                </button>
                <button
                  onClick={() => handleDeleteGoal(goal.id)}
                  className="btn-danger text-xs py-1.5 px-2"
                  title="Delete"
                >
                  🗑
                </button>
              </div>
            </div>
          ))}
        </div>
      )}

      {/* Add / edit goal modal */}
      {showGoalForm && (
        <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 px-4">
          <div className="card max-w-sm w-full">
            <h3 className="text-lg font-semibold text-gray-900 dark:text-white mb-4">
              {editingGoal ? 'Edit Goal' : 'New Savings Goal'}
            </h3>
            <form onSubmit={handleGoalSubmit} className="space-y-4">
              <div>
                <label className="label">Goal Title</label>
                <input
                  type="text"
                  value={goalForm.title}
                  onChange={(e) => setGoalForm({ ...goalForm, title: e.target.value })}
                  className="input"
                  placeholder="e.g. Trip to Goa"
                  required
                />
              </div>
              <div>
                <label className="label">Target Amount (₹)</label>
                <input
                  type="number"
                  value={goalForm.targetAmount}
                  onChange={(e) => setGoalForm({ ...goalForm, targetAmount: e.target.value })}
                  className="input"
                  placeholder="20000"
                  step="0.01"
                  min="1"
                  required
                />
              </div>
              <div>
                <label className="label">Target Date (optional)</label>
                <input
                  type="date"
                  value={goalForm.targetDate}
                  onChange={(e) => setGoalForm({ ...goalForm, targetDate: e.target.value })}
                  className="input"
                />
              </div>
              <div>
                <label className="label">Notes (optional)</label>
                <textarea
                  value={goalForm.notes}
                  onChange={(e) => setGoalForm({ ...goalForm, notes: e.target.value })}
                  className="input"
                  placeholder="Why are you saving?"
                  rows={2}
                />
              </div>
              <div className="flex gap-3 pt-2">
                <button type="button" onClick={() => setShowGoalForm(false)} className="btn-secondary flex-1 text-sm">
                  Cancel
                </button>
                <button type="submit" disabled={savingGoal} className="btn-primary flex-1 text-sm">
                  {savingGoal ? 'Saving...' : editingGoal ? 'Update' : 'Create Goal'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Contribute modal */}
      {contribGoal && (
        <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 px-4">
          <div className="card max-w-md w-full max-h-[90vh] overflow-y-auto">
            <h3 className="text-lg font-semibold text-gray-900 dark:text-white mb-1">
              {contribGoal.title}
            </h3>
            <p className="text-xs text-gray-500 dark:text-gray-400 mb-4">
              Saved ₹{Number(contribGoal.savedAmount).toFixed(2)} of ₹{Number(contribGoal.targetAmount).toFixed(2)}
            </p>

            <form onSubmit={handleContribSubmit} className="space-y-3 mb-5">
              <div className="flex gap-2">
                <button
                  type="button"
                  onClick={() => setContribType('ADD')}
                  className={`flex-1 py-2 rounded-lg text-sm font-medium transition-colors ${
                    contribType === 'ADD'
                      ? 'bg-green-600 text-white'
                      : 'bg-gray-200 dark:bg-gray-700 text-gray-700 dark:text-gray-300'
                  }`}
                >
                  + Add Money
                </button>
                <button
                  type="button"
                  onClick={() => setContribType('WITHDRAW')}
                  className={`flex-1 py-2 rounded-lg text-sm font-medium transition-colors ${
                    contribType === 'WITHDRAW'
                      ? 'bg-red-500 text-white'
                      : 'bg-gray-200 dark:bg-gray-700 text-gray-700 dark:text-gray-300'
                  }`}
                >
                  − Withdraw
                </button>
              </div>
              <div>
                <label className="label">Amount (₹)</label>
                <input
                  type="number"
                  value={contribAmount}
                  onChange={(e) => setContribAmount(e.target.value)}
                  className="input"
                  placeholder="1000"
                  step="0.01"
                  min="0.01"
                  required
                  autoFocus
                />
              </div>
              <div>
                <label className="label">Note (optional)</label>
                <input
                  type="text"
                  value={contribNote}
                  onChange={(e) => setContribNote(e.target.value)}
                  className="input"
                  placeholder="Monthly deposit"
                />
              </div>
              <div className="flex gap-3 pt-1">
                <button type="button" onClick={() => setContribGoal(null)} className="btn-secondary flex-1 text-sm">
                  Close
                </button>
                <button type="submit" disabled={savingContrib} className="btn-primary flex-1 text-sm">
                  {savingContrib ? 'Saving...' : contribType === 'ADD' ? 'Add Money' : 'Withdraw'}
                </button>
              </div>
            </form>

            {/* Contribution history */}
            <div className="border-t border-gray-200 dark:border-gray-700 pt-4">
              <h4 className="text-sm font-semibold text-gray-700 dark:text-gray-300 mb-2">History</h4>
              {contributions.length === 0 ? (
                <p className="text-xs text-gray-400">No contributions yet</p>
              ) : (
                <div className="space-y-2 max-h-48 overflow-y-auto">
                  {contributions.map((c) => (
                    <div key={c.id} className="flex items-center justify-between text-sm py-1.5 border-b border-gray-100 dark:border-gray-700/50 last:border-0">
                      <div>
                        <span className={c.type === 'ADD' ? 'text-green-500 font-medium' : 'text-red-500 font-medium'}>
                          {c.type === 'ADD' ? '+' : '−'} ₹{Number(c.amount).toFixed(2)}
                        </span>
                        {c.note && <span className="text-gray-400 dark:text-gray-500 ml-2 text-xs">{c.note}</span>}
                      </div>
                      <span className="text-xs text-gray-400">
                        {format(new Date(c.createdAt), 'MMM dd, yyyy')}
                      </span>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>
        </div>
      )}
    </div>
  )
}
