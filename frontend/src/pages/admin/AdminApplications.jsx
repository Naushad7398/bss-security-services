import React, { useState, useEffect, useCallback, useMemo } from 'react'
import {
  FileText,
  Download,
  Search,
  Filter,
  CheckCircle2,
  AlertCircle,
  Loader2,
  Calendar,
  User,
  Phone,
  Briefcase,
  Clock,
  X,
  Eye,
  RefreshCw,
  MapPin,
  Ruler,
  ThumbsUp,
  ThumbsDown,
  UserCheck,
} from 'lucide-react'
import Button from '../../components/common/Button'
import SecurePhoto from '../../components/common/SecureMedia'
import EmployeeOnboardingModal from '../../components/admin/EmployeeOnboardingModal'
import { adminApplicationsApi } from '../../services/api'

const STATUS_OPTIONS = ['ALL', 'PENDING', 'APPROVED', 'REJECTED']

const STATUS_CONFIG = {
  PENDING: {
    label: 'Pending',
    className: 'bg-amber-50 text-amber-900 border-amber-300 font-bold',
  },
  APPROVED: {
    label: 'Approved',
    className: 'bg-emerald-50 text-emerald-900 border-emerald-300 font-bold',
  },
  REJECTED: {
    label: 'Rejected',
    className: 'bg-rose-50 text-rose-800 border-rose-200 font-bold',
  },
}

const DOC_BADGE = {
  NOT_SUBMITTED: 'bg-slate-100 text-slate-600 border-slate-200',
  SUBMITTED: 'bg-blue-50 text-blue-800 border-blue-200',
  VERIFIED: 'bg-emerald-50 text-emerald-800 border-emerald-200',
  REUPLOAD_REQUIRED: 'bg-amber-50 text-amber-900 border-amber-200',
}

