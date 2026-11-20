import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { getDashboardSummary } from '../api/dashboard'
import { useAuth } from '../context/AuthContext'
import {
  AreaChart, Area, XAxis, YAxis, CartesianGrid, Tooltip,
  PieChart, Pie, Cell, ResponsiveContainer, Legend
} from 'recharts'
import toast from 'react-hot-toast'
import PredictionCard from '../components/PredictionCard'
import GoalPredictorCard from '../components/GoalPredictorCard'

const CATEGORY_COLORS = {
  FOOD: '#3b82f6',
  TRAVEL: '#8b5cf6',
  BILLS: '#f59e0b',
  SHOPPING: '#10b981',
  OTHERS: '#6b7280',
}

const CATEGORY_ICONS = {
  FOOD: '🍔',
  TRAVEL: '✈️',
  BILLS: '📄',
  SHOPPING: '🛍️',
  OTHERS: '📦',
}

function StatCard({ title, value, subtitle, color = 'blue', icon }) {
  const colors = {
    blue: 'bg-blue-50 dark:bg-blue-900/20 text-blue-600 dark:text-blue-400',
    green: 'bg-green-50 dark:bg-green-900/20 text-green-600 dark:text-green-400',
    purple: 'bg-purple-50 dark:bg-purple-900/20 text-purple-600 dark:text-purple-400',
    orange: 'bg-orange-50 dark:bg-orange-900/20 text-orange-600 dark:text-orange-400',
  }
  return (
    <div className="card flex items-start gap-4">
      <div className={`p-3 rounded-xl ${colors[color]}`}>
        <span className="text-2xl">{icon}</span>
      </div>
      <div>
        <p className="text-sm text-gray-500 dark:text-gray-400">{title}</p>
        <p className="text-2xl font-bold text-gray-900 dark:text-white mt-0.5">{value}</p>
        {subtitle && <p className="text-xs text-gray-400 dark:text-gray-500 mt-0.5">{subtitle}</p>}
      </div>
    </div>
  )
}

