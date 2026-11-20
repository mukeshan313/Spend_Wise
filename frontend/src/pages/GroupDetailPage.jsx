import { useEffect, useState } from 'react'
import { useParams, useNavigate } from 'react-router-dom'
import {
  getGroup, deleteGroup, inviteMember, acceptInvite, removeMember,
  getGroupExpenses, addGroupExpense, deleteGroupExpense,
  getGroupBudgets, saveGroupBudget,
} from '../api/groups'
import toast from 'react-hot-toast'
import { format } from 'date-fns'

const CATEGORIES = ['FOOD', 'TRAVEL', 'BILLS', 'SHOPPING', 'OTHERS']

export default function GroupDetailPage() {
  const { id } = useParams()
  const navigate = useNavigate()
  const groupId = Number(id)

  const [group, setGroup] = useState(null)
  const [expenses, setExpenses] = useState([])
  const [loading, setLoading] = useState(true)

  const currentMonth = format(new Date(), 'yyyy-MM')
  const [month, setMonth] = useState(currentMonth)
  const [budgets, setBudgets] = useState([])

  // Modals
  const [showInvite, setShowInvite] = useState(false)
  const [inviteEmail, setInviteEmail] = useState('')
  const [showExpense, setShowExpense] = useState(false)
  const [expForm, setExpForm] = useState({ amount: '', category: 'FOOD', date: format(new Date(), 'yyyy-MM-dd'), description: '' })
  const [showBudget, setShowBudget] = useState(false)
  const [budForm, setBudForm] = useState({ category: 'FOOD', limitAmount: '', month: currentMonth })
  const [saving, setSaving] = useState(false)

  const fetchAll = async () => {
    setLoading(true)
    try {
      const [g, e, b] = await Promise.all([
        getGroup(groupId),
        getGroupExpenses(groupId),
        getGroupBudgets(groupId, month),
      ])
      setGroup(g.data)
      setExpenses(e.data)
      setBudgets(b.data)
    } catch (err) {
      toast.error(err.response?.data?.message || 'Failed to load group')
      navigate('/groups')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { fetchAll() }, [month]) // eslint-disable-line

  const refreshBudgets = async () => {
    const { data } = await getGroupBudgets(groupId, month)
    setBudgets(data)
  }

  // ---- Members ----
  const handleInvite = async (e) => {
    e.preventDefault()
    setSaving(true)
    try {
      await inviteMember(groupId, inviteEmail)
      toast.success('Invitation sent')
      setShowInvite(false)
      setInviteEmail('')
      fetchAll()
    } catch (err) {
      toast.error(err.response?.data?.message || 'Failed to invite')
    } finally {
      setSaving(false)
    }
  }

  const handleRemove = async (memberId, memberName) => {
    if (!confirm(`Remove ${memberName} from the group?`)) return
    try {
      await removeMember(groupId, memberId)
      toast.success('Member removed')
      fetchAll()
    } catch (err) {
      toast.error(err.response?.data?.message || 'Failed to remove')
    }
  }

  const handleDeleteGroup = async () => {
    if (!confirm(`Delete the group "${group.name}"? This removes all shared data.`)) return
    try {
      await deleteGroup(groupId)
      toast.success('Group deleted')
      navigate('/groups')
    } catch (err) {
      toast.error(err.response?.data?.message || 'Failed to delete group')
    }
  }

  // ---- Shared expenses ----
  const handleAddExpense = async (e) => {
    e.preventDefault()
    setSaving(true)
    try {
      await addGroupExpense(groupId, { ...expForm, amount: parseFloat(expForm.amount) })
      toast.success('Shared expense added')
      setShowExpense(false)
      setExpForm({ amount: '', category: 'FOOD', date: format(new Date(), 'yyyy-MM-dd'), description: '' })
      fetchAll()
    } catch (err) {
      toast.error(err.response?.data?.message || 'Failed to add expense')
    } finally {
      setSaving(false)
    }
  }

  const handleDeleteExpense = async (expId) => {
    if (!confirm('Delete this shared expense?')) return
    try {
      await deleteGroupExpense(groupId, expId)
      toast.success('Expense deleted')
      fetchAll()
    } catch (err) {
      toast.error(err.response?.data?.message || 'Failed to delete')
    }
  }

  // ---- Shared budgets ----
  const handleSaveBudget = async (e) => {
    e.preventDefault()
    setSaving(true)
    try {
      await saveGroupBudget(groupId, { ...budForm, limitAmount: parseFloat(budForm.limitAmount) })
      toast.success('Budget saved')
      setShowBudget(false)
      setBudForm({ category: 'FOOD', limitAmount: '', month })
      refreshBudgets()
    } catch (err) {
      toast.error(err.response?.data?.message || 'Failed to save budget')
    } finally {
      setSaving(false)
    }
  }

  if (loading) {
    return (
      <div className="flex items-center justify-center h-48">
        <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-blue-600" />
      </div>
    )
  }

  if (!group) return null

  const isOwner = group.myRole === 'OWNER'
  const accepted = group.members.filter((m) => m.status === 'ACCEPTED')
  const pending = group.members.filter((m) => m.status === 'PENDING')

  return (
    <div className="space-y-5">
      {/* Header */}
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <button onClick={() => navigate('/groups')} className="text-sm text-gray-400 hover:text-gray-600 dark:hover:text-gray-300 mb-1 flex items-center gap-1">
            ← Back to groups
          </button>
          <h1 className="text-2xl font-bold text-gray-900 dark:text-white flex items-center gap-2">
            {group.name}
            {isOwner && (
              <span className="text-xs bg-blue-100 dark:bg-blue-900/30 text-blue-600 dark:text-blue-400 px-2 py-0.5 rounded-full font-medium">Owner</span>
            )}
          </h1>
          <p className="text-sm text-gray-500 dark:text-gray-400">Created by {group.createdBy} · {group.memberCount} members</p>
        </div>
        <div className="flex gap-2">
          <button onClick={() => setShowInvite(true)} className="btn-secondary text-sm">Invite member</button>
          {isOwner && (
            <button onClick={handleDeleteGroup} className="btn-danger text-sm">Delete group</button>
          )}
        </div>
      </div>

      {/* Members */}
      <div className="card">
        <h2 className="font-semibold text-gray-900 dark:text-white mb-3">Members</h2>
        <div className="space-y-2">
          {accepted.map((m) => (
            <div key={m.id} className="flex items-center justify-between p-2.5 rounded-lg bg-gray-50 dark:bg-gray-700/30">
              <div className="flex items-center gap-3">
                <div className="w-8 h-8 bg-blue-100 dark:bg-blue-900 rounded-full flex items-center justify-center">
                  <span className="text-blue-600 dark:text-blue-300 font-semibold text-sm">{m.name.charAt(0).toUpperCase()}</span>
                </div>
                <div>
                  <p className="text-sm font-medium text-gray-900 dark:text-white">{m.name}</p>
                  <p className="text-xs text-gray-500">{m.email} · {m.role === 'OWNER' ? 'Owner' : 'Member'}</p>
                </div>
              </div>
              {isOwner && m.role !== 'OWNER' && (
                <button onClick={() => handleRemove(m.id, m.name)} className="text-xs text-red-500 hover:underline">Remove</button>
              )}
            </div>
          ))}
        </div>
        {pending.length > 0 && (
          <div className="mt-4 pt-3 border-t border-gray-200 dark:border-gray-700">
            <p className="text-xs text-gray-400 mb-2">Pending invitations</p>
            <div className="space-y-1">
              {pending.map((m) => (
                <div key={m.id} className="flex items-center justify-between text-sm">
                  <span className="text-gray-600 dark:text-gray-300">{m.email}</span>
                  <span className="text-xs text-yellow-500">Awaiting response</span>
                </div>
              ))}
            </div>
          </div>
        )}
      </div>

      {/* Shared budgets */}
      <div className="card">
        <div className="flex flex-wrap items-center justify-between gap-3 mb-4">
          <h2 className="font-semibold text-gray-900 dark:text-white">Shared Budgets</h2>
          <div className="flex items-center gap-2">
            <input type="month" value={month} onChange={(e) => setMonth(e.target.value)} className="input text-sm w-auto" />
            <button onClick={() => { setBudForm({ category: 'FOOD', limitAmount: '', month }); setShowBudget(true) }} className="btn-primary text-sm">Set budget</button>
          </div>
        </div>
        {budgets.length === 0 ? (
          <p className="text-sm text-gray-400 py-4 text-center">No shared budgets set for {month}</p>
        ) : (
          <div className="space-y-3">
            {budgets.map((b) => {
              const pct = b.limitAmount > 0 ? Math.min((Number(b.spent) / Number(b.limitAmount)) * 100, 100) : 0
              const remaining = Number(b.limitAmount) - Number(b.spent)
              return (
                <div key={b.id} className={`p-3 rounded-lg border-l-4 ${b.exceeded ? 'border-l-red-500' : 'border-l-green-500'} bg-gray-50 dark:bg-gray-700/30`}>
                  <div className="flex justify-between text-sm mb-1">
                    <span className="font-medium text-gray-900 dark:text-white">{b.category}</span>
                    <span className={b.exceeded ? 'text-red-500' : 'text-green-500'}>
                      ₹{Number(b.spent).toFixed(2)} / ₹{Number(b.limitAmount).toFixed(2)}
                    </span>
                  </div>
                  <div className="w-full bg-gray-200 dark:bg-gray-700 rounded-full h-2">
                    <div className={`h-2 rounded-full ${b.exceeded ? 'bg-red-500' : 'bg-green-500'}`} style={{ width: `${pct}%` }} />
                  </div>
                  <p className="text-xs mt-1 text-right text-gray-400">
                    {b.exceeded ? `₹${Math.abs(remaining).toFixed(2)} over` : `₹${remaining.toFixed(2)} left`} · {pct.toFixed(0)}%
                  </p>
                </div>
              )
            })}
          </div>
        )}
      </div>

      {/* Shared expenses */}
      <div className="card">
        <div className="flex items-center justify-between mb-4">
          <h2 className="font-semibold text-gray-900 dark:text-white">Shared Expenses</h2>
          <button onClick={() => setShowExpense(true)} className="btn-primary text-sm">Add expense</button>
        </div>
        {expenses.length === 0 ? (
          <p className="text-sm text-gray-400 py-4 text-center">No shared expenses yet</p>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead>
                <tr className="border-b border-gray-200 dark:border-gray-700">
                  <th className="text-left py-2 font-medium text-gray-500">Date</th>
                  <th className="text-left py-2 font-medium text-gray-500">Category</th>
                  <th className="text-right py-2 font-medium text-gray-500">Amount</th>
                  <th className="text-left py-2 font-medium text-gray-500">Paid by</th>
                  <th className="text-left py-2 font-medium text-gray-500">Description</th>
                  <th className="py-2"></th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-100 dark:divide-gray-700">
                {expenses.map((e) => (
                  <tr key={e.id}>
                    <td className="py-2 text-gray-500">{format(new Date(e.date), 'MMM dd')}</td>
                    <td className="py-2 text-gray-900 dark:text-white">{e.category}</td>
                    <td className="py-2 text-right font-semibold text-gray-900 dark:text-white">₹{Number(e.amount).toFixed(2)}</td>
                    <td className="py-2 text-gray-500">{e.paidByName}</td>
                    <td className="py-2 text-gray-500">{e.description || '—'}</td>
                    <td className="py-2 text-right">
                      <button onClick={() => handleDeleteExpense(e.id)} className="text-xs text-red-500 hover:underline">Delete</button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {/* Invite modal */}
      {showInvite && (
        <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 px-4">
          <div className="card max-w-sm w-full">
            <h3 className="text-lg font-semibold text-gray-900 dark:text-white mb-4">Invite member</h3>
            <form onSubmit={handleInvite} className="space-y-4">
              <div>
                <label className="label">Email address</label>
                <input type="email" value={inviteEmail} onChange={(e) => setInviteEmail(e.target.value)} className="input" placeholder="friend@email.com" required autoFocus />
                <p className="text-xs text-gray-400 mt-1">They must be a registered CashCompass user.</p>
              </div>
              <div className="flex gap-3 pt-2">
                <button type="button" onClick={() => setShowInvite(false)} className="btn-secondary flex-1 text-sm">Cancel</button>
                <button type="submit" disabled={saving} className="btn-primary flex-1 text-sm">{saving ? 'Sending...' : 'Send invite'}</button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Add shared expense modal */}
      {showExpense && (
        <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 px-4">
          <div className="card max-w-sm w-full">
            <h3 className="text-lg font-semibold text-gray-900 dark:text-white mb-4">Add shared expense</h3>
            <form onSubmit={handleAddExpense} className="space-y-3">
              <div>
                <label className="label">Amount (₹)</label>
                <input type="number" value={expForm.amount} onChange={(e) => setExpForm({ ...expForm, amount: e.target.value })} className="input" placeholder="0.00" step="0.01" min="1" required autoFocus />
              </div>
              <div>
                <label className="label">Category</label>
                <select value={expForm.category} onChange={(e) => setExpForm({ ...expForm, category: e.target.value })} className="input">
                  {CATEGORIES.map((c) => <option key={c} value={c}>{c}</option>)}
                </select>
              </div>
              <div>
                <label className="label">Date</label>
                <input type="date" value={expForm.date} onChange={(e) => setExpForm({ ...expForm, date: e.target.value })} className="input" required />
              </div>
              <div>
                <label className="label">Description (optional)</label>
                <input type="text" value={expForm.description} onChange={(e) => setExpForm({ ...expForm, description: e.target.value })} className="input" placeholder="What was it for?" />
              </div>
              <div className="flex gap-3 pt-2">
                <button type="button" onClick={() => setShowExpense(false)} className="btn-secondary flex-1 text-sm">Cancel</button>
                <button type="submit" disabled={saving} className="btn-primary flex-1 text-sm">{saving ? 'Adding...' : 'Add expense'}</button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Set shared budget modal */}
      {showBudget && (
        <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 px-4">
          <div className="card max-w-sm w-full">
            <h3 className="text-lg font-semibold text-gray-900 dark:text-white mb-4">Set shared budget</h3>
            <form onSubmit={handleSaveBudget} className="space-y-3">
              <div>
                <label className="label">Category</label>
                <select value={budForm.category} onChange={(e) => setBudForm({ ...budForm, category: e.target.value })} className="input">
                  {CATEGORIES.map((c) => <option key={c} value={c}>{c}</option>)}
                </select>
              </div>
              <div>
                <label className="label">Monthly limit (₹)</label>
                <input type="number" value={budForm.limitAmount} onChange={(e) => setBudForm({ ...budForm, limitAmount: e.target.value })} className="input" placeholder="0.00" step="0.01" min="1" required autoFocus />
              </div>
              <div>
                <label className="label">Month</label>
                <input type="month" value={budForm.month} onChange={(e) => setBudForm({ ...budForm, month: e.target.value })} className="input" required />
              </div>
              <div className="flex gap-3 pt-2">
                <button type="button" onClick={() => setShowBudget(false)} className="btn-secondary flex-1 text-sm">Cancel</button>
                <button type="submit" disabled={saving} className="btn-primary flex-1 text-sm">{saving ? 'Saving...' : 'Save budget'}</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  )
}
