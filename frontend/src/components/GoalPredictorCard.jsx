import { useState, useMemo } from 'react'

// ── Pure calculation helpers ──────────────────────────────────────────────

function daysUntil(dateStr) {
  if (!dateStr) return null
  const diff = new Date(dateStr).setHours(0, 0, 0, 0) - new Date().setHours(0, 0, 0, 0)
  return Math.ceil(diff / 86400000)
}

function weeksUntil(days) {
  return days !== null ? (days / 7) : null
}

function monthsUntil(days) {
  return days !== null ? (days / 30.44) : null
}

/**
 * Core predictor — returns null if inputs are incomplete,
 * otherwise returns the full analysis object.
 */
function compute({ goalName, targetAmount, currentSavings, targetDate, monthlyIncome, monthlyExpenses }) {
  const target   = parseFloat(targetAmount)
  const saved    = parseFloat(currentSavings) || 0
  const income   = parseFloat(monthlyIncome)  || 0
  const expenses = parseFloat(monthlyExpenses)|| 0

  if (!goalName || !target || target <= 0 || !targetDate) return null

  const remaining = Math.max(target - saved, 0)
  const progress  = target > 0 ? Math.min((saved / target) * 100, 100) : 0
  const days      = daysUntil(targetDate)

  if (days === null) return null

  // Monthly surplus (what's left after expenses)
  const monthlySurplus = income - expenses  // can be negative = overspending
  const dailySurplus   = monthlySurplus / 30.44
  const weeklySurplus  = monthlySurplus / 4.33

  // Required savings rates to meet the goal in time
  const reqMonthly = days > 0 ? remaining / monthsUntil(days) : Infinity
  const reqWeekly  = days > 0 ? remaining / weeksUntil(days)  : Infinity
  const reqDaily   = days > 0 ? remaining / days               : Infinity

  // Can they afford the required monthly saving from surplus?
  const canAfford         = income > 0 && monthlySurplus >= reqMonthly
  const shortfallMonthly  = canAfford ? 0 : reqMonthly - monthlySurplus

  // Recommended daily spending limit = daily surplus minus daily required saving
  const dailyRequiredSaving  = reqDaily
  const recommendedDailySpend = income > 0
    ? Math.max((monthlySurplus / 30.44) - dailyRequiredSaving, 0)
    : null

  // Estimated completion date if saving at current surplus rate
  let estimatedCompletionDate = null
  if (monthlySurplus > 0 && remaining > 0) {
    const monthsNeeded = remaining / monthlySurplus
    const estDate = new Date()
    estDate.setDate(estDate.getDate() + Math.ceil(monthsNeeded * 30.44))
    estimatedCompletionDate = estDate.toLocaleDateString('en-IN', {
      day: 'numeric', month: 'short', year: 'numeric',
    })
  } else if (remaining <= 0) {
    estimatedCompletionDate = 'Already achieved!'
  }

  // Will they make it by target date at current saving rate?
  const projectedSavedByTarget = saved + (monthlySurplus > 0
    ? monthlySurplus * Math.max(monthsUntil(days), 0)
    : 0)
  const willMeetTarget = projectedSavedByTarget >= target

  // Smart suggestion text
  let suggestion = ''
  if (remaining <= 0) {
    suggestion = `🎉 Congratulations! You've already reached your "${goalName}" goal!`
  } else if (days < 0) {
    suggestion = `⏰ Target date has passed. Reset a new target date to continue tracking.`
  } else if (income <= 0) {
    suggestion = `💡 Enter your monthly income to get personalised saving suggestions.`
  } else if (!canAfford) {
    suggestion = `⚠️ Your current surplus (₹${fmt(monthlySurplus)}/mo) is not enough. ` +
      `You need ₹${fmt(reqMonthly)}/mo. Try reducing expenses by ₹${fmt(shortfallMonthly)}/mo.`
  } else {
    const dailySpendTip = recommendedDailySpend !== null && recommendedDailySpend > 0
      ? ` Spend no more than ₹${fmt(recommendedDailySpend)} daily.`
      : ''
    suggestion = `✅ Save ₹${fmt(reqMonthly)}/month (₹${fmt(reqDaily)}/day) to reach "${goalName}" by ${
      new Date(targetDate).toLocaleDateString('en-IN', { day: 'numeric', month: 'short', year: 'numeric' })
    }.${dailySpendTip}`
  }

  return {
    remaining,
    progress,
    days,
    reqDaily,
    reqWeekly,
    reqMonthly,
    monthlySurplus,
    recommendedDailySpend,
    canAfford,
    shortfallMonthly,
    willMeetTarget,
    estimatedCompletionDate,
    suggestion,
    isAlreadyDone: remaining <= 0,
    isExpired:     days < 0,
  }
}

