import { useState, useEffect } from 'react'
import { getPrediction } from '../api/prediction'
import { getProfile, updateIncome } from '../api/profile'
import toast from 'react-hot-toast'

const TREND_CONFIG = {
  INCREASING: { label: 'Spending Increasing', color: 'text-red-500',   bg: 'bg-red-50 dark:bg-red-900/20',   icon: '📈' },
  DECREASING: { label: 'Spending Decreasing', color: 'text-green-500', bg: 'bg-green-50 dark:bg-green-900/20', icon: '📉' },
  STABLE:     { label: 'Spending Stable',     color: 'text-blue-500',  bg: 'bg-blue-50 dark:bg-blue-900/20',  icon: '➡️' },
}

export default function PredictionCard() {
  const [profile, setProfile]         = useState(null)
  const [result, setResult]           = useState(null)
  const [loading, setLoading]         = useState(true)
  const [editIncome, setEditIncome]   = useState(false)
  const [incomeInput, setIncomeInput] = useState('')
  const [savingIncome, setSavingIncome] = useState(false)

  useEffect(() => { loadAll() }, [])

  const loadAll = async () => {
    setLoading(true)
    try {
      const { data: prof } = await getProfile()
      setProfile(prof)
      setIncomeInput(prof.monthlyIncome || '')
      const { data: pred } = await getPrediction(0)
      setResult(pred)
    } catch {
      toast.error('Failed to load prediction')
    } finally {
      setLoading(false)
    }
  }

  const handleSaveIncome = async (e) => {
    e.preventDefault()
    if (!incomeInput || parseFloat(incomeInput) <= 0) {
      toast.error('Enter a valid income amount')
      return
    }
    setSavingIncome(true)
    try {
      const { data: prof } = await updateIncome(parseFloat(incomeInput))
      setProfile(prof)
      setEditIncome(false)
      toast.success('Monthly income saved!')
      const { data: pred } = await getPrediction(0)
      setResult(pred)
    } catch {
      toast.error('Failed to save income')
    } finally {
      setSavingIncome(false)
    }
  }

  const hasIncome = profile && Number(profile.monthlyIncome) > 0
  const trend     = result ? TREND_CONFIG[result.trend] || TREND_CONFIG.STABLE : null

  // Progress: how much of the month's income is already spent
  const spentPct = (result && hasIncome)
    ? Math.min((Number(result.spentThisMonth) / Number(result.monthlyIncome)) * 100, 100)
    : 0

  // Coverage bar: days balance covers vs days left in month
  const coveragePct = (result && result.daysLeftInMonth > 0)
    ? Math.min((result.daysLeft / result.daysLeftInMonth) * 100, 100)
    : 0

  return (
    <div className="card space-y-5">

      {/* ── Header ── */}
      <div className="flex items-center justify-between">
        <div className="flex items-center gap-3">
          <div className="p-2.5 bg-indigo-50 dark:bg-indigo-900/20 rounded-xl">
            <span className="text-2xl">🔮</span>
          </div>
          <div>
            <h2 className="text-lg font-semibold text-gray-900 dark:text-white">
              Monthly Survival Predictor
            </h2>
            <p className="text-xs text-gray-400 dark:text-gray-500">
              Will your balance last till month-end?
            </p>
          </div>
        </div>
        <button
          onClick={() => { setEditIncome(true); setIncomeInput(profile?.monthlyIncome || '') }}
          className="text-xs text-blue-500 hover:text-blue-600 font-medium flex items-center gap-1"
        >
          <svg className="w-3.5 h-3.5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2}
              d="M11 5H6a2 2 0 00-2 2v11a2 2 0 002 2h11a2 2 0 002-2v-5m-1.414-9.414a2 2 0 112.828 2.828L11.828 15H9v-2.828l8.586-8.586z" />
          </svg>
          {hasIncome ? 'Edit Income' : 'Set Income'}
        </button>
      </div>

      {/* ── Income setup prompt ── */}
      {!hasIncome && !editIncome && !loading && (
        <div className="bg-amber-50 dark:bg-amber-900/20 border border-amber-200 dark:border-amber-800 rounded-xl p-4 text-center">
          <p className="text-sm text-amber-700 dark:text-amber-400 font-medium mb-3">
            💡 Set your monthly income once — we'll predict if you'll survive the month automatically!
          </p>
          <button onClick={() => setEditIncome(true)} className="btn-primary text-sm">
            Set Monthly Income
          </button>
        </div>
      )}

      {/* ── Income edit form ── */}
      {editIncome && (
        <form onSubmit={handleSaveIncome}
          className="bg-gray-50 dark:bg-gray-700/40 rounded-xl p-4 space-y-3">
          <label className="label">Monthly Income ($)</label>
          <div className="flex gap-2">
            <div className="relative flex-1">
              <span className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-400 font-medium">$</span>
              <input
                type="number" value={incomeInput}
                onChange={(e) => setIncomeInput(e.target.value)}
                className="input pl-7" placeholder="e.g. 10200"
                min="1" step="0.01" autoFocus required
              />
            </div>
            <button type="submit" disabled={savingIncome} className="btn-primary whitespace-nowrap">
              {savingIncome ? 'Saving...' : 'Save'}
            </button>
            <button type="button" onClick={() => setEditIncome(false)} className="btn-secondary">
              Cancel
            </button>
          </div>
          <p className="text-xs text-gray-400">
            Your fixed monthly salary. We subtract this month's expenses automatically.
          </p>
        </form>
      )}

      {/* ── Loading ── */}
      {loading && (
        <div className="flex items-center justify-center h-32">
          <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-indigo-600" />
        </div>
      )}

      {/* ── Main content (income set) ── */}
      {!loading && result && hasIncome && (
        <div className="space-y-4">

          {/* Income / Spent / Remaining row */}
          <div className="grid grid-cols-3 gap-3 text-center">
            <div className="bg-green-50 dark:bg-green-900/20 rounded-xl p-3">
              <p className="text-xs text-gray-400 mb-0.5">Monthly Income</p>
              <p className="text-base font-bold text-green-600 dark:text-green-400">
                ${Number(result.monthlyIncome).toLocaleString('en-US', { minimumFractionDigits: 2 })}
              </p>
            </div>
            <div className="bg-red-50 dark:bg-red-900/20 rounded-xl p-3">
              <p className="text-xs text-gray-400 mb-0.5">Spent So Far</p>
              <p className="text-base font-bold text-red-500 dark:text-red-400">
                ${Number(result.spentThisMonth).toLocaleString('en-US', { minimumFractionDigits: 2 })}
              </p>
            </div>
            <div className="bg-blue-50 dark:bg-blue-900/20 rounded-xl p-3">
              <p className="text-xs text-gray-400 mb-0.5">Remaining</p>
              <p className="text-base font-bold text-blue-600 dark:text-blue-400">
                ${Number(result.currentBalance).toLocaleString('en-US', { minimumFractionDigits: 2 })}
              </p>
            </div>
          </div>

          {/* Income spent progress bar */}
          <div>
            <div className="flex justify-between text-xs text-gray-500 dark:text-gray-400 mb-1">
              <span>Income used this month</span>
              <span>{spentPct.toFixed(1)}%</span>
            </div>
            <div className="w-full bg-gray-200 dark:bg-gray-700 rounded-full h-2">
              <div
                className={`h-2 rounded-full transition-all duration-700 ${
                  spentPct >= 90 ? 'bg-red-500' : spentPct >= 70 ? 'bg-yellow-500' : 'bg-green-500'
                }`}
                style={{ width: `${spentPct}%` }}
              />
            </div>
          </div>

          {/* ── Survival verdict banner ── */}
          <div className={`rounded-xl p-4 text-center border ${
            result.canSurviveMonth
              ? 'bg-green-50 dark:bg-green-900/20 border-green-200 dark:border-green-800'
              : 'bg-red-50 dark:bg-red-900/20 border-red-200 dark:border-red-800'
          }`}>
            <div className="text-4xl mb-1">
              {result.canSurviveMonth ? '✅' : '🚨'}
            </div>
            <p className={`text-lg font-bold ${
              result.canSurviveMonth
                ? 'text-green-700 dark:text-green-400'
                : 'text-red-700 dark:text-red-400'
            }`}>
              {result.canSurviveMonth
                ? 'You will survive this month!'
                : 'You may run out before month-end!'}
            </p>

            {/* Days left — capped to this month */}
            <div className="mt-2 flex items-center justify-center gap-4 text-sm">
              <div>
                <span className="font-bold text-2xl text-gray-900 dark:text-white">
                  {result.daysLeft}
                </span>
                <span className="text-gray-500 dark:text-gray-400 ml-1">
                  / {result.daysLeftInMonth} days covered
                </span>
              </div>
            </div>

            {!result.canSurviveMonth && (
              <p className="text-xs text-red-600 dark:text-red-400 mt-1">
                Balance runs out on <strong>{result.runOutDate}</strong>
                {' '}({result.daysLeftInMonth - result.daysLeft} day{(result.daysLeftInMonth - result.daysLeft) !== 1 ? 's' : ''} short)
              </p>
            )}
          </div>

          {/* Month coverage bar */}
          <div>
            <div className="flex justify-between text-xs text-gray-500 dark:text-gray-400 mb-1">
              <span>Days your balance covers</span>
              <span>{result.daysLeft} / {result.daysLeftInMonth} days left this month</span>
            </div>
            <div className="w-full bg-gray-200 dark:bg-gray-700 rounded-full h-2.5">
              <div
                className={`h-2.5 rounded-full transition-all duration-700 ${
                  coveragePct < 50 ? 'bg-red-500' : coveragePct < 80 ? 'bg-yellow-500' : 'bg-green-500'
                }`}
                style={{ width: `${coveragePct}%` }}
              />
            </div>
          </div>

          {/* Stats grid */}
          <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
            <div className="bg-gray-50 dark:bg-gray-700/50 rounded-xl p-3 text-center">
              <p className="text-xs text-gray-400 mb-0.5">Avg Daily Spend</p>
              <p className="text-base font-bold text-gray-900 dark:text-white">
                ${Number(result.avgDailySpend).toFixed(2)}
              </p>
              <p className="text-xs text-gray-400">weighted</p>
            </div>
            <div className="bg-gray-50 dark:bg-gray-700/50 rounded-xl p-3 text-center">
              <p className="text-xs text-gray-400 mb-0.5">Safe Daily Limit</p>
              <p className={`text-base font-bold ${
                Number(result.avgDailySpend) > Number(result.safeDaily)
                  ? 'text-red-500' : 'text-green-600 dark:text-green-400'
              }`}>
                ${Number(result.safeDaily).toFixed(2)}
              </p>
              <p className="text-xs text-gray-400">to survive</p>
            </div>
            <div className="bg-gray-50 dark:bg-gray-700/50 rounded-xl p-3 text-center">
              <p className="text-xs text-gray-400 mb-0.5">Projected Total</p>
              <p className={`text-base font-bold ${
                Number(result.projectedMonthTotal) > Number(result.monthlyIncome)
                  ? 'text-red-500' : 'text-gray-900 dark:text-white'
              }`}>
                ${Number(result.projectedMonthTotal).toFixed(2)}
              </p>
              <p className="text-xs text-gray-400">by month-end</p>
            </div>
            <div className="bg-gray-50 dark:bg-gray-700/50 rounded-xl p-3 text-center">
              <p className="text-xs text-gray-400 mb-0.5">Days Left</p>
              <p className="text-base font-bold text-gray-900 dark:text-white">
                {result.daysLeftInMonth}
              </p>
              <p className="text-xs text-gray-400">in this month</p>
            </div>
          </div>

          {/* Overspend alert */}
          {Number(result.avgDailySpend) > Number(result.safeDaily) && (
            <div className="flex items-start gap-2 bg-orange-50 dark:bg-orange-900/20 border border-orange-200 dark:border-orange-800 rounded-xl p-3">
              <span className="text-lg">⚠️</span>
              <p className="text-sm text-orange-700 dark:text-orange-400">
                You're spending <strong>${Number(result.avgDailySpend).toFixed(2)}/day</strong> but
                your safe limit is <strong>${Number(result.safeDaily).toFixed(2)}/day</strong>.
                Reduce by <strong>${(Number(result.avgDailySpend) - Number(result.safeDaily)).toFixed(2)}/day</strong> to survive the month.
              </p>
            </div>
          )}

          {/* Trend badge */}
          {trend && (
            <div className={`flex items-center gap-3 rounded-xl p-3 ${trend.bg}`}>
              <span className="text-xl">{trend.icon}</span>
              <div>
                <p className={`text-sm font-semibold ${trend.color}`}>{trend.label}</p>
                {result.trendPercent !== 0 && (
                  <p className="text-xs text-gray-500 dark:text-gray-400">
                    {Math.abs(result.trendPercent)}% {result.trendPercent > 0 ? 'more' : 'less'} than earlier this month
                  </p>
                )}
              </div>
            </div>
          )}

          {/* Summary message */}
          <div className="bg-gray-50 dark:bg-gray-700/30 rounded-xl p-3">
            <p className="text-xs text-gray-500 dark:text-gray-400 leading-relaxed">
              {result.message}
            </p>
          </div>

          {/* Refresh */}
          <button onClick={loadAll}
            className="w-full btn-secondary text-sm flex items-center justify-center gap-2">
            <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2}
                d="M4 4v5h.582m15.356 2A8.001 8.001 0 004.582 9m0 0H9m11 11v-5h-.581m0 0a8.003 8.003 0 01-15.357-2m15.357 2H15" />
            </svg>
            Refresh
          </button>
        </div>
      )}
    </div>
  )
}