export default function DashboardPage() {
  const { user } = useAuth()
  const [summary, setSummary] = useState(null)
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    getDashboardSummary()
      .then(({ data }) => setSummary(data))
      .catch(() => toast.error('Failed to load dashboard'))
      .finally(() => setLoading(false))
  }, [])

  const fmt = (n) => `$${Number(n || 0).toFixed(2)}`

  const pieData = summary
    ? Object.entries(summary.categoryBreakdown || {}).map(([name, value]) => ({
        name,
        value: Number(value),
      }))
    : []

  if (loading) {
    return (
      <div className="flex items-center justify-center h-64">
        <div className="animate-spin rounded-full h-10 w-10 border-b-2 border-blue-600" />
      </div>
    )
  }

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold text-gray-900 dark:text-white">
            Good day, {user?.name?.split(' ')[0]} 👋
          </h1>
          <p className="text-gray-500 dark:text-gray-400 text-sm mt-1">
            Here's your financial overview
          </p>
        </div>
        <Link to="/expenses/add" className="btn-primary hidden sm:flex items-center gap-2">
          <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 4v16m8-8H4" />
          </svg>
          Add Expense
        </Link>
      </div>

      {/* Stat cards */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <StatCard title="This Month" value={fmt(summary?.totalThisMonth)} icon="💰" color="blue"
          subtitle={`${summary?.expenseCountThisMonth || 0} transactions`} />
        <StatCard title="Last Month" value={fmt(summary?.totalLastMonth)} icon="📅" color="purple" />
        <StatCard title="All Time" value={fmt(summary?.totalAllTime)} icon="📊" color="green" />
        <StatCard title="Categories" value={pieData.length} icon="🏷️" color="orange"
          subtitle="active categories" />
      </div>

      {/* Charts row */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Monthly trend */}
        <div className="card lg:col-span-2">
          <h2 className="text-lg font-semibold text-gray-900 dark:text-white mb-1">Monthly Trend</h2>
          <p className="text-xs text-gray-400 dark:text-gray-500 mb-4">Spent vs Budget limit — last 6 months</p>
          {summary?.monthlyTrend?.length > 0 ? (
            <ResponsiveContainer width="100%" height={220}>
              <AreaChart data={summary.monthlyTrend}>
                <defs>
                  <linearGradient id="colorSpent" x1="0" y1="0" x2="0" y2="1">
                    <stop offset="5%" stopColor="#3b82f6" stopOpacity={0.25} />
                    <stop offset="95%" stopColor="#3b82f6" stopOpacity={0} />
                  </linearGradient>
                  <linearGradient id="colorBudget" x1="0" y1="0" x2="0" y2="1">
                    <stop offset="5%" stopColor="#10b981" stopOpacity={0.15} />
                    <stop offset="95%" stopColor="#10b981" stopOpacity={0} />
                  </linearGradient>
                </defs>
                <CartesianGrid strokeDasharray="3 3" stroke="#e5e7eb" />
                <XAxis dataKey="month" tick={{ fontSize: 12 }} />
                <YAxis tick={{ fontSize: 12 }} tickFormatter={(v) => `$${v}`} />
                <Tooltip
                  formatter={(value, name) => [
                    `$${Number(value).toFixed(2)}`,
                    name === 'amount' ? 'Spent' : 'Budget Limit',
                  ]}
                />
                <Legend
                  formatter={(value) => (value === 'amount' ? 'Spent' : 'Budget Limit')}
                />
                {/* Budget limit line — green dashed */}
                <Area
                  type="monotone"
                  dataKey="budget"
                  stroke="#10b981"
                  strokeWidth={2}
                  strokeDasharray="5 4"
                  fill="url(#colorBudget)"
                  dot={false}
                />
                {/* Spent line — blue solid */}
                <Area
                  type="monotone"
                  dataKey="amount"
                  stroke="#3b82f6"
                  strokeWidth={2}
                  fill="url(#colorSpent)"
                  dot={{ fill: '#3b82f6', r: 3 }}
                />
              </AreaChart>
            </ResponsiveContainer>
          ) : (
            <div className="flex items-center justify-center h-48 text-gray-400">No data yet</div>
          )}
        </div>

        {/* Category pie */}
        <div className="card">
          <h2 className="text-lg font-semibold text-gray-900 dark:text-white mb-4">By Category</h2>
          {pieData.length > 0 ? (
            <ResponsiveContainer width="100%" height={220}>
              <PieChart>
                <Pie data={pieData} cx="50%" cy="50%" innerRadius={50} outerRadius={80}
                  dataKey="value" nameKey="name">
                  {pieData.map((entry) => (
                    <Cell key={entry.name} fill={CATEGORY_COLORS[entry.name] || '#6b7280'} />
                  ))}
                </Pie>
                <Tooltip formatter={(v) => `$${Number(v).toFixed(2)}`} />
                <Legend />
              </PieChart>
            </ResponsiveContainer>
          ) : (
            <div className="flex items-center justify-center h-48 text-gray-400">No data yet</div>
          )}
        </div>
      </div>

      {/* Category breakdown */}
      {pieData.length > 0 && (
        <div className="card">
          <h2 className="text-lg font-semibold text-gray-900 dark:text-white mb-4">Category Breakdown</h2>
          <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-5 gap-3">
            {pieData.map(({ name, value }) => {
              const total = pieData.reduce((s, d) => s + d.value, 0)
              const pct = total > 0 ? ((value / total) * 100).toFixed(1) : 0
              return (
                <div key={name} className="bg-gray-50 dark:bg-gray-700/50 rounded-xl p-3 text-center">
                  <div className="text-2xl mb-1">{CATEGORY_ICONS[name] || '📦'}</div>
                  <div className="text-xs font-medium text-gray-500 dark:text-gray-400">{name}</div>
                  <div className="text-sm font-bold text-gray-900 dark:text-white">${value.toFixed(2)}</div>
                  <div className="text-xs text-gray-400">{pct}%</div>
                </div>
              )
            })}
          </div>
        </div>
      )}

      {/* Monthly Survival Predictor */}
      <PredictionCard />

      {/* Goal-Based Savings Predictor */}
      <GoalPredictorCard />
    </div>
  )
}