function fmt(n) {
  if (!isFinite(n) || isNaN(n)) return '—'
  return Number(n).toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

// ── Sub-components (reuse exact same card/stat style as PredictionCard) ──

function InfoRow({ label, value, sub, valueColor = 'text-gray-900 dark:text-white' }) {
  return (
    <div className="bg-gray-50 dark:bg-gray-700/50 rounded-xl p-3 text-center">
      <p className="text-xs text-gray-400 mb-0.5">{label}</p>
      <p className={`text-base font-bold ${valueColor}`}>{value}</p>
      {sub && <p className="text-xs text-gray-400">{sub}</p>}
    </div>
  )
}

// ── Main component ────────────────────────────────────────────────────────

const EMPTY = {
  goalName: '',
  targetAmount: '',
  currentSavings: '',
  targetDate: '',
  monthlyIncome: '',
  monthlyExpenses: '',
}

export default function GoalPredictorCard() {
  const [inputs, setInputs] = useState(EMPTY)
  const [collapsed, setCollapsed] = useState(false)

  const set = (key) => (e) => setInputs((prev) => ({ ...prev, [key]: e.target.value }))

  const result = useMemo(() => compute(inputs), [inputs])

  const hasResult   = result !== null
  const progressPct = hasResult ? result.progress : 0

  // Colour palette mirrors PredictionCard exactly
  const verdictOk = hasResult && (result.willMeetTarget || result.isAlreadyDone)

  return (
    <div className="card space-y-5">

      {/* ── Header (matches PredictionCard style) ─�� */}
      <div className="flex items-center justify-between">
        <div className="flex items-center gap-3">
          <div className="p-2.5 bg-emerald-50 dark:bg-emerald-900/20 rounded-xl">
            <span className="text-2xl">🎯</span>
          </div>
          <div>
            <h2 className="text-lg font-semibold text-gray-900 dark:text-white">
              Goal-Based Savings Predictor
            </h2>
            <p className="text-xs text-gray-400 dark:text-gray-500">
              How much must you save each day to hit your goal?
            </p>
          </div>
        </div>
        <button
          onClick={() => setCollapsed((c) => !c)}
          className="text-xs text-blue-500 hover:text-blue-600 font-medium flex items-center gap-1"
        >
          {collapsed ? 'Expand ▼' : 'Collapse ▲'}
        </button>
      </div>

      {!collapsed && (
        <>
          {/* ── Input form ── */}
          <div className="bg-gray-50 dark:bg-gray-700/40 rounded-xl p-4 space-y-4">
            <p className="text-xs font-medium text-gray-500 dark:text-gray-400 uppercase tracking-wide">
              Enter your goal details — calculations update instantly
            </p>

            {/* Row 1: Goal Name + Target Amount */}
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              <div>
                <label className="label">Goal Name</label>
                <input
                  type="text"
                  value={inputs.goalName}
                  onChange={set('goalName')}
                  className="input"
                  placeholder="e.g. Trip to Goa"
                />
              </div>
              <div>
                <label className="label">Target Amount (₹)</label>
                <div className="relative">
                  <span className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-400 font-medium text-sm">₹</span>
                  <input
                    type="number" value={inputs.targetAmount} onChange={set('targetAmount')}
                    className="input pl-7" placeholder="20000" min="1" step="1"
                  />
                </div>
              </div>
            </div>

            {/* Row 2: Current Savings + Target Date */}
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              <div>
                <label className="label">Current Savings (₹)</label>
                <div className="relative">
                  <span className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-400 font-medium text-sm">₹</span>
                  <input
                    type="number" value={inputs.currentSavings} onChange={set('currentSavings')}
                    className="input pl-7" placeholder="5000" min="0" step="1"
                  />
                </div>
              </div>
              <div>
                <label className="label">Target Date</label>
                <input
                  type="date" value={inputs.targetDate} onChange={set('targetDate')}
                  className="input"
                  min={new Date().toISOString().split('T')[0]}
                />
              </div>
            </div>

            {/* Row 3: Monthly Income + Monthly Expenses */}
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              <div>
                <label className="label">Monthly Income (₹)</label>
                <div className="relative">
                  <span className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-400 font-medium text-sm">₹</span>
                  <input
                    type="number" value={inputs.monthlyIncome} onChange={set('monthlyIncome')}
                    className="input pl-7" placeholder="30000" min="0" step="1"
                  />
                </div>
              </div>
              <div>
                <label className="label">Monthly Expenses (₹)</label>
                <div className="relative">
                  <span className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-400 font-medium text-sm">₹</span>
                  <input
                    type="number" value={inputs.monthlyExpenses} onChange={set('monthlyExpenses')}
                    className="input pl-7" placeholder="20000" min="0" step="1"
                  />
                </div>
              </div>
            </div>

            {/* Reset */}
            <div className="text-right">
              <button
                type="button"
                onClick={() => setInputs(EMPTY)}
                className="text-xs text-gray-400 hover:text-red-500 transition-colors"
              >
                Reset ✕
              </button>
            </div>
          </div>

          {/* ── Placeholder (inputs incomplete) ── */}
          {!hasResult && (
            <div className="bg-blue-50 dark:bg-blue-900/20 border border-blue-200 dark:border-blue-800 rounded-xl p-4 text-center">
              <span className="text-3xl">🎯</span>
              <p className="text-sm text-blue-700 dark:text-blue-400 font-medium mt-2">
                Fill in Goal Name, Target Amount, and Target Date to see your savings plan
              </p>
            </div>
          )}

          {/* ── Results ── */}
          {hasResult && (
            <div className="space-y-4">

              {/* Savings progress bar */}
              <div>
                <div className="flex justify-between text-xs text-gray-500 dark:text-gray-400 mb-1">
                  <span>Savings progress — ₹{fmt(parseFloat(inputs.currentSavings) || 0)} saved</span>
                  <span>{progressPct.toFixed(1)}%</span>
                </div>
                <div className="w-full bg-gray-200 dark:bg-gray-700 rounded-full h-2.5">
                  <div
                    className={`h-2.5 rounded-full transition-all duration-700 ${
                      result.isAlreadyDone
                        ? 'bg-green-500'
                        : progressPct >= 75 ? 'bg-emerald-500'
                        : progressPct >= 40 ? 'bg-blue-500'
                        : 'bg-indigo-400'
                    }`}
                    style={{ width: `${progressPct}%` }}
                  />
                </div>
                <div className="flex justify-between text-xs mt-1 text-gray-400">
                  <span>₹0</span>
                  <span className="text-gray-500 dark:text-gray-400 font-medium">
                    ₹{fmt(parseFloat(inputs.targetAmount))} target
                  </span>
                </div>
              </div>

              {/* Remaining + days left */}
              <div className="grid grid-cols-2 gap-3">
                <InfoRow
                  label="Amount Remaining"
                  value={`₹${fmt(result.remaining)}`}
                  sub="to reach goal"
                  valueColor={result.isAlreadyDone ? 'text-green-500' : 'text-indigo-600 dark:text-indigo-400'}
                />
                <InfoRow
                  label="Days Remaining"
                  value={result.isExpired ? 'Expired' : result.days}
                  sub={result.isExpired ? 'Set a new date' : 'until target date'}
                  valueColor={result.isExpired || result.days < 10 ? 'text-red-500' : 'text-gray-900 dark:text-white'}
                />
              </div>

              {/* Required savings rate — 3 columns */}
              {!result.isAlreadyDone && !result.isExpired && (
                <div className="grid grid-cols-3 gap-3">
                  <InfoRow
                    label="Save Daily"
                    value={`₹${fmt(result.reqDaily)}`}
                    sub="per day"
                    valueColor={result.canAfford ? 'text-emerald-600 dark:text-emerald-400' : 'text-red-500'}
                  />
                  <InfoRow
                    label="Save Weekly"
                    value={`₹${fmt(result.reqWeekly)}`}
                    sub="per week"
                    valueColor={result.canAfford ? 'text-emerald-600 dark:text-emerald-400' : 'text-red-500'}
                  />
                  <InfoRow
                    label="Save Monthly"
                    value={`₹${fmt(result.reqMonthly)}`}
                    sub="per month"
                    valueColor={result.canAfford ? 'text-emerald-600 dark:text-emerald-400' : 'text-red-500'}
                  />
                </div>
              )}

              {/* Recommended daily spend limit */}
              {result.recommendedDailySpend !== null && !result.isAlreadyDone && !result.isExpired && (
                <div className="grid grid-cols-2 gap-3">
                  <InfoRow
                    label="Monthly Surplus"
                    value={`₹${fmt(result.monthlySurplus)}`}
                    sub="income − expenses"
                    valueColor={result.monthlySurplus >= 0 ? 'text-green-600 dark:text-green-400' : 'text-red-500'}
                  />
                  <InfoRow
                    label="Daily Spend Limit"
                    value={result.recommendedDailySpend > 0 ? `₹${fmt(result.recommendedDailySpend)}` : '₹0'}
                    sub="after saving"
                    valueColor={result.recommendedDailySpend > 0 ? 'text-blue-600 dark:text-blue-400' : 'text-red-500'}
                  />
                </div>
              )}

              {/* Estimated completion date */}
              {result.estimatedCompletionDate && !result.isAlreadyDone && (
                <div className="bg-gray-50 dark:bg-gray-700/40 rounded-xl p-3 flex items-center justify-between">
                  <div>
                    <p className="text-xs text-gray-400">Estimated completion (at current surplus)</p>
                    <p className="text-sm font-semibold text-gray-900 dark:text-white mt-0.5">
                      {result.estimatedCompletionDate}
                    </p>
                  </div>
                  <div className={`px-3 py-1.5 rounded-full text-xs font-semibold ${
                    result.willMeetTarget
                      ? 'bg-green-100 dark:bg-green-900/30 text-green-700 dark:text-green-400'
                      : 'bg-red-100 dark:bg-red-900/30 text-red-600 dark:text-red-400'
                  }`}>
                    {result.willMeetTarget ? '✅ On track' : '⚠️ Behind'}
                  </div>
                </div>
              )}

              {/* ── Verdict banner (mirrors PredictionCard style exactly) ── */}
              <div className={`rounded-xl p-4 text-center border ${
                result.isAlreadyDone
                  ? 'bg-green-50 dark:bg-green-900/20 border-green-200 dark:border-green-800'
                  : result.isExpired
                  ? 'bg-gray-50 dark:bg-gray-700/30 border-gray-200 dark:border-gray-700'
                  : verdictOk
                  ? 'bg-green-50 dark:bg-green-900/20 border-green-200 dark:border-green-800'
                  : 'bg-red-50 dark:bg-red-900/20 border-red-200 dark:border-red-800'
              }`}>
                <div className="text-3xl mb-1">
                  {result.isAlreadyDone ? '🏆' : result.isExpired ? '⏰' : verdictOk ? '✅' : '🚨'}
                </div>
                <p className={`text-base font-bold ${
                  result.isAlreadyDone ? 'text-green-700 dark:text-green-400'
                  : result.isExpired   ? 'text-gray-600 dark:text-gray-300'
                  : verdictOk          ? 'text-green-700 dark:text-green-400'
                  :                      'text-red-700 dark:text-red-400'
                }`}>
                  {result.isAlreadyDone
                    ? `You've achieved "${inputs.goalName}"!`
                    : result.isExpired
                    ? 'Target date has passed'
                    : verdictOk
                    ? `You're on track for "${inputs.goalName}"!`
                    : `You may fall short of "${inputs.goalName}"`}
                </p>
              </div>

              {/* ── Smart suggestion (highlighted box) ── */}
              <div className={`rounded-xl p-4 border-l-4 ${
                result.canAfford && !result.isAlreadyDone && !result.isExpired
                  ? 'bg-emerald-50 dark:bg-emerald-900/20 border-l-emerald-500'
                  : result.isAlreadyDone
                  ? 'bg-green-50 dark:bg-green-900/20 border-l-green-500'
                  : 'bg-orange-50 dark:bg-orange-900/20 border-l-orange-500'
              }`}>
                <p className="text-xs font-semibold text-gray-500 dark:text-gray-400 uppercase tracking-wide mb-1">
                  💡 Smart Suggestion
                </p>
                <p className={`text-sm leading-relaxed ${
                  result.canAfford && !result.isAlreadyDone
                    ? 'text-emerald-700 dark:text-emerald-400'
                    : result.isAlreadyDone
                    ? 'text-green-700 dark:text-green-400'
                    : 'text-orange-700 dark:text-orange-400'
                }`}>
                  {result.suggestion}
                </p>
              </div>

              {/* Insufficient budget warning */}
              {!result.canAfford && !result.isAlreadyDone && !result.isExpired && parseFloat(inputs.monthlyIncome) > 0 && (
                <div className="flex items-start gap-2 bg-red-50 dark:bg-red-900/20 border border-red-200 dark:border-red-800 rounded-xl p-3">
                  <span className="text-lg flex-shrink-0">🚨</span>
                  <div className="text-sm text-red-700 dark:text-red-400 space-y-1">
                    <p className="font-semibold">Insufficient budget</p>
                    <p>
                      You need to save <strong>₹{fmt(result.reqMonthly)}/month</strong> but your
                      surplus is only <strong>₹{fmt(result.monthlySurplus)}/month</strong>.
                    </p>
                    <p>
                      Options: extend the target date, reduce monthly expenses
                      by <strong>₹{fmt(result.shortfallMonthly)}</strong>, or increase income.
                    </p>
                  </div>
                </div>
              )}

            </div>
          )}
        </>
      )}
    </div>
  )
}
