import React, { useState, useEffect, useCallback } from 'react'
import {
  UserCheck,
  UserPlus,
  Search,
  Edit,
  CheckCircle2,
  AlertCircle,
  Loader2,
  RefreshCw,
  Mail,
  Phone,
  Shield,
  Users,
  X,
  UserX,
  Lock,
} from 'lucide-react'
import Button from '../../components/common/Button'
import { adminSupervisorsApi } from '../../services/api'
import { formatIstDateTime } from '../../utils/attendance'

export const AdminSupervisors = () => {
  const [supervisors, setSupervisors] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [successMessage, setSuccessMessage] = useState('')

  const [searchQuery, setSearchQuery] = useState('')
  const [statusFilter, setStatusFilter] = useState('ALL')

  // Create / Edit modal state
  const [modalOpen, setModalOpen] = useState(false)
  const [editingSupervisor, setEditingSupervisor] = useState(null)
  const [formData, setFormData] = useState({
    fullName: '',
    email: '',
    phone: '',
    password: '',
    enabled: true,
  })
  const [formErrors, setFormErrors] = useState({})
  const [saving, setSaving] = useState(false)

  // Status toggle confirmation
  const [confirmDialog, setConfirmDialog] = useState(null)
  const [updatingStatus, setUpdatingStatus] = useState(false)

  const fetchSupervisors = useCallback(async () => {
    setLoading(true)
    setError('')
    try {
      const params = {}
      if (searchQuery.trim()) params.search = searchQuery.trim()
      if (statusFilter === 'ACTIVE') params.enabled = true
      if (statusFilter === 'DISABLED') params.enabled = false
      const data = await adminSupervisorsApi.getAllSupervisors(params)
      setSupervisors(Array.isArray(data) ? data : [])
    } catch (err) {
      setError(err.message || 'Failed to load supervisor accounts.')
    } finally {
      setLoading(false)
    }
  }, [searchQuery, statusFilter])

  useEffect(() => {
    fetchSupervisors()
  }, [fetchSupervisors])

  useEffect(() => {
    if (!successMessage) return
    const t = setTimeout(() => setSuccessMessage(''), 4000)
    return () => clearTimeout(t)
  }, [successMessage])

  const openCreateModal = () => {
    setEditingSupervisor(null)
    setFormData({
      fullName: '',
      email: '',
      phone: '',
      password: '',
      enabled: true,
    })
    setFormErrors({})
    setModalOpen(true)
  }

  const openEditModal = (sup) => {
    setEditingSupervisor(sup)
    setFormData({
      fullName: sup.fullName || '',
      email: sup.email || '',
      phone: sup.phone || '',
      password: '',
      enabled: sup.enabled !== false,
    })
    setFormErrors({})
    setModalOpen(true)
  }

  const validate = () => {
    const errors = {}
    if (!formData.fullName.trim() || formData.fullName.trim().length < 2) {
      errors.fullName = 'Full name must be at least 2 characters'
    }
    if (!formData.email.trim() || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(formData.email.trim())) {
      errors.email = 'Please provide a valid email address'
    }
    if (!formData.phone.trim() || formData.phone.trim().length < 10) {
      errors.phone = 'Phone number must be at least 10 digits'
    }
    if (!editingSupervisor && (!formData.password || formData.password.length < 6)) {
      errors.password = 'Password must be at least 6 characters'
    }
    if (editingSupervisor && formData.password && formData.password.length < 6) {
      errors.password = 'New password must be at least 6 characters'
    }
    setFormErrors(errors)
    return Object.keys(errors).length === 0
  }

  const handleSubmit = async (e) => {
    e.preventDefault()
    if (!validate()) return

    setSaving(true)
    setError('')
    try {
      if (editingSupervisor) {
        const payload = {
          fullName: formData.fullName.trim(),
          email: formData.email.trim().toLowerCase(),
          phone: formData.phone.trim(),
          enabled: formData.enabled,
        }
        if (formData.password) {
          payload.password = formData.password
        }
        await adminSupervisorsApi.updateSupervisor(editingSupervisor.id, payload)
        setSuccessMessage(`Supervisor "${payload.fullName}" updated successfully.`)
      } else {
        await adminSupervisorsApi.createSupervisor({
          fullName: formData.fullName.trim(),
          email: formData.email.trim().toLowerCase(),
          phone: formData.phone.trim(),
          password: formData.password,
        })
        setSuccessMessage(`Supervisor account "${formData.fullName.trim()}" created successfully.`)
      }
      setModalOpen(false)
      fetchSupervisors()
    } catch (err) {
      setError(err.message || 'Failed to save supervisor account.')
    } finally {
      setSaving(false)
    }
  }

  const handleConfirmToggleStatus = async () => {
    if (!confirmDialog) return
    const { supervisor, nextEnabled } = confirmDialog
    setUpdatingStatus(true)
    setError('')
    try {
      const updated = await adminSupervisorsApi.updateSupervisorStatus(supervisor.id, nextEnabled)
      setSupervisors((prev) => prev.map((s) => (s.id === supervisor.id ? updated : s)))
      setSuccessMessage(
        `Supervisor "${updated.fullName}" has been ${nextEnabled ? 'activated' : 'disabled'}.`
      )
      setConfirmDialog(null)
    } catch (err) {
      setError(err.message || 'Failed to update supervisor status.')
    } finally {
      setUpdatingStatus(false)
    }
  }

  const totalCount = supervisors.length
  const activeCount = supervisors.filter((s) => s.enabled).length
  const disabledCount = totalCount - activeCount
  const totalAssignedGuards = supervisors.reduce((sum, s) => sum + (s.assignedGuardCount || 0), 0)

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 pb-4 border-b border-slate-200">
        <div>
          <h1 className="text-2xl font-black text-slate-900 tracking-tight">
            Supervisor Management
          </h1>
          <p className="text-xs sm:text-sm text-slate-500 mt-1">
            Create, manage, and control field supervisor accounts authorized to record guard attendance.
          </p>
        </div>
        <div className="flex flex-wrap items-center gap-2.5">
          <Button variant="outline" size="sm" onClick={fetchSupervisors} disabled={loading}>
            <RefreshCw className={`w-3.5 h-3.5 ${loading ? 'animate-spin' : ''}`} />
            <span>Refresh</span>
          </Button>
          <Button variant="primary" size="sm" onClick={openCreateModal}>
            <UserPlus className="w-4 h-4" />
            <span>Create Supervisor</span>
          </Button>
        </div>
      </div>

      {/* Notifications */}
      {successMessage && (
        <div className="p-4 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs font-semibold flex items-center justify-between">
          <div className="flex items-center gap-2">
            <CheckCircle2 className="w-4 h-4 text-emerald-600 shrink-0" />
            <span>{successMessage}</span>
          </div>
          <button type="button" onClick={() => setSuccessMessage('')} className="text-emerald-700 hover:text-emerald-900">
            <X className="w-4 h-4" />
          </button>
        </div>
      )}

      {error && (
        <div className="p-4 rounded-xl bg-rose-50 border border-rose-200 text-rose-800 text-xs font-semibold flex items-center justify-between">
          <div className="flex items-center gap-2">
            <AlertCircle className="w-4 h-4 text-rose-600 shrink-0" />
            <span>{error}</span>
          </div>
          <button type="button" onClick={() => setError('')} className="text-rose-700 hover:text-rose-900">
            <X className="w-4 h-4" />
          </button>
        </div>
      )}

      {/* KPI Strip */}
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        <div className="bg-white rounded-2xl p-4 sm:p-5 border border-slate-200 shadow-sm flex items-center justify-between">
          <div>
            <p className="text-[11px] font-bold uppercase tracking-wider text-slate-500">Total Supervisors</p>
            <p className="text-2xl font-black text-slate-900 mt-1">{totalCount}</p>
          </div>
          <div className="w-10 h-10 rounded-xl bg-[#0a192f] text-amber-400 flex items-center justify-center">
            <Shield className="w-5 h-5" />
          </div>
        </div>
        <div className="bg-white rounded-2xl p-4 sm:p-5 border border-slate-200 shadow-sm flex items-center justify-between">
          <div>
            <p className="text-[11px] font-bold uppercase tracking-wider text-slate-500">Active Accounts</p>
            <p className="text-2xl font-black text-emerald-600 mt-1">{activeCount}</p>
          </div>
          <div className="w-10 h-10 rounded-xl bg-emerald-50 text-emerald-600 border border-emerald-200 flex items-center justify-center">
            <UserCheck className="w-5 h-5" />
          </div>
        </div>
        <div className="bg-white rounded-2xl p-4 sm:p-5 border border-slate-200 shadow-sm flex items-center justify-between">
          <div>
            <p className="text-[11px] font-bold uppercase tracking-wider text-slate-500">Disabled</p>
            <p className="text-2xl font-black text-rose-600 mt-1">{disabledCount}</p>
          </div>
          <div className="w-10 h-10 rounded-xl bg-rose-50 text-rose-600 border border-rose-200 flex items-center justify-center">
            <UserX className="w-5 h-5" />
          </div>
        </div>
        <div className="bg-white rounded-2xl p-4 sm:p-5 border border-slate-200 shadow-sm flex items-center justify-between">
          <div>
            <p className="text-[11px] font-bold uppercase tracking-wider text-slate-500">Assigned Guards</p>
            <p className="text-2xl font-black text-amber-600 mt-1">{totalAssignedGuards}</p>
          </div>
          <div className="w-10 h-10 rounded-xl bg-amber-50 text-amber-600 border border-amber-200 flex items-center justify-center">
            <Users className="w-5 h-5" />
          </div>
        </div>
      </div>

      {/* Filters */}
      <div className="bg-white rounded-2xl border border-slate-200 p-4 shadow-sm flex flex-col md:flex-row md:items-center justify-between gap-4">
        <div className="relative flex-1 max-w-md">
          <Search className="w-4 h-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            placeholder="Search supervisors by name, email, or phone..."
            className="w-full pl-10 pr-4 py-2 rounded-xl bg-slate-50 border border-slate-200 text-xs sm:text-sm focus:border-amber-500 focus:outline-none focus:ring-2 focus:ring-amber-500/20"
          />
        </div>
        <div className="flex items-center gap-2">
          {['ALL', 'ACTIVE', 'DISABLED'].map((st) => (
            <button
              key={st}
              type="button"
              onClick={() => setStatusFilter(st)}
              className={`px-3.5 py-1.5 rounded-lg text-xs font-bold transition-colors cursor-pointer ${
                statusFilter === st
                  ? 'bg-[#0a192f] text-amber-400 shadow-xs'
                  : 'bg-slate-100 text-slate-600 hover:bg-slate-200'
              }`}
            >
              {st === 'ALL' ? 'All' : st === 'ACTIVE' ? 'Active' : 'Disabled'}
            </button>
          ))}
        </div>
      </div>

      {/* Loading / Empty / List */}
      {loading ? (
        <div className="py-16 flex flex-col items-center justify-center gap-3 bg-white rounded-3xl border border-slate-200">
          <Loader2 className="w-8 h-8 text-amber-500 animate-spin" />
          <p className="text-xs font-bold uppercase tracking-wider text-slate-500">
            Loading Supervisors...
          </p>
        </div>
      ) : supervisors.length === 0 ? (
        <div className="py-16 px-6 text-center bg-white rounded-3xl border border-slate-200">
          <div className="w-14 h-14 rounded-2xl bg-slate-100 text-slate-500 flex items-center justify-center mx-auto mb-3">
            <UserCheck className="w-7 h-7" />
          </div>
          <h3 className="text-base font-bold text-slate-900">No Supervisors Found</h3>
          <p className="text-xs text-slate-500 mt-1 mb-5">
            Create a supervisor account so field leaders can log in and mark guard attendance.
          </p>
          <Button variant="primary" size="sm" onClick={openCreateModal}>
            <UserPlus className="w-4 h-4" />
            <span>Create Supervisor</span>
          </Button>
        </div>
      ) : (
        <div className="bg-white rounded-3xl border border-slate-200 shadow-sm overflow-hidden">
          {/* Desktop Table */}
          <div className="hidden lg:block overflow-x-auto">
            <table className="w-full text-left border-collapse">
              <thead>
                <tr className="bg-slate-50 border-b border-slate-200 text-[11px] font-black uppercase tracking-wider text-slate-500">
                  <th className="py-3.5 px-5">Supervisor</th>
                  <th className="py-3.5 px-5">Contact Details</th>
                  <th className="py-3.5 px-5">Assigned Guards</th>
                  <th className="py-3.5 px-5">Status</th>
                  <th className="py-3.5 px-5">Created</th>
                  <th className="py-3.5 px-5 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 text-xs">
                {supervisors.map((sup) => (
                  <tr key={sup.id} className="hover:bg-slate-50/70 transition-colors">
                    <td className="py-4 px-5">
                      <div className="flex items-center gap-3">
                        <div className="w-9 h-9 rounded-xl bg-[#0a192f] text-amber-400 font-black flex items-center justify-center shrink-0">
                          {sup.fullName ? sup.fullName.charAt(0).toUpperCase() : 'S'}
                        </div>
                        <div>
                          <p className="font-bold text-slate-900 text-sm">{sup.fullName}</p>
                          <p className="text-[11px] font-mono text-slate-400">ID #{sup.id} • SUPERVISOR</p>
                        </div>
                      </div>
                    </td>
                    <td className="py-4 px-5 space-y-1">
                      <p className="flex items-center gap-1.5 text-slate-700 font-medium">
                        <Mail className="w-3.5 h-3.5 text-amber-600 shrink-0" />
                        <span>{sup.email}</span>
                      </p>
                      <p className="flex items-center gap-1.5 text-slate-500">
                        <Phone className="w-3.5 h-3.5 text-amber-600 shrink-0" />
                        <span>{sup.phone}</span>
                      </p>
                    </td>
                    <td className="py-4 px-5">
                      <div className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-lg bg-slate-100 border border-slate-200 font-bold text-slate-800">
                        <Users className="w-3.5 h-3.5 text-amber-600" />
                        <span>{sup.activeGuardCount} active / {sup.assignedGuardCount} total</span>
                      </div>
                    </td>
                    <td className="py-4 px-5">
                      <span
                        className={`inline-flex items-center gap-1 px-2.5 py-1 rounded-full text-[11px] font-bold border ${
                          sup.enabled
                            ? 'bg-emerald-50 text-emerald-800 border-emerald-200'
                            : 'bg-rose-50 text-rose-800 border-rose-200'
                        }`}
                      >
                        {sup.enabled ? 'Active' : 'Disabled'}
                      </span>
                    </td>
                    <td className="py-4 px-5 text-slate-500">
                      {formatIstDateTime(sup.createdAt)}
                    </td>
                    <td className="py-4 px-5 text-right">
                      <div className="inline-flex items-center gap-2">
                        <button
                          type="button"
                          onClick={() => openEditModal(sup)}
                          className="inline-flex items-center gap-1 px-3 py-1.5 rounded-lg border border-slate-200 hover:border-amber-500 hover:bg-amber-50 text-slate-700 font-bold transition-colors cursor-pointer"
                        >
                          <Edit className="w-3.5 h-3.5" />
                          <span>Edit</span>
                        </button>
                        <button
                          type="button"
                          onClick={() =>
                            setConfirmDialog({ supervisor: sup, nextEnabled: !sup.enabled })
                          }
                          className={`inline-flex items-center gap-1 px-3 py-1.5 rounded-lg border font-bold transition-colors cursor-pointer ${
                            sup.enabled
                              ? 'border-rose-200 text-rose-700 hover:bg-rose-50'
                              : 'border-emerald-200 text-emerald-700 hover:bg-emerald-50'
                          }`}
                        >
                          {sup.enabled ? (
                            <>
                              <UserX className="w-3.5 h-3.5" />
                              <span>Disable</span>
                            </>
                          ) : (
                            <>
                              <UserCheck className="w-3.5 h-3.5" />
                              <span>Activate</span>
                            </>
                          )}
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          {/* Mobile / Tablet Cards */}
          <div className="lg:hidden divide-y divide-slate-200">
            {supervisors.map((sup) => (
              <div key={sup.id} className="p-5 space-y-3">
                <div className="flex items-start justify-between gap-3">
                  <div className="flex items-center gap-3 min-w-0">
                    <div className="w-10 h-10 rounded-xl bg-[#0a192f] text-amber-400 font-black flex items-center justify-center shrink-0">
                      {sup.fullName ? sup.fullName.charAt(0).toUpperCase() : 'S'}
                    </div>
                    <div className="min-w-0">
                      <p className="font-bold text-slate-900 truncate">{sup.fullName}</p>
                      <p className="text-xs text-slate-500 truncate">{sup.email}</p>
                    </div>
                  </div>
                  <span
                    className={`shrink-0 px-2.5 py-0.5 rounded-full text-[11px] font-bold border ${
                      sup.enabled
                        ? 'bg-emerald-50 text-emerald-800 border-emerald-200'
                        : 'bg-rose-50 text-rose-800 border-rose-200'
                    }`}
                  >
                    {sup.enabled ? 'Active' : 'Disabled'}
                  </span>
                </div>
                <div className="flex flex-wrap gap-3 text-xs text-slate-600">
                  <span className="flex items-center gap-1">
                    <Phone className="w-3.5 h-3.5 text-amber-600" />
                    {sup.phone}
                  </span>
                  <span className="flex items-center gap-1">
                    <Users className="w-3.5 h-3.5 text-amber-600" />
                    {sup.activeGuardCount} active / {sup.assignedGuardCount} guards
                  </span>
                </div>
                <div className="flex items-center gap-2 pt-2">
                  <button
                    type="button"
                    onClick={() => openEditModal(sup)}
                    className="flex-1 py-2 rounded-lg border border-slate-200 text-xs font-bold text-slate-700 hover:bg-slate-50"
                  >
                    Edit Profile
                  </button>
                  <button
                    type="button"
                    onClick={() => setConfirmDialog({ supervisor: sup, nextEnabled: !sup.enabled })}
                    className={`flex-1 py-2 rounded-lg border text-xs font-bold ${
                      sup.enabled
                        ? 'border-rose-200 text-rose-700 hover:bg-rose-50'
                        : 'border-emerald-200 text-emerald-700 hover:bg-emerald-50'
                    }`}
                  >
                    {sup.enabled ? 'Disable Account' : 'Activate Account'}
                  </button>
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* Create / Edit Supervisor Modal */}
      {modalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-950/70 backdrop-blur-xs">
          <div className="bg-white rounded-3xl max-w-lg w-full border border-slate-200 shadow-2xl overflow-hidden">
            <div className="px-6 py-5 bg-[#0a192f] text-white flex items-center justify-between">
              <div className="flex items-center gap-2.5">
                <Shield className="w-5 h-5 text-amber-400" />
                <h2 className="text-lg font-black">
                  {editingSupervisor ? 'Edit Supervisor Account' : 'Create Supervisor Account'}
                </h2>
              </div>
              <button
                type="button"
                onClick={() => setModalOpen(false)}
                className="text-slate-400 hover:text-white p-1"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            <form onSubmit={handleSubmit} className="p-6 space-y-4">
              <div>
                <label className="block text-xs font-bold text-slate-700 uppercase mb-1">
                  Full Name *
                </label>
                <input
                  type="text"
                  value={formData.fullName}
                  onChange={(e) => setFormData((p) => ({ ...p, fullName: e.target.value }))}
                  placeholder="e.g. Rajesh Kumar Singh"
                  className="w-full px-3.5 py-2.5 rounded-xl bg-slate-50 border border-slate-300 text-sm focus:border-amber-500 focus:outline-none"
                />
                {formErrors.fullName && (
                  <p className="text-xs text-rose-600 mt-1">{formErrors.fullName}</p>
                )}
              </div>

              <div>
                <label className="block text-xs font-bold text-slate-700 uppercase mb-1">
                  Email Address *
                </label>
                <input
                  type="email"
                  value={formData.email}
                  onChange={(e) => setFormData((p) => ({ ...p, email: e.target.value }))}
                  placeholder="supervisor@bsssuraksha.com"
                  className="w-full px-3.5 py-2.5 rounded-xl bg-slate-50 border border-slate-300 text-sm focus:border-amber-500 focus:outline-none"
                />
                {formErrors.email && (
                  <p className="text-xs text-rose-600 mt-1">{formErrors.email}</p>
                )}
              </div>

              <div>
                <label className="block text-xs font-bold text-slate-700 uppercase mb-1">
                  Phone Number *
                </label>
                <input
                  type="tel"
                  value={formData.phone}
                  onChange={(e) => setFormData((p) => ({ ...p, phone: e.target.value }))}
                  placeholder="e.g. 9876543210"
                  className="w-full px-3.5 py-2.5 rounded-xl bg-slate-50 border border-slate-300 text-sm focus:border-amber-500 focus:outline-none"
                />
                {formErrors.phone && (
                  <p className="text-xs text-rose-600 mt-1">{formErrors.phone}</p>
                )}
              </div>

              <div>
                <label className="block text-xs font-bold text-slate-700 uppercase mb-1">
                  {editingSupervisor ? 'Reset Password (leave blank to keep current)' : 'Password *'}
                </label>
                <div className="relative">
                  <Lock className="w-4 h-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
                  <input
                    type="password"
                    value={formData.password}
                    onChange={(e) => setFormData((p) => ({ ...p, password: e.target.value }))}
                    placeholder={editingSupervisor ? 'Optional new password (min 6 chars)' : 'Minimum 6 characters'}
                    className="w-full pl-10 pr-3.5 py-2.5 rounded-xl bg-slate-50 border border-slate-300 text-sm focus:border-amber-500 focus:outline-none"
                  />
                </div>
                {formErrors.password && (
                  <p className="text-xs text-rose-600 mt-1">{formErrors.password}</p>
                )}
              </div>

              {editingSupervisor && (
                <label className="flex items-center gap-2.5 text-xs font-semibold text-slate-700 pt-1 cursor-pointer">
                  <input
                    type="checkbox"
                    checked={formData.enabled}
                    onChange={(e) => setFormData((p) => ({ ...p, enabled: e.target.checked }))}
                    className="rounded border-slate-300 text-amber-600 focus:ring-amber-500"
                  />
                  <span>Supervisor account enabled (can log in)</span>
                </label>
              )}

              <div className="pt-4 border-t border-slate-200 flex items-center justify-end gap-3">
                <Button type="button" variant="ghost" size="sm" onClick={() => setModalOpen(false)}>
                  Cancel
                </Button>
                <Button type="submit" variant="primary" size="sm" disabled={saving}>
                  {saving && <Loader2 className="w-4 h-4 animate-spin" />}
                  <span>{editingSupervisor ? 'Save Changes' : 'Create Supervisor'}</span>
                </Button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Status Confirmation Dialog */}
      {confirmDialog && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-950/70 backdrop-blur-xs">
          <div className="bg-white rounded-3xl max-w-md w-full p-6 border border-slate-200 shadow-2xl space-y-4">
            <h3 className="text-lg font-black text-slate-900">
              {confirmDialog.nextEnabled ? 'Activate Supervisor Account?' : 'Disable Supervisor Account?'}
            </h3>
            <p className="text-xs sm:text-sm text-slate-600 leading-relaxed">
              {confirmDialog.nextEnabled
                ? `Allow "${confirmDialog.supervisor.fullName}" to sign in to the Supervisor Portal and manage attendance for assigned guards.`
                : `Disabling "${confirmDialog.supervisor.fullName}" will immediately block portal login and API access while preserving all guard assignments and historical attendance records.`}
            </p>
            <div className="flex justify-end gap-3 pt-2">
              <Button
                type="button"
                variant="ghost"
                size="sm"
                onClick={() => setConfirmDialog(null)}
                disabled={updatingStatus}
              >
                Cancel
              </Button>
              <Button
                type="button"
                variant={confirmDialog.nextEnabled ? 'primary' : 'secondary'}
                size="sm"
                onClick={handleConfirmToggleStatus}
                disabled={updatingStatus}
              >
                {updatingStatus && <Loader2 className="w-4 h-4 animate-spin" />}
                <span>{confirmDialog.nextEnabled ? 'Activate' : 'Disable'}</span>
              </Button>
            </div>
          </div>
        </div>
      )}
    </div>
  )
}

export default AdminSupervisors