export const AdminApplications = () => {
  const [applications, setApplications] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [actionSuccess, setActionSuccess] = useState('')

  // Filters
  const [statusFilter, setStatusFilter] = useState('ALL')
  const [jobTitleFilter, setJobTitleFilter] = useState('ALL')
  const [dateFilter, setDateFilter] = useState('')
  const [searchQuery, setSearchQuery] = useState('')

  // Detail modal
  const [selectedApp, setSelectedApp] = useState(null)
  const [modalLoading, setModalLoading] = useState(false)

  // Approve confirmation dialog
  const [approveTarget, setApproveTarget] = useState(null)
  const [approving, setApproving] = useState(false)

  // Reject reason dialog
  const [rejectTarget, setRejectTarget] = useState(null)
  const [rejectionReason, setRejectionReason] = useState('')
  const [rejecting, setRejecting] = useState(false)

  // Employee onboarding modal
  const [onboardAppId, setOnboardAppId] = useState(null)
  const [downloadingResumeId, setDownloadingResumeId] = useState(null)

  const fetchApplications = useCallback(async () => {
    setLoading(true)
    setError('')
    try {
      const data = await adminApplicationsApi.getAllApplications()
      setApplications(Array.isArray(data) ? data : [])
    } catch (err) {
      setError(err.message || 'Failed to fetch candidate applications.')
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    fetchApplications()
  }, [fetchApplications])

  useEffect(() => {
    if (!actionSuccess) return
    const timer = setTimeout(() => setActionSuccess(''), 4500)
    return () => clearTimeout(timer)
  }, [actionSuccess])

  const uniqueJobTitles = useMemo(() => {
    const set = new Set()
    applications.forEach((a) => {
      if (a.jobTitle) set.add(a.jobTitle)
    })
    return Array.from(set).sort((a, b) => a.localeCompare(b))
  }, [applications])

  const filteredApplications = useMemo(() => {
    const q = searchQuery.toLowerCase().trim()
    return applications.filter((app) => {
      if (statusFilter !== 'ALL' && app.status !== statusFilter) return false
      if (jobTitleFilter !== 'ALL' && app.jobTitle !== jobTitleFilter) return false
      if (dateFilter) {
        const appliedDay = app.appliedAt ? app.appliedAt.slice(0, 10) : ''
        if (appliedDay !== dateFilter) return false
      }
      if (q) {
        const matches =
          app.applicantName?.toLowerCase().includes(q) ||
          app.email?.toLowerCase().includes(q) ||
          app.phone?.toLowerCase().includes(q) ||
          app.address?.toLowerCase().includes(q) ||
          app.jobTitle?.toLowerCase().includes(q) ||
          String(app.id).includes(q)
        if (!matches) return false
      }
      return true
    })
  }, [applications, statusFilter, jobTitleFilter, dateFilter, searchQuery])

  const handleOpenDetails = async (applicationId) => {
    setModalLoading(true)
    try {
      const app = await adminApplicationsApi.getApplicationById(applicationId)
      setSelectedApp(app)
    } catch (err) {
      setError(err.message || 'Failed to load application details.')
    } finally {
      setModalLoading(false)
    }
  }

  const handleConfirmApprove = async () => {
    if (!approveTarget) return
    setApproving(true)
    setError('')
    try {
      const updated = await adminApplicationsApi.approveApplication(approveTarget.id)
      setApplications((prev) => prev.map((a) => (a.id === updated.id ? updated : a)))
      if (selectedApp && selectedApp.id === updated.id) setSelectedApp(updated)
      setActionSuccess(
        `Application #APP-${updated.id} (${updated.applicantName}) approved. Document upload is now enabled for this applicant.`
      )
      setApproveTarget(null)
    } catch (err) {
      setError(err.message || 'Failed to approve application.')
    } finally {
      setApproving(false)
    }
  }

  const handleConfirmReject = async (e) => {
    e.preventDefault()
    if (!rejectTarget || !rejectionReason.trim()) return
    setRejecting(true)
    setError('')
    try {
      const updated = await adminApplicationsApi.rejectApplication(
        rejectTarget.id,
        rejectionReason.trim()
      )
      setApplications((prev) => prev.map((a) => (a.id === updated.id ? updated : a)))
      if (selectedApp && selectedApp.id === updated.id) setSelectedApp(updated)
      setActionSuccess(
        `Application #APP-${updated.id} (${updated.applicantName}) rejected and document upload disabled.`
      )
      setRejectTarget(null)
      setRejectionReason('')
    } catch (err) {
      setError(err.message || 'Failed to reject application.')
    } finally {
      setRejecting(false)
    }
  }

  const handleDownloadResume = async (app) => {
    if (!app.hasResume) return
    setDownloadingResumeId(app.id)
    try {
      await adminApplicationsApi.downloadResume(app.id, app.applicantName)
    } catch (err) {
      setError(err.message || 'Failed to download legacy resume.')
    } finally {
      setDownloadingResumeId(null)
    }
  }

  const formatDate = (isoString) => {
    if (!isoString) return 'N/A'
    try {
      return new Date(isoString).toLocaleDateString('en-IN', {
        year: 'numeric',
        month: 'short',
        day: 'numeric',
      })
    } catch {
      return isoString
    }
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 pb-4 border-b border-slate-200">
        <div>
          <h1 className="text-2xl font-black text-slate-900 tracking-tight">
            Manage Applications
          </h1>
          <p className="text-xs sm:text-sm text-slate-500 mt-1">
            Review Stage 1 security candidate applications, approve for document verification, or reject with reason.
          </p>
        </div>
        <Button variant="outline" size="sm" onClick={fetchApplications} disabled={loading}>
          <RefreshCw className={`w-3.5 h-3.5 ${loading ? 'animate-spin' : ''}`} />
          <span>Refresh</span>
        </Button>
      </div>

      {actionSuccess && (
        <div className="p-4 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs font-semibold flex items-center justify-between">
          <div className="flex items-center gap-2">
            <CheckCircle2 className="w-4 h-4 text-emerald-600 shrink-0" />
            <span>{actionSuccess}</span>
          </div>
          <button type="button" onClick={() => setActionSuccess('')}>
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

      {/* Search & Filters */}
      <div className="bg-white rounded-2xl border border-slate-200 p-4 shadow-sm space-y-3">
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-3">
          <div className="relative">
            <Search className="w-4 h-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
            <input
              type="text"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder="Search name, mobile, address, ID..."
              className="w-full pl-10 pr-4 py-2 rounded-xl border border-slate-200 bg-slate-50 text-xs sm:text-sm focus:outline-none focus:border-amber-500"
            />
          </div>

          <select
            value={jobTitleFilter}
            onChange={(e) => setJobTitleFilter(e.target.value)}
            className="w-full px-3.5 py-2 rounded-xl border border-slate-200 bg-slate-50 text-xs sm:text-sm font-medium focus:outline-none focus:border-amber-500"
          >
            <option value="ALL">All Applied Jobs</option>
            {uniqueJobTitles.map((title) => (
              <option key={title} value={title}>
                {title}
              </option>
            ))}
          </select>

          <input
            type="date"
            value={dateFilter}
            onChange={(e) => setDateFilter(e.target.value)}
            className="w-full px-3.5 py-2 rounded-xl border border-slate-200 bg-slate-50 text-xs sm:text-sm font-medium focus:outline-none focus:border-amber-500"
            aria-label="Filter by application date"
          />

          <div className="flex items-center justify-between px-3 py-2 rounded-xl bg-slate-50 border border-slate-200 text-xs font-bold text-slate-600">
            <span>
              Showing <span className="text-slate-900">{filteredApplications.length}</span> of {applications.length}
            </span>
            {(searchQuery || statusFilter !== 'ALL' || jobTitleFilter !== 'ALL' || dateFilter) && (
              <button
                type="button"
                onClick={() => {
                  setSearchQuery('')
                  setStatusFilter('ALL')
                  setJobTitleFilter('ALL')
                  setDateFilter('')
                }}
                className="text-amber-700 hover:underline cursor-pointer"
              >
                Reset
              </button>
            )}
          </div>
        </div>

        <div className="flex items-center gap-1.5 overflow-x-auto pt-2 border-t border-slate-100">
          <span className="text-[11px] font-bold text-slate-400 uppercase tracking-wider mr-1 shrink-0 flex items-center gap-1">
            <Filter className="w-3 h-3" /> Status:
          </span>
          {STATUS_OPTIONS.map((status) => {
            const count =
              status === 'ALL'
                ? applications.length
                : applications.filter((a) => a.status === status).length

            return (
              <button
                key={status}
                type="button"
                onClick={() => setStatusFilter(status)}
                className={`px-3 py-1.5 rounded-lg text-xs font-bold whitespace-nowrap transition-colors flex items-center gap-1.5 cursor-pointer ${
                  statusFilter === status
                    ? 'bg-[#0a192f] text-white shadow-sm'
                    : 'bg-slate-100 text-slate-600 hover:bg-slate-200'
                }`}
              >
                <span>{status === 'ALL' ? 'All Applications' : STATUS_CONFIG[status]?.label || status}</span>
                <span
                  className={`text-[10px] px-1.5 rounded-full font-mono ${
                    statusFilter === status ? 'bg-amber-400 text-slate-950 font-black' : 'bg-slate-200 text-slate-700'
                  }`}
                >
                  {count}
                </span>
              </button>
            )
          })}
        </div>
      </div>

      {/* Applications Table / Mobile Cards */}
      <div className="bg-white rounded-2xl border border-slate-200 shadow-sm overflow-hidden">
        {loading ? (
          <div className="py-20 flex flex-col items-center justify-center gap-3">
            <Loader2 className="w-8 h-8 text-amber-500 animate-spin" />
            <p className="text-xs font-bold uppercase tracking-wider text-slate-500">
              Loading Candidate Applications...
            </p>
          </div>
        ) : filteredApplications.length === 0 ? (
          <div className="py-16 px-4 text-center text-xs text-slate-500">
            No applications match your current search and filters.
          </div>
        ) : (
          <>
            <div className="hidden xl:block overflow-x-auto">
              <table className="w-full text-left text-xs border-collapse">
                <thead>
                  <tr className="bg-slate-50 border-b border-slate-200 text-[11px] font-black uppercase tracking-wider text-slate-500">
                    <th className="py-3.5 px-4">App ID</th>
                    <th className="py-3.5 px-4">Candidate & Photo</th>
                    <th className="py-3.5 px-4">Address</th>
                    <th className="py-3.5 px-4">Height</th>
                    <th className="py-3.5 px-4">Applied Job</th>
                    <th className="py-3.5 px-4">Applied Date</th>
                    <th className="py-3.5 px-4">Status</th>
                    <th className="py-3.5 px-4 text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {filteredApplications.map((app) => {
                    const statusConf = STATUS_CONFIG[app.status] || {
                      label: app.status,
                      className: 'bg-slate-100 text-slate-700 border-slate-200',
                    }
                    const docCls = DOC_BADGE[app.documentVerificationStatus] || DOC_BADGE.NOT_SUBMITTED

                    return (
                      <tr key={app.id} className="hover:bg-slate-50/60 transition-colors">
                        <td className="py-3.5 px-4 font-mono font-bold text-slate-600 whitespace-nowrap">
                          #APP-{app.id}
                        </td>
                        <td className="py-3.5 px-4">
                          <div className="flex items-center gap-3">
                            <SecurePhoto
                              apiPath={app.photoUrl}
                              alt={app.applicantName}
                              className="w-11 h-14 rounded-xl object-cover border border-slate-200 shrink-0"
                              fallbackClassName="w-11 h-14 rounded-xl bg-slate-100 border border-slate-200 flex items-center justify-center text-slate-400 shrink-0"
                            />
                            <div>
                              <p className="font-bold text-slate-900 text-sm">{app.applicantName}</p>
                              <p className="text-[11px] text-slate-600 flex items-center gap-1 mt-0.5">
                                <Phone className="w-3 h-3 text-amber-600" />
                                {app.phone}
                              </p>
                            </div>
                          </div>
                        </td>
                        <td className="py-3.5 px-4 max-w-[200px]">
                          <p className="text-slate-700 line-clamp-2">{app.address || '—'}</p>
                        </td>
                        <td className="py-3.5 px-4 whitespace-nowrap font-semibold text-slate-800">
                          {app.heightFormatted || '—'}
                        </td>
                        <td className="py-3.5 px-4">
                          <p className="font-bold text-slate-900">{app.jobTitle}</p>
                          <p className="text-[11px] text-slate-500">{app.department}</p>
                        </td>
                        <td className="py-3.5 px-4 whitespace-nowrap text-slate-600">
                          {formatDate(app.appliedAt)}
                        </td>
                        <td className="py-3.5 px-4 space-y-1">
                          <span className={`inline-flex px-2.5 py-0.5 rounded-full text-[11px] border ${statusConf.className}`}>
                            {statusConf.label}
                          </span>
                          {app.status === 'APPROVED' && (
                            <span className={`block w-fit px-2 py-0.5 rounded-full text-[10px] border font-semibold ${docCls}`}>
                              Docs: {app.documentVerificationStatus}
                            </span>
                          )}
                          {app.onboarded && (
                            <span className="block w-fit px-2 py-0.5 rounded-full text-[10px] bg-[#0a192f] text-amber-400 font-bold">
                              {app.onboardedEmployeeId}
                            </span>
                          )}
                        </td>
                        <td className="py-3.5 px-4 text-right whitespace-nowrap">
                          <div className="inline-flex items-center gap-1.5">
                            <button
                              type="button"
                              onClick={() => handleOpenDetails(app.id)}
                              className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg border border-slate-200 hover:bg-slate-50 text-slate-700 font-bold cursor-pointer"
                            >
                              <Eye className="w-3.5 h-3.5" />
                              <span>View</span>
                            </button>

                            {app.status !== 'APPROVED' && !app.onboarded && (
                              <button
                                type="button"
                                onClick={() => setApproveTarget(app)}
                                className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg bg-emerald-600 hover:bg-emerald-700 text-white font-bold cursor-pointer"
                              >
                                <ThumbsUp className="w-3.5 h-3.5" />
                                <span>Approve</span>
                              </button>
                            )}

                            {app.status !== 'REJECTED' && !app.onboarded && (
                              <button
                                type="button"
                                onClick={() => {
                                  setRejectTarget(app)
                                  setRejectionReason('')
                                }}
                                className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg border border-rose-200 text-rose-700 hover:bg-rose-50 font-bold cursor-pointer"
                              >
                                <ThumbsDown className="w-3.5 h-3.5" />
                                <span>Reject</span>
                              </button>
                            )}

                            {app.status === 'APPROVED' &&
                              app.documentVerificationStatus === 'VERIFIED' &&
                              !app.onboarded && (
                                <Button
                                  type="button"
                                  variant="primary"
                                  size="sm"
                                  onClick={() => setOnboardAppId(app.id)}
                                >
                                  <UserCheck className="w-3.5 h-3.5" />
                                  <span>Create Employee</span>
                                </Button>
                              )}
                          </div>
                        </td>
                      </tr>
                    )
                  })}
                </tbody>
              </table>
            </div>

            {/* Mobile Cards */}
            <div className="xl:hidden divide-y divide-slate-200">
              {filteredApplications.map((app) => {
                const statusConf = STATUS_CONFIG[app.status] || {
                  label: app.status,
                  className: 'bg-slate-100 text-slate-700 border-slate-200',
                }
                return (
                  <div key={app.id} className="p-4 space-y-3 text-xs">
                    <div className="flex items-start justify-between gap-3">
                      <div className="flex items-center gap-3 min-w-0">
                        <SecurePhoto
                          apiPath={app.photoUrl}
                          alt={app.applicantName}
                          className="w-12 h-14 rounded-xl object-cover border border-slate-200 shrink-0"
                          fallbackClassName="w-12 h-14 rounded-xl bg-slate-100 border border-slate-200 flex items-center justify-center text-slate-400 shrink-0"
                        />
                        <div className="min-w-0">
                          <p className="font-bold text-slate-900 text-sm truncate">{app.applicantName}</p>
                          <p className="text-slate-600 font-medium">{app.jobTitle}</p>
                          <p className="font-mono text-[11px] text-slate-400">#APP-{app.id} • {app.phone}</p>
                        </div>
                      </div>
                      <span className={`px-2.5 py-0.5 rounded-full text-[11px] border ${statusConf.className}`}>
                        {statusConf.label}
                      </span>
                    </div>
                    <div className="text-slate-600 space-y-1">
                      {app.address && (
                        <p className="flex items-start gap-1.5">
                          <MapPin className="w-3.5 h-3.5 text-amber-600 shrink-0 mt-0.5" />
                          <span>{app.address}</span>
                        </p>
                      )}
                      <div className="flex flex-wrap gap-3">
                        {app.heightFormatted && (
                          <span className="flex items-center gap-1">
                            <Ruler className="w-3.5 h-3.5 text-amber-600" />
                            {app.heightFormatted}
                          </span>
                        )}
                        <span className="flex items-center gap-1">
                          <Calendar className="w-3.5 h-3.5 text-slate-400" />
                          {formatDate(app.appliedAt)}
                        </span>
                      </div>
                    </div>
                    <div className="flex flex-wrap gap-2 pt-1">
                      <button
                        type="button"
                        onClick={() => handleOpenDetails(app.id)}
                        className="px-3 py-1.5 rounded-lg border border-slate-200 font-bold text-slate-700"
                      >
                        View Details
                      </button>
                      {app.status !== 'APPROVED' && !app.onboarded && (
                        <button
                          type="button"
                          onClick={() => setApproveTarget(app)}
                          className="px-3 py-1.5 rounded-lg bg-emerald-600 text-white font-bold"
                        >
                          Approve
                        </button>
                      )}
                      {app.status !== 'REJECTED' && !app.onboarded && (
                        <button
                          type="button"
                          onClick={() => {
                            setRejectTarget(app)
                            setRejectionReason('')
                          }}
                          className="px-3 py-1.5 rounded-lg border border-rose-200 text-rose-700 font-bold"
                        >
                          Reject
                        </button>
                      )}
                      {app.status === 'APPROVED' &&
                        app.documentVerificationStatus === 'VERIFIED' &&
                        !app.onboarded && (
                          <Button type="button" variant="primary" size="sm" onClick={() => setOnboardAppId(app.id)}>
                            Create Employee
                          </Button>
                        )}
                    </div>
                  </div>
                )
              })}
            </div>
          </>
        )}
      </div>

      {/* View Details Modal */}
      {(selectedApp || modalLoading) && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-950/70 backdrop-blur-sm">
          <div className="bg-white rounded-3xl max-w-2xl w-full max-h-[90vh] flex flex-col shadow-2xl border border-slate-200 overflow-hidden">
            <div className="p-6 bg-[#0a192f] text-white flex items-center justify-between">
              <div className="flex items-center gap-3">
                <div className="w-10 h-10 rounded-xl bg-amber-500 text-slate-950 flex items-center justify-center font-black">
                  <User className="w-5 h-5" />
                </div>
                <div>
                  <h3 className="text-base font-black">{selectedApp?.applicantName || 'Candidate Dossier'}</h3>
                  <p className="text-xs text-amber-400">
                    #APP-{selectedApp?.id} • {selectedApp?.jobTitle}
                  </p>
                </div>
              </div>
              <button type="button" onClick={() => setSelectedApp(null)} className="text-slate-400 hover:text-white p-1">
                <X className="w-5 h-5" />
              </button>
            </div>

            <div className="flex-1 overflow-y-auto p-6 space-y-5 text-xs">
              {modalLoading ? (
                <div className="py-12 flex flex-col items-center gap-2">
                  <Loader2 className="w-7 h-7 text-amber-500 animate-spin" />
                  <p className="text-slate-500 font-bold">Loading Dossier...</p>
                </div>
              ) : selectedApp ? (
                <>
                  <div className="flex flex-col sm:flex-row gap-4 p-4 rounded-2xl bg-slate-50 border border-slate-200">
                    <SecurePhoto
                      apiPath={selectedApp.photoUrl}
                      alt={selectedApp.applicantName}
                      className="w-28 h-36 rounded-2xl object-cover border border-slate-300 shadow-xs shrink-0"
                      fallbackClassName="w-28 h-36 rounded-2xl bg-white border border-slate-200 flex items-center justify-center text-slate-400 shrink-0"
                    />
                    <div className="space-y-1.5 flex-1">
                      <p className="text-base font-black text-slate-900">{selectedApp.applicantName}</p>
                      <p className="text-slate-600">Mobile: <strong className="text-slate-900">{selectedApp.phone}</strong></p>
                      <p className="text-slate-600">Email: <strong className="text-slate-900">{selectedApp.email}</strong></p>
                      <p className="text-slate-600">Height: <strong className="text-slate-900">{selectedApp.heightFormatted || 'N/A'}</strong></p>
                      <p className="text-slate-600">Address: <strong className="text-slate-900">{selectedApp.address || 'N/A'}</strong></p>
                      <p className="text-slate-500 flex items-center gap-1 pt-1">
                        <Clock className="w-3.5 h-3.5" />
                        Applied on {formatDate(selectedApp.appliedAt)}
                      </p>
                    </div>
                  </div>

                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                    <div className="p-3.5 rounded-xl bg-slate-50 border border-slate-200">
                      <span className="text-slate-500 block">Application Status</span>
                      <span className="font-bold text-slate-900">{selectedApp.status}</span>
                      {selectedApp.rejectionReason && (
                        <p className="text-rose-700 mt-1">Reason: {selectedApp.rejectionReason}</p>
                      )}
                    </div>
                    <div className="p-3.5 rounded-xl bg-slate-50 border border-slate-200">
                      <span className="text-slate-500 block">Consent & Verification</span>
                      <p className="font-semibold text-slate-800">
                        Declaration Accepted: {selectedApp.declarationAccepted ? 'Yes' : 'No'}
                      </p>
                      <p className="font-semibold text-slate-800">
                        Future Consent: {selectedApp.futureRecruitmentConsent && !selectedApp.consentWithdrawn ? 'Yes' : 'No'}
                      </p>
                      <p className="font-semibold text-slate-800">
                        Doc Verification: {selectedApp.documentVerificationStatus}
                      </p>
                    </div>
                  </div>

                  {selectedApp.hasResume && (
                    <div className="p-4 rounded-xl bg-slate-50 border border-slate-200 flex items-center justify-between">
                      <div className="flex items-center gap-2">
                        <FileText className="w-4 h-4 text-amber-600" />
                        <span className="font-semibold text-slate-800">Legacy Resume Available</span>
                      </div>
                      <Button
                        variant="outline"
                        size="sm"
                        onClick={() => handleDownloadResume(selectedApp)}
                        disabled={downloadingResumeId === selectedApp.id}
                      >
                        <Download className="w-3.5 h-3.5" />
                        <span>Download</span>
                      </Button>
                    </div>
                  )}
                </>
              ) : null}
            </div>

            <div className="p-4 bg-slate-50 border-t border-slate-200 flex flex-wrap items-center justify-end gap-2">
              {selectedApp && selectedApp.status !== 'APPROVED' && !selectedApp.onboarded && (
                <Button variant="primary" size="sm" onClick={() => setApproveTarget(selectedApp)}>
                  Approve Application
                </Button>
              )}
              {selectedApp && selectedApp.status !== 'REJECTED' && !selectedApp.onboarded && (
                <Button
                  variant="outline"
                  size="sm"
                  onClick={() => {
                    setRejectTarget(selectedApp)
                    setRejectionReason('')
                  }}
                >
                  Reject
                </Button>
              )}
              <Button variant="secondary" size="sm" onClick={() => setSelectedApp(null)}>
                Close
              </Button>
            </div>
          </div>
        </div>
      )}

      {/* Approve Confirmation Dialog */}
      {approveTarget && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-950/75 backdrop-blur-xs">
          <div className="bg-white rounded-3xl max-w-md w-full p-6 border border-slate-200 shadow-2xl space-y-4">
            <h3 className="text-lg font-black text-slate-900">Approve Candidate Application?</h3>
            <p className="text-xs sm:text-sm text-slate-600 leading-relaxed">
              Approve application <strong>#APP-{approveTarget.id}</strong> for{' '}
              <strong>{approveTarget.applicantName}</strong> ({approveTarget.jobTitle})? Once approved, the applicant will be able to upload their identity document and 10th marksheet for verification.
            </p>
            <div className="flex justify-end gap-3 pt-2">
              <Button type="button" variant="ghost" size="sm" onClick={() => setApproveTarget(null)}>
                Cancel
              </Button>
              <Button type="button" variant="primary" size="sm" onClick={handleConfirmApprove} disabled={approving}>
                {approving && <Loader2 className="w-4 h-4 animate-spin" />}
                <span>Confirm Approval</span>
              </Button>
            </div>
          </div>
        </div>
      )}

      {/* Reject Reason Dialog */}
      {rejectTarget && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-950/75 backdrop-blur-xs">
          <div className="bg-white rounded-3xl max-w-md w-full border border-slate-200 shadow-2xl overflow-hidden">
            <div className="px-6 py-4 bg-[#0a192f] text-white flex items-center justify-between">
              <h3 className="text-base font-black">Reject Candidate Application</h3>
              <button type="button" onClick={() => setRejectTarget(null)} className="text-slate-400 hover:text-white">
                <X className="w-5 h-5" />
              </button>
            </div>
            <form onSubmit={handleConfirmReject} className="p-6 space-y-4">
              <p className="text-xs text-slate-600">
                Rejecting <strong>{rejectTarget.applicantName}</strong> (#APP-{rejectTarget.id}) will disable document submission. If future recruitment consent was provided, contact details will appear under Future Contact Candidates.
              </p>
              <div>
                <label className="block text-xs font-bold text-slate-700 uppercase mb-1">
                  Rejection Reason *
                </label>
                <textarea
                  rows={3}
                  required
                  minLength={3}
                  value={rejectionReason}
                  onChange={(e) => setRejectionReason(e.target.value)}
                  placeholder="Provide clear reason for rejection..."
                  className="w-full px-3.5 py-2.5 rounded-xl bg-slate-50 border border-slate-300 text-xs sm:text-sm focus:border-amber-500 focus:outline-none"
                />
              </div>
              <div className="flex justify-end gap-3 pt-2">
                <Button type="button" variant="ghost" size="sm" onClick={() => setRejectTarget(null)}>
                  Cancel
                </Button>
                <Button type="submit" variant="secondary" size="sm" disabled={rejecting || !rejectionReason.trim()}>
                  {rejecting && <Loader2 className="w-4 h-4 animate-spin" />}
                  <span>Confirm Rejection</span>
                </Button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Employee Onboarding Modal */}
      <EmployeeOnboardingModal
        applicationId={onboardAppId}
        isOpen={Boolean(onboardAppId)}
        onClose={() => setOnboardAppId(null)}
        onSuccess={(createdGuard) => {
          setActionSuccess(
            `Security Guard "${createdGuard.fullName}" (${createdGuard.employeeId}) onboarded successfully!`
          )
          fetchApplications()
        }}
      />
    </div>
  )
}

export default AdminApplications
