import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import {
  getMyGroups, getPendingInvites, createGroup, acceptInvite, declineInvite,
} from '../api/groups'
import toast from 'react-hot-toast'
import { format } from 'date-fns'

export default function GroupsPage() {
  const navigate = useNavigate()
  const [groups, setGroups] = useState([])
  const [invites, setInvites] = useState([])
  const [loading, setLoading] = useState(true)
  const [showForm, setShowForm] = useState(false)
  const [name, setName] = useState('')
  const [saving, setSaving] = useState(false)

  const fetchAll = async () => {
    setLoading(true)
    try {
      const [g, i] = await Promise.all([getMyGroups(), getPendingInvites()])
      setGroups(g.data)
      setInvites(i.data)
    } catch {
      toast.error('Failed to load groups')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { fetchAll() }, [])

  const handleCreate = async (e) => {
    e.preventDefault()
    setSaving(true)
    try {
      await createGroup({ name })
      toast.success('Group created')
      setShowForm(false)
      setName('')
      fetchAll()
    } catch (err) {
      toast.error(err.response?.data?.message || 'Failed to create group')
    } finally {
      setSaving(false)
    }
  }

  const handleAccept = async (memberId, groupId) => {
    try {
      await acceptInvite(groupId)
      toast.success('Invitation accepted')
      fetchAll()
    } catch (err) {
      toast.error(err.response?.data?.message || 'Failed to accept')
    }
  }

  const handleDecline = async (groupId) => {
    try {
      await declineInvite(groupId)
      toast.success('Invitation declined')
      fetchAll()
    } catch (err) {
      toast.error(err.response?.data?.message || 'Failed to decline')
    }
  }

  return (
    <div className="space-y-5">
      {/* Header */}
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-gray-900 dark:text-white">Shared Groups</h1>
          <p className="text-sm text-gray-500 dark:text-gray-400">
            Create a group, invite members, and share budgets with family or roommates
          </p>
        </div>
        <button onClick={() => setShowForm(true)} className="btn-primary text-sm flex items-center gap-2">
          <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 4v16m8-8H4" />
          </svg>
          New Group
        </button>
      </div>

      {/* Pending invitations */}
      {invites.length > 0 && (
        <div className="card border-l-4 border-l-yellow-500">
          <h2 className="font-semibold text-gray-900 dark:text-white mb-3">
            Pending invitations ({invites.length})
          </h2>
          <div className="space-y-2">
            {invites.map((inv) => (
              <div key={inv.id} className="flex flex-wrap items-center justify-between gap-3 p-3 rounded-lg bg-yellow-50 dark:bg-yellow-900/20">
                <div>
                  <p className="text-sm font-medium text-gray-900 dark:text-white">
                    Invited to "{inv.groupName || 'a group'}"
                  </p>
                  <p className="text-xs text-gray-500">invited {format(new Date(inv.invitedAt), 'MMM dd, yyyy')}</p>
                </div>
                <div className="flex gap-2">
                  <button onClick={() => handleAccept(inv.id, inv.groupId)} className="btn-primary text-xs py-1.5">Accept</button>
                  <button onClick={() => handleDecline(inv.groupId)} className="btn-secondary text-xs py-1.5">Decline</button>
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* Groups grid */}
      {loading ? (
        <div className="flex items-center justify-center h-48">
          <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-blue-600" />
        </div>
      ) : groups.length === 0 ? (
        <div className="card flex flex-col items-center justify-center py-16 text-gray-400">
          <span className="text-5xl mb-3">👥</span>
          <p className="font-medium">No groups yet</p>
          <button onClick={() => setShowForm(true)} className="text-blue-500 text-sm mt-2 hover:underline">
            Create your first group
          </button>
        </div>
      ) : (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
          {groups.map((g) => (
            <div
              key={g.id}
              onClick={() => navigate(`/groups/${g.id}`)}
              className="card cursor-pointer hover:shadow-md transition-shadow border-l-4 border-l-blue-500"
            >
              <div className="flex items-center justify-between mb-2">
                <h3 className="font-semibold text-gray-900 dark:text-white">{g.name}</h3>
                {g.myRole === 'OWNER' && (
                  <span className="text-xs bg-blue-100 dark:bg-blue-900/30 text-blue-600 dark:text-blue-400 px-2 py-0.5 rounded-full font-medium">
                    Owner
                  </span>
                )}
              </div>
              <p className="text-xs text-gray-500 dark:text-gray-400 mb-3">
                Created by {g.createdBy}
              </p>
              <div className="flex items-center gap-4 text-xs text-gray-500">
                <span className="flex items-center gap-1">
                  <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                    <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M17 20h5v-2a4 4 0 00-3-3.87M9 20H4v-2a4 4 0 013-3.87m6-1a4 4 0 10-8 0 4 4 0 008 0z" />
                  </svg>
                  {g.memberCount} {g.memberCount === 1 ? 'member' : 'members'}
                </span>
                <span>{format(new Date(g.createdAt), 'MMM yyyy')}</span>
              </div>
            </div>
          ))}
        </div>
      )}

      {/* Create group modal */}
      {showForm && (
        <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 px-4">
          <div className="card max-w-sm w-full">
            <h3 className="text-lg font-semibold text-gray-900 dark:text-white mb-4">Create a Group</h3>
            <form onSubmit={handleCreate} className="space-y-4">
              <div>
                <label className="label">Group Name</label>
                <input
                  type="text"
                  value={name}
                  onChange={(e) => setName(e.target.value)}
                  className="input"
                  placeholder="e.g. Sharma Family"
                  required
                  autoFocus
                />
                <p className="text-xs text-gray-400 mt-1">You become the owner. Invite members after creating.</p>
              </div>
              <div className="flex gap-3 pt-2">
                <button type="button" onClick={() => setShowForm(false)} className="btn-secondary flex-1 text-sm">
                  Cancel
                </button>
                <button type="submit" disabled={saving} className="btn-primary flex-1 text-sm">
                  {saving ? 'Creating...' : 'Create Group'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  )
}
