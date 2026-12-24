import React, { useState, useEffect, useCallback, useMemo } from 'react'
import {
  Shield,
  Plus,
  Search,
  Edit,
  UserCheck,
  MapPin,
  Phone,
  Calendar,
  CheckCircle2,
  AlertCircle,
  Loader2,
  RefreshCw,
  X,
  Users,
  Power,
  Link2,
} from 'lucide-react'
import Button from '../../components/common/Button'
import SecurePhoto from '../../components/common/SecureMedia'
import { adminGuardsApi, adminSupervisorsApi } from '../../services/api'
import { formatDisplayDate, getTodayIstDateString } from '../../utils/attendance'

export const AdminGuards = () => {
  const [guards, setGuards] = useState([])
  const [supervisors, setSupervisors] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [successMessage, setSuccessMessage] = useState('')

  // Filters
  const [searchQuery, setSearchQuery] = useState('')
  const [supervisorFilter, setSupervisorFilter] = useState('ALL')
  const [siteFilter, setSiteFilter] = useState('ALL')
  const [activeFilter, setActiveFilter] = useState('ALL')

  // Create / Edit modal
  const [modalOpen, setModalOpen] = useState(false)
  const [editingGuard, setEditingGuard] = useState(null)
  const [formData, setFormData] = useState({
    employeeId: '',
    fullName: '',
    phone: '',
    deploymentSite: '',
    designation: 'Security Guard',
    joiningDate: getTodayIstDateString(),
    supervisorId: '',
    active: true,
  })
  const [formErrors, setFormErrors] = useState({})
  const [saving, setSaving] = useState(false)

  // Quick Assign Supervisor modal
  const [assignModalGuard, setAssignModalGuard] = useState(null)
  const [assignSupervisorId, setAssignSupervisorId] = useState('')
  const [assigning, setAssigning] = useState(false)

  const [togglingId, setTogglingId] = useState(null)

  const fetchData = useCallback(async () => {
    setLoading(true)
    setError('')
    try {
      const [guardsData, supsData] = await Promise.all([
        adminGuardsApi.getAllGuards(),
        adminSupervisorsApi.getAllSupervisors(),
      ])
      setGuards(Array.isArray(guardsData) ? guardsData : [])
      setSupervisors(Array.isArray(supsData) ? supsData : [])
    } catch (err) {
      setError(err.message || 'Failed to load security guards and supervisors.')
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    fetchData()
  }, [fetchData])

  useEffect(() => {
    if (!successMessage) return
    const t = setTimeout(() => setSuccessMessage(''), 4000)
    return () => clearTimeout(t)
  }, [successMessage])

  const uniqueSites = useMemo(() => {
    const sites = new Set()
    guards.forEach((g) => {
      if (g.deploymentSite) sites.add(g.deploymentSite)
    })
    return Array.from(sites).sort((a, b) => a.localeCompare(b))
  }, [guards])

  const filteredGuards = useMemo(() => {
    const q = searchQuery.trim().toLowerCase()
    return guards.filter((g) => {
      if (activeFilter === 'ACTIVE' && !g.active) return false
      if (activeFilter === 'INACTIVE' && g.active) return false
      if (supervisorFilter === 'UNASSIGNED' && g.supervisorId != null) return false
      if (
        supervisorFilter !== 'ALL' &&
        supervisorFilter !== 'UNASSIGNED' &&
        String(g.supervisorId) !== supervisorFilter
      ) {
        return false
      }
      if (siteFilter !== 'ALL' && g.deploymentSite !== siteFilter) return false
      if (q) {
        const matches =
          g.fullName?.toLowerCase().includes(q) ||
          g.employeeId?.toLowerCase().includes(q) ||
          g.phone?.toLowerCase().includes(q) ||
          g.deploymentSite?.toLowerCase().includes(q) ||
          g.supervisorName?.toLowerCase().includes(q)
        if (!matches) return false
      }
      return true
    })
  }, [guards, searchQuery, supervisorFilter, siteFilter, activeFilter])

  const activeSupervisors = useMemo(
    () => supervisors.filter((s) => s.enabled),
    [supervisors]
  )

  const openCreateModal = () => {
    setEditingGuard(null)
    setFormData({
      employeeId: '',
      fullName: '',
      phone: '',
      deploymentSite: '',
      designation: 'Security Guard',
      joiningDate: getTodayIstDateString(),
      supervisorId: '',
      active: true,
    })
    setFormErrors({})
    setModalOpen(true)
  }

  const openEditModal = (guard) => {
    setEditingGuard(guard)
    setFormData({
      employeeId: guard.employeeId || '',
      fullName: guard.fullName || '',
      phone: guard.phone || '',
      deploymentSite: guard.deploymentSite || '',
      designation: guard.designation || '',
      joiningDate: guard.joiningDate || getTodayIstDateString(),
      supervisorId: guard.supervisorId ? String(guard.supervisorId) : '',
      active: guard.active !== false,
    })
    setFormErrors({})
    setModalOpen(true)
  }

  const validate = () => {
    const errors = {}
    if (!formData.employeeId.trim() || formData.employeeId.trim().length < 2) {
      errors.employeeId = 'Unique Employee ID is required (min 2 chars)'
    }
    if (!formData.fullName.trim() || formData.fullName.trim().length < 2) {
      errors.fullName = 'Full name is required'
    }
    if (!formData.phone.trim() || formData.phone.trim().length < 10) {
      errors.phone = 'Valid phone number (10+ chars) is required'
    }
    if (!formData.deploymentSite.trim()) {
      errors.deploymentSite = 'Deployment site is required'
    }
    if (!formData.joiningDate) {
      errors.joiningDate = 'Joining date is required'
    }
    setFormErrors(errors)
    return Object.keys(errors).length === 0
  }

  const handleSaveGuard = async (e) => {
    e.preventDefault()
    if (!validate()) return

    setSaving(true)
    setError('')
    try {
      const payload = {
        employeeId: formData.employeeId.trim(),
        fullName: formData.fullName.trim(),
        phone: formData.phone.trim(),
        deploymentSite: formData.deploymentSite.trim(),
        designation: formData.designation.trim() || null,
        joiningDate: formData.joiningDate,
        supervisorId: formData.supervisorId ? Number(formData.supervisorId) : null,
        active: formData.active,
      }

      if (editingGuard) {
        await adminGuardsApi.updateGuard(editingGuard.id, payload)
        setSuccessMessage(`Guard "${payload.fullName}" (${payload.employeeId}) updated.`)
      } else {
        await adminGuardsApi.createGuard(payload)
        setSuccessMessage(`Guard "${payload.fullName}" (${payload.employeeId}) added.`)
      }

      setModalOpen(false)
      fetchData()
    } catch (err) {
      setError(err.message || 'Failed to save security guard.')
    } finally {
      setSaving(false)
    }
  }

  const openAssignModal = (guard) => {
    setAssignModalGuard(guard)
    setAssignSupervisorId(guard.supervisorId ? String(guard.supervisorId) : '')
  }

  const handleAssignSupervisor = async (e) => {
    e.preventDefault()
    if (!assignModalGuard) return
    setAssigning(true)
    setError('')
    try {
      const updated = await adminGuardsApi.assignSupervisor(
        assignModalGuard.id,
        assignSupervisorId ? Number(assignSupervisorId) : null
      )
      setGuards((prev) => prev.map((g) => (g.id === updated.id ? updated : g)))
      setSuccessMessage(
        updated.supervisorName
          ? `Assigned ${updated.fullName} to supervisor ${updated.supervisorName}.`
          : `Unassigned supervisor from ${updated.fullName}.`
      )
      setAssignModalGuard(null)
    } catch (err) {
      setError(err.message || 'Failed to assign supervisor.')
    } finally {
      setAssigning(false)
    }
  }

  const handleToggleGuardStatus = async (guard) => {
    setTogglingId(guard.id)
    setError('')
    try {
      const updated = await adminGuardsApi.updateGuardStatus(guard.id, !guard.active)
      setGuards((prev) => prev.map((g) => (g.id === updated.id ? updated : g)))
      setSuccessMessage(
        `Guard "${updated.fullName}" marked as ${updated.active ? 'Active' : 'Inactive'}.`
      )
    } catch (err) {
      setError(err.message || 'Failed to update guard status.')
    } finally {
      setTogglingId(null)
    }
  }

  const totalGuards = guards.length
  const activeGuardsCount = guards.filter((g) => g.active).length
  const assignedCount = guards.filter((g) => g.supervisorId != null).length
  const unassignedCount = totalGuards - assignedCount

  return (
    <div className="space-y-6">
      {/* Page Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 pb-4 border-b border-slate-200">
        <div>
          <h1 className="text-2xl font-black text-slate-900 tracking-tight">
            Security Guard Roster
          </h1>
          <p className="text-xs sm:text-sm text-slate-500 mt-1">
            Register security guards, manage deployment sites, and assign field supervisors.
          </p>
        </div>
        <div className="flex flex-wrap items-center gap-2.5">
          <Button variant="outline" size="sm" onClick={fetchData} disabled={loading}>
            <RefreshCw className={`w-3.5 h-3.5 ${loading ? 'animate-spin' : ''}`} />
            <span>Refresh</span>
          </Button>
          <Button variant="primary" size="sm" onClick={openCreateModal}>
            <Plus className="w-4 h-4" />
            <span>Add Security Guard</span>
          </Button>
        </div>
      </div>

      {/* Banners */}
      {successMessage && (
        <div className="p-4 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs font-semibold flex items-center justify-between">
          <div className="flex items-center gap-2">
            <CheckCircle2 className="w-4 h-4 text-emerald-600 shrink-0" />
            <span>{successMessage}</span>
          </div>
          <button type="button" onClick={() => setSuccessMessage('')}>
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
          <button type="button" onClick={() => setError('')}>
            <X className="w-4 h-4" />
          </button>
        </div>
      )}

      {/* Metrics */}
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        <div className="bg-white rounded-2xl p-4 sm:p-5 border border-slate-200 shadow-sm flex items-center justify-between">
          <div>
            <p className="text-[11px] font-bold uppercase tracking-wider text-slate-500">Total Guards</p>
            <p className="text-2xl font-black text-slate-900 mt-1">{totalGuards}</p>
          </div>
          <div className="w-10 h-10 rounded-xl bg-[#0a192f] text-amber-400 flex items-center justify-center">
            <Shield className="w-5 h-5" />
          </div>
        </div>
        <div className="bg-white rounded-2xl p-4 sm:p-5 border border-slate-200 shadow-sm flex items-center justify-between">
          <div>
            <p className="text-[11px] font-bold uppercase tracking-wider text-slate-500">Active Duty</p>
            <p className="text-2xl font-black text-emerald-600 mt-1">{activeGuardsCount}</p>
          </div>
          <div className="w-10 h-10 rounded-xl bg-emerald-50 text-emerald-600 border border-emerald-200 flex items-center justify-center">
            <Users className="w-5 h-5" />
          </div>
        </div>
        <div className="bg-white rounded-2xl p-4 sm:p-5 border border-slate-200 shadow-sm flex items-center justify-between">
          <div>
            <p className="text-[11px] font-bold uppercase tracking-wider text-slate-500">Assigned</p>
            <p className="text-2xl font-black text-blue-600 mt-1">{assignedCount}</p>
          </div>
          <div className="w-10 h-10 rounded-xl bg-blue-50 text-blue-600 border border-blue-200 flex items-center justify-center">
            <UserCheck className="w-5 h-5" />
          </div>
        </div>
        <div className="bg-white rounded-2xl p-4 sm:p-5 border border-slate-200 shadow-sm flex items-center justify-between">
          <div>
            <p className="text-[11px] font-bold uppercase tracking-wider text-slate-500">Unassigned</p>
            <p className="text-2xl font-black text-amber-600 mt-1">{unassignedCount}</p>
          </div>
          <div className="w-10 h-10 rounded-xl bg-amber-50 text-amber-600 border border-amber-200 flex items-center justify-center">
            <Link2 className="w-5 h-5" />
          </div>
        </div>
      </div>

      {/* Search & Multi-Filters */}
      <div className="bg-white rounded-2xl border border-slate-200 p-4 shadow-sm space-y-3">
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-3">
          <div className="relative">
            <Search className="w-4 h-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
            <input
              type="text"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder="Search name, employee ID, site..."
              className="w-full pl-10 pr-3.5 py-2 rounded-xl bg-slate-50 border border-slate-200 text-xs sm:text-sm focus:border-amber-500 focus:outline-none"
            />
          </div>

          <select
            value={supervisorFilter}
            onChange={(e) => setSupervisorFilter(e.target.value)}
            className="w-full px-3.5 py-2 rounded-xl bg-slate-50 border border-slate-200 text-xs sm:text-sm font-medium focus:border-amber-500 focus:outline-none"
          >
            <option value="ALL">All Supervisors</option>
            <option value="UNASSIGNED">Unassigned Guards</option>
            {supervisors.map((sup) => (
              <option key={sup.id} value={String(sup.id)}>
                {sup.fullName} {sup.enabled ? '' : '(Disabled)'}
              </option>
            ))}
          </select>

          <select
            value={siteFilter}
            onChange={(e) => setSiteFilter(e.target.value)}
            className="w-full px-3.5 py-2 rounded-xl bg-slate-50 border border-slate-200 text-xs sm:text-sm font-medium focus:border-amber-500 focus:outline-none"
          >
            <option value="ALL">All Deployment Sites</option>
            {uniqueSites.map((site) => (
              <option key={site} value={site}>
                {site}
              </option>
            ))}
          </select>

          <div className="flex items-center gap-1.5">
            {['ALL', 'ACTIVE', 'INACTIVE'].map((st) => (
              <button
                key={st}
                type="button"
                onClick={() => setActiveFilter(st)}
                className={`flex-1 py-2 rounded-xl text-xs font-bold transition-colors cursor-pointer ${
                  activeFilter === st
                    ? 'bg-[#0a192f] text-amber-400'
                    : 'bg-slate-100 text-slate-600 hover:bg-slate-200'
                }`}
              >
                {st === 'ALL' ? 'All' : st === 'ACTIVE' ? 'Active' : 'Inactive'}
              </button>
            ))}
          </div>
        </div>
      </div>

      {/* Guards List */}
      {loading ? (
        <div className="py-16 flex flex-col items-center justify-center gap-3 bg-white rounded-3xl border border-slate-200">
          <Loader2 className="w-8 h-8 text-amber-500 animate-spin" />
          <p className="text-xs font-bold uppercase tracking-wider text-slate-500">
            Loading Security Guards...
          </p>
        </div>
      ) : filteredGuards.length === 0 ? (
        <div className="py-16 px-6 text-center bg-white rounded-3xl border border-slate-200">
          <div className="w-14 h-14 rounded-2xl bg-slate-100 text-slate-500 flex items-center justify-center mx-auto mb-3">
            <Shield className="w-7 h-7" />
          </div>
          <h3 className="text-base font-bold text-slate-900">No Security Guards Match Filters</h3>
          <p className="text-xs text-slate-500 mt-1 mb-5">
            Adjust search criteria or add a new security guard to the roster.
          </p>
          <Button variant="primary" size="sm" onClick={openCreateModal}>
            <Plus className="w-4 h-4" />
            <span>Add Security Guard</span>
          </Button>
        </div>
      ) : (
        <div className="bg-white rounded-3xl border border-slate-200 shadow-sm overflow-hidden">
          {/* Desktop Table */}
          <div className="hidden lg:block overflow-x-auto">
            <table className="w-full text-left border-collapse">
              <thead>
                <tr className="bg-slate-50 border-b border-slate-200 text-[11px] font-black uppercase tracking-wider text-slate-500">
                  <th className="py-3.5 px-5">Guard & Employee ID</th>
                  <th className="py-3.5 px-5">Deployment Site</th>
                  <th className="py-3.5 px-5">Assigned Supervisor</th>
                  <th className="py-3.5 px-5">Joining Date</th>
                  <th className="py-3.5 px-5">Status</th>
                  <th className="py-3.5 px-5 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 text-xs">
                {filteredGuards.map((guard) => (
                  <tr key={guard.id} className="hover:bg-slate-50/70 transition-colors">
                    <td className="py-4 px-5">
                      <div className="flex items-center gap-3">
                        {guard.hasPhoto && (
                          <SecurePhoto
                            apiPath={guard.photoUrl}
                            alt={guard.fullName}
                            className="w-10 h-12 rounded-xl object-cover border border-slate-200 shrink-0"
                            fallbackClassName="w-10 h-12 rounded-xl bg-slate-100 border border-slate-200 flex items-center justify-center text-slate-400 shrink-0"
                          />
                        )}
                        <div>
                          <p className="font-bold text-slate-900 text-sm">{guard.fullName}</p>
                          <div className="flex items-center gap-2 mt-0.5 flex-wrap">
                            <span className="font-mono text-[11px] font-bold px-2 py-0.5 rounded bg-slate-100 text-slate-700 border border-slate-200">
                              {guard.employeeId}
                            </span>
                            {guard.designation && (
                              <span className="text-[11px] font-semibold text-amber-800 bg-amber-50 px-2 py-0.5 rounded border border-amber-200">
                                {guard.designation}
                              </span>
                            )}
                            <span className="text-slate-500 flex items-center gap-1">
                              <Phone className="w-3 h-3 text-amber-600" />
                              {guard.phone}
                            </span>
                          </div>
                        </div>
                      </div>
                    </td>
                    <td className="py-4 px-5">
                      <div className="flex items-center gap-1.5 font-semibold text-slate-800">
                        <MapPin className="w-3.5 h-3.5 text-amber-600 shrink-0" />
                        <span>{guard.deploymentSite}</span>
                      </div>
                    </td>
                    <td className="py-4 px-5">
                      {guard.supervisorName ? (
                        <div>
                          <p className="font-bold text-slate-900">{guard.supervisorName}</p>
                          <p className="text-[11px] text-slate-500">{guard.supervisorEmail}</p>
                        </div>
                      ) : (
                        <span className="inline-flex items-center px-2.5 py-0.5 rounded-full text-[11px] font-bold bg-amber-50 text-amber-800 border border-amber-200">
                          Unassigned
                        </span>
                      )}
                    </td>
                    <td className="py-4 px-5 text-slate-600">
                      <span className="inline-flex items-center gap-1">
                        <Calendar className="w-3.5 h-3.5 text-slate-400" />
                        {formatDisplayDate(guard.joiningDate)}
                      </span>
                    </td>
                    <td className="py-4 px-5">
                      <span
                        className={`inline-flex px-2.5 py-0.5 rounded-full text-[11px] font-bold border ${
                          guard.active
                            ? 'bg-emerald-50 text-emerald-800 border-emerald-200'
                            : 'bg-slate-100 text-slate-600 border-slate-300'
                        }`}
                      >
                        {guard.active ? 'Active' : 'Inactive'}
                      </span>
                    </td>
                    <td className="py-4 px-5 text-right">
                      <div className="inline-flex items-center gap-1.5">
                        <button
                          type="button"
                          onClick={() => openAssignModal(guard)}
                          className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg border border-amber-300 bg-amber-50 text-amber-900 hover:bg-amber-100 font-bold cursor-pointer"
                        >
                          <UserCheck className="w-3.5 h-3.5" />
                          <span>Assign</span>
                        </button>
                        <button
                          type="button"
                          onClick={() => openEditModal(guard)}
                          className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg border border-slate-200 hover:border-slate-300 text-slate-700 font-bold cursor-pointer"
                        >
                          <Edit className="w-3.5 h-3.5" />
                          <span>Edit</span>
                        </button>
                        <button
                          type="button"
                          disabled={togglingId === guard.id}
                          onClick={() => handleToggleGuardStatus(guard)}
                          className={`inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg border font-bold cursor-pointer ${
                            guard.active
                              ? 'border-rose-200 text-rose-700 hover:bg-rose-50'
                              : 'border-emerald-200 text-emerald-700 hover:bg-emerald-50'
                          }`}
                        >
                          <Power className="w-3.5 h-3.5" />
                          <span>{guard.active ? 'Deactivate' : 'Activate'}</span>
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
            {filteredGuards.map((guard) => (
              <div key={guard.id} className="p-5 space-y-3">
                <div className="flex items-start justify-between gap-2">
                  <div>
                    <p className="font-bold text-slate-900">{guard.fullName}</p>
                    <p className="text-xs font-mono text-slate-500">{guard.employeeId} • {guard.phone}</p>
                  </div>
                  <span
                    className={`px-2.5 py-0.5 rounded-full text-[11px] font-bold border ${
                      guard.active
                        ? 'bg-emerald-50 text-emerald-800 border-emerald-200'
                        : 'bg-slate-100 text-slate-600 border-slate-300'
                    }`}
                  >
                    {guard.active ? 'Active' : 'Inactive'}
                  </span>
                </div>
                <div className="text-xs text-slate-600 space-y-1">
                  <p className="flex items-center gap-1.5">
                    <MapPin className="w-3.5 h-3.5 text-amber-600" />
                    <span>{guard.deploymentSite}</span>
                  </p>
                  <p className="flex items-center gap-1.5">
                    <UserCheck className="w-3.5 h-3.5 text-amber-600" />
                    <span>Supervisor: {guard.supervisorName || 'Unassigned'}</span>
                  </p>
                  <p className="flex items-center gap-1.5">
                    <Calendar className="w-3.5 h-3.5 text-slate-400" />
                    <span>Joined {formatDisplayDate(guard.joiningDate)}</span>
                  </p>
                </div>
                <div className="flex flex-wrap gap-2 pt-1">
                  <button
                    type="button"
                    onClick={() => openAssignModal(guard)}
                    className="flex-1 py-2 rounded-lg border border-amber-300 bg-amber-50 text-amber-900 text-xs font-bold"
                  >
                    Assign Supervisor
                  </button>
                  <button
                    type="button"
                    onClick={() => openEditModal(guard)}
                    className="px-4 py-2 rounded-lg border border-slate-200 text-xs font-bold text-slate-700"
                  >
                    Edit
                  </button>
                  <button
                    type="button"
                    disabled={togglingId === guard.id}
                    onClick={() => handleToggleGuardStatus(guard)}
                    className={`px-4 py-2 rounded-lg border text-xs font-bold ${
                      guard.active
                        ? 'border-rose-200 text-rose-700'
                        : 'border-emerald-200 text-emerald-700'
                    }`}
                  >
                    {guard.active ? 'Deactivate' : 'Activate'}
                  </button>
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* Create / Edit Guard Modal */}
      {modalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-950/70 backdrop-blur-xs">
          <div className="bg-white rounded-3xl max-w-xl w-full border border-slate-200 shadow-2xl overflow-hidden max-h-[92vh] flex flex-col">
            <div className="px-6 py-5 bg-[#0a192f] text-white flex items-center justify-between shrink-0">
              <div className="flex items-center gap-2.5">
                <Shield className="w-5 h-5 text-amber-400" />
                <h2 className="text-lg font-black">
                  {editingGuard ? 'Edit Security Guard' : 'Register Security Guard'}
                </h2>
              </div>
              <button type="button" onClick={() => setModalOpen(false)} className="text-slate-400 hover:text-white p-1">
                <X className="w-5 h-5" />
              </button>
            </div>

            <form onSubmit={handleSaveGuard} className="p-6 space-y-4 overflow-y-auto">
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <div>
                  <label className="block text-xs font-bold text-slate-700 uppercase mb-1">
                    Employee ID *
                  </label>
                  <input
                    type="text"
                    value={formData.employeeId}
                    onChange={(e) => setFormData((p) => ({ ...p, employeeId: e.target.value }))}
                    placeholder="e.g. BSS-G-101"
                    className="w-full px-3.5 py-2.5 rounded-xl bg-slate-50 border border-slate-300 text-sm focus:border-amber-500 focus:outline-none"
                  />
                  {formErrors.employeeId && (
                    <p className="text-xs text-rose-600 mt-1">{formErrors.employeeId}</p>
                  )}
                </div>
                <div>
                  <label className="block text-xs font-bold text-slate-700 uppercase mb-1">
                    Joining Date *
                  </label>
                  <input
                    type="date"
                    value={formData.joiningDate}
                    onChange={(e) => setFormData((p) => ({ ...p, joiningDate: e.target.value }))}
                    className="w-full px-3.5 py-2.5 rounded-xl bg-slate-50 border border-slate-300 text-sm focus:border-amber-500 focus:outline-none"
                  />
                  {formErrors.joiningDate && (
                    <p className="text-xs text-rose-600 mt-1">{formErrors.joiningDate}</p>
                  )}
                </div>
              </div>

              <div>
                <label className="block text-xs font-bold text-slate-700 uppercase mb-1">
                  Full Name *
                </label>
                <input
                  type="text"
                  value={formData.fullName}
                  onChange={(e) => setFormData((p) => ({ ...p, fullName: e.target.value }))}
                  placeholder="Enter guard full name"
                  className="w-full px-3.5 py-2.5 rounded-xl bg-slate-50 border border-slate-300 text-sm focus:border-amber-500 focus:outline-none"
                />
                {formErrors.fullName && (
                  <p className="text-xs text-rose-600 mt-1">{formErrors.fullName}</p>
                )}
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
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
                    Deployment Site *
                  </label>
                  <input
                    type="text"
                    value={formData.deploymentSite}
                    onChange={(e) => setFormData((p) => ({ ...p, deploymentSite: e.target.value }))}
                    placeholder="e.g. Gorakhpur Tech Park"
                    className="w-full px-3.5 py-2.5 rounded-xl bg-slate-50 border border-slate-300 text-sm focus:border-amber-500 focus:outline-none"
                  />
                  {formErrors.deploymentSite && (
                    <p className="text-xs text-rose-600 mt-1">{formErrors.deploymentSite}</p>
                  )}
                </div>
              </div>

              <div>
                <label className="block text-xs font-bold text-slate-700 uppercase mb-1">
                  Designation
                </label>
                <input
                  type="text"
                  value={formData.designation}
                  onChange={(e) => setFormData((p) => ({ ...p, designation: e.target.value }))}
                  placeholder="e.g. Security Guard / Armed Guard"
                  className="w-full px-3.5 py-2.5 rounded-xl bg-slate-50 border border-slate-300 text-sm focus:border-amber-500 focus:outline-none"
                />
              </div>

              <div>
                <label className="block text-xs font-bold text-slate-700 uppercase mb-1">
                  Assigned Supervisor
                </label>
                <select
                  value={formData.supervisorId}
                  onChange={(e) => setFormData((p) => ({ ...p, supervisorId: e.target.value }))}
                  className="w-full px-3.5 py-2.5 rounded-xl bg-slate-50 border border-slate-300 text-sm focus:border-amber-500 focus:outline-none"
                >
                  <option value="">-- Unassigned --</option>
                  {activeSupervisors.map((sup) => (
                    <option key={sup.id} value={String(sup.id)}>
                      {sup.fullName} ({sup.email})
                    </option>
                  ))}
                </select>
              </div>

              <label className="flex items-center gap-2.5 text-xs font-semibold text-slate-700 cursor-pointer">
                <input
                  type="checkbox"
                  checked={formData.active}
                  onChange={(e) => setFormData((p) => ({ ...p, active: e.target.checked }))}
                  className="rounded border-slate-300 text-amber-600 focus:ring-amber-500"
                />
                <span>Active on duty (eligible for daily attendance marking)</span>
              </label>

              <div className="pt-4 border-t border-slate-200 flex justify-end gap-3">
                <Button type="button" variant="ghost" size="sm" onClick={() => setModalOpen(false)}>
                  Cancel
                </Button>
                <Button type="submit" variant="primary" size="sm" disabled={saving}>
                  {saving && <Loader2 className="w-4 h-4 animate-spin" />}
                  <span>{editingGuard ? 'Save Guard' : 'Create Guard'}</span>
                </Button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Assign Supervisor Modal */}
      {assignModalGuard && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-950/70 backdrop-blur-xs">
          <div className="bg-white rounded-3xl max-w-md w-full border border-slate-200 shadow-2xl overflow-hidden">
            <div className="px-6 py-4 bg-[#0a192f] text-white flex items-center justify-between">
              <h3 className="text-base font-black">Assign Supervisor</h3>
              <button type="button" onClick={() => setAssignModalGuard(null)} className="text-slate-400 hover:text-white">
                <X className="w-5 h-5" />
              </button>
            </div>
            <form onSubmit={handleAssignSupervisor} className="p-6 space-y-4">
              <div className="p-3.5 rounded-xl bg-slate-50 border border-slate-200 text-xs">
                <p className="font-bold text-slate-900">{assignModalGuard.fullName}</p>
                <p className="text-slate-500">
                  {assignModalGuard.employeeId} • {assignModalGuard.deploymentSite}
                </p>
              </div>
              <div>
                <label className="block text-xs font-bold text-slate-700 uppercase mb-1.5">
                  Select Supervisor
                </label>
                <select
                  value={assignSupervisorId}
                  onChange={(e) => setAssignSupervisorId(e.target.value)}
                  className="w-full px-3.5 py-2.5 rounded-xl bg-slate-50 border border-slate-300 text-sm focus:border-amber-500 focus:outline-none"
                >
                  <option value="">-- Unassigned --</option>
                  {activeSupervisors.map((sup) => (
                    <option key={sup.id} value={String(sup.id)}>
                      {sup.fullName} ({sup.email})
                    </option>
                  ))}
                </select>
              </div>
              <div className="flex justify-end gap-3 pt-2">
                <Button type="button" variant="ghost" size="sm" onClick={() => setAssignModalGuard(null)}>
                  Cancel
                </Button>
                <Button type="submit" variant="primary" size="sm" disabled={assigning}>
                  {assigning && <Loader2 className="w-4 h-4 animate-spin" />}
                  <span>Save Assignment</span>
                </Button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  )
}

export default AdminGuards
