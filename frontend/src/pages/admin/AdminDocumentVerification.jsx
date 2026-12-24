import React, { useState, useEffect, useCallback } from 'react'
import {
  FileCheck2,
  Search,
  Eye,
  Download,
  CheckCircle2,
  RefreshCw,
  AlertCircle,
  Loader2,
  X,
  RotateCcw,
  UserCheck,
  ShieldCheck,
  Phone,
  Calendar,
} from 'lucide-react'
import Button from '../../components/common/Button'
import SecurePhoto from '../../components/common/SecureMedia'
import EmployeeOnboardingModal from '../../components/admin/EmployeeOnboardingModal'
import { adminDocumentsApi, fetchAuthorizedBlob } from '../../services/api'
import { formatIstDateTime } from '../../utils/attendance'

const DOC_STATUS_CONFIG = {
  NOT_SUBMITTED: { label: 'Not Submitted', cls: 'bg-slate-100 text-slate-700 border-slate-300' },
  SUBMITTED: { label: 'Submitted', cls: 'bg-blue-50 text-blue-800 border-blue-200 font-bold' },
  VERIFIED: { label: 'Verified', cls: 'bg-emerald-50 text-emerald-800 border-emerald-300 font-bold' },
  REUPLOAD_REQUIRED: { label: 'Re-upload Required', cls: 'bg-amber-50 text-amber-900 border-amber-300 font-bold' },
}

export const AdminDocumentVerification = () => {
  const [applications, setApplications] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [successMessage, setSuccessMessage] = useState('')

  const [statusFilter, setStatusFilter] = useState('ALL')
  const [searchQuery, setSearchQuery] = useState('')

  // Document viewer modal
  const [inspectApp, setInspectApp] = useState(null)
  const [previewFile, setPreviewFile] = useState(null)
  const [loadingFile, setLoadingFile] = useState(false)

  // Verify confirmation & Re-upload modal
  const [verifyTargetApp, setVerifyTargetApp] = useState(null)
  const [verifying, setVerifying] = useState(false)

  const [reuploadTargetApp, setReuploadTargetApp] = useState(null)
  const [reuploadReason, setReuploadReason] = useState('')
  const [reuploadDocType, setReuploadDocType] = useState('ALL')
  const [submittingReupload, setSubmittingReupload] = useState(false)

  // Onboarding modal
  const [onboardAppId, setOnboardAppId] = useState(null)

  const fetchApplications = useCallback(async () => {
    setLoading(true)
    setError('')
    try {
      const data = await adminDocumentsApi.getApprovedApplications({
        status: statusFilter !== 'ALL' ? statusFilter : undefined,
        search: searchQuery.trim() || undefined,
      })
      setApplications(Array.isArray(data) ? data : [])
    } catch (err) {
      setError(err.message || 'Failed to load document verification queue.')
    } finally {
      setLoading(false)
    }
  }, [statusFilter, searchQuery])

  useEffect(() => {
    fetchApplications()
  }, [fetchApplications])

  useEffect(() => {
    if (!successMessage) return
    const t = setTimeout(() => setSuccessMessage(''), 5000)
    return () => clearTimeout(t)
  }, [successMessage])

  const handleViewDocument = async (doc) => {
    setLoadingFile(true)
    setError('')
    try {
      const { blob, mimeType, filename } = await fetchAuthorizedBlob(
        `/api/admin/documents/${doc.id}/content?download=false`
      )
      if (previewFile?.url) URL.revokeObjectURL(previewFile.url)
      setPreviewFile({
        title: doc.originalFilename || filename,
        mimeType,
        url: URL.createObjectURL(blob),
      })
    } catch (err) {
      setError(err.message || 'Unable to decrypt and view document.')
    } finally {
      setLoadingFile(false)
    }
  }

  const handleDownloadDocument = async (doc) => {
    setLoadingFile(true)
    setError('')
    try {
      const { blob, filename } = await fetchAuthorizedBlob(
        `/api/admin/documents/${doc.id}/content?download=true`
      )
      const url = URL.createObjectURL(blob)
      const a = document.createElement('a')
      a.href = url
      a.download = doc.originalFilename || filename
      document.body.appendChild(a)
      a.click()
      a.remove()
      URL.revokeObjectURL(url)
    } catch (err) {
      setError(err.message || 'Unable to download document.')
    } finally {
      setLoadingFile(false)
    }
  }

  const closePreviewFile = () => {
    if (previewFile?.url) URL.revokeObjectURL(previewFile.url)
    setPreviewFile(null)
  }

  const handleConfirmVerify = async () => {
    if (!verifyTargetApp) return
    setVerifying(true)
    setError('')
    try {
      const updated = await adminDocumentsApi.verifyDocuments(verifyTargetApp.id)
      setApplications((prev) => prev.map((a) => (a.id === updated.id ? updated : a)))
      if (inspectApp && inspectApp.id === updated.id) setInspectApp(updated)
      setSuccessMessage(`Documents verified for ${updated.applicantName} (#APP-${updated.id}).`)
      setVerifyTargetApp(null)
    } catch (err) {
      setError(err.message || 'Failed to verify documents.')
    } finally {
      setVerifying(false)
    }
  }

  const handleSubmitReuploadRequest = async (e) => {
    e.preventDefault()
    if (!reuploadTargetApp || !reuploadReason.trim()) return
    setSubmittingReupload(true)
    setError('')
    try {
      const updated = await adminDocumentsApi.requestReupload(reuploadTargetApp.id, {
        reason: reuploadReason.trim(),
        documentType: reuploadDocType,
      })
      setApplications((prev) => prev.map((a) => (a.id === updated.id ? updated : a)))
      if (inspectApp && inspectApp.id === updated.id) setInspectApp(updated)
      setSuccessMessage(`Re-upload requested for ${updated.applicantName} (#APP-${updated.id}).`)
      setReuploadTargetApp(null)
      setReuploadReason('')
      setReuploadDocType('ALL')
    } catch (err) {
      setError(err.message || 'Failed to request document re-upload.')
    } finally {
      setSubmittingReupload(false)
    }
  }

  const renderDocLabel = (doc) => {
    if (!doc) return 'Not Uploaded'
    if (doc.documentType === 'IDENTITY_DOCUMENT') {
      return doc.identityMethod === 'ALTERNATIVE_ID'
        ? `Alternative ID (${doc.alternativeDocumentLabel || 'ID'})`
        : 'Masked Aadhaar'
    }
    return '10th Marksheet'
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 pb-4 border-b border-slate-200">
        <div>
          <h1 className="text-2xl font-black text-slate-900 tracking-tight">
            Document Verification & Onboarding
          </h1>
          <p className="text-xs sm:text-sm text-slate-500 mt-1">
            Inspect encrypted candidate identity documents and 10th marksheets, request re-uploads, and onboard verified guards.
          </p>
        </div>
        <Button variant="outline" size="sm" onClick={fetchApplications} disabled={loading}>
          <RefreshCw className={`w-3.5 h-3.5 ${loading ? 'animate-spin' : ''}`} />
          <span>Refresh Queue</span>
        </Button>
      </div>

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

      {/* Search & Status Tabs */}
      <div className="bg-white rounded-2xl border border-slate-200 p-4 shadow-sm space-y-3">
        <div className="flex flex-col md:flex-row md:items-center justify-between gap-3">
          <div className="relative flex-1 max-w-md">
            <Search className="w-4 h-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
            <input
              type="text"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder="Search candidate name, mobile, position, ID..."
              className="w-full pl-10 pr-4 py-2 rounded-xl bg-slate-50 border border-slate-200 text-xs sm:text-sm focus:border-amber-500 focus:outline-none"
            />
          </div>
          <div className="flex flex-wrap items-center gap-1.5">
            {['ALL', 'SUBMITTED', 'REUPLOAD_REQUIRED', 'VERIFIED', 'NOT_SUBMITTED'].map((st) => (
              <button
                key={st}
                type="button"
                onClick={() => setStatusFilter(st)}
                className={`px-3 py-1.5 rounded-lg text-[11px] font-bold transition-colors cursor-pointer ${
                  statusFilter === st
                    ? 'bg-[#0a192f] text-amber-400'
                    : 'bg-slate-100 text-slate-600 hover:bg-slate-200'
                }`}
              >
                {st === 'ALL' ? 'All Approved' : DOC_STATUS_CONFIG[st]?.label || st}
              </button>
            ))}
          </div>
        </div>
      </div>

      {/* Verification Queue */}
      {loading ? (
        <div className="py-16 flex flex-col items-center justify-center gap-3 bg-white rounded-3xl border border-slate-200">
          <Loader2 className="w-8 h-8 text-amber-500 animate-spin" />
          <p className="text-xs font-bold uppercase tracking-wider text-slate-500">
            Loading Verification Queue...
          </p>
        </div>
      ) : applications.length === 0 ? (
        <div className="py-16 text-center bg-white rounded-3xl border border-slate-200 text-xs text-slate-500">
          No approved candidate applications match this verification filter.
        </div>
      ) : (
        <div className="bg-white rounded-3xl border border-slate-200 shadow-sm overflow-hidden">
          <div className="hidden xl:block overflow-x-auto">
            <table className="w-full text-left border-collapse text-xs">
              <thead>
                <tr className="bg-slate-50 border-b border-slate-200 text-[11px] font-black uppercase tracking-wider text-slate-500">
                  <th className="py-3.5 px-4">Candidate</th>
                  <th className="py-3.5 px-4">Applied Position</th>
                  <th className="py-3.5 px-4">Submitted Date</th>
                  <th className="py-3.5 px-4">Identity Document</th>
                  <th className="py-3.5 px-4">10th Marksheet</th>
                  <th className="py-3.5 px-4">Status</th>
                  <th className="py-3.5 px-4 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {applications.map((app) => {
                  const idDoc = app.documents?.find((d) => d.documentType === 'IDENTITY_DOCUMENT')
                  const msDoc = app.documents?.find((d) => d.documentType === 'TENTH_MARKSHEET')
                  const statusCfg = DOC_STATUS_CONFIG[app.documentVerificationStatus] || DOC_STATUS_CONFIG.NOT_SUBMITTED

                  return (
                    <tr key={app.id} className="hover:bg-slate-50/70">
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
                            <p className="text-[11px] text-slate-500 flex items-center gap-1 mt-0.5">
                              <Phone className="w-3 h-3 text-amber-600" />
                              {app.phone}
                            </p>
                            <p className="text-[10px] font-mono text-slate-400">#APP-{app.id}</p>
                          </div>
                        </div>
                      </td>
                      <td className="py-3.5 px-4 font-semibold text-slate-800">
                        {app.jobTitle}
                      </td>
                      <td className="py-3.5 px-4 text-slate-600">
                        {app.documentsSubmittedAt ? formatIstDateTime(app.documentsSubmittedAt) : '—'}
                      </td>
                      <td className="py-3.5 px-4">
                        {idDoc ? (
                          <div className="space-y-1">
                            <p className="font-semibold text-slate-800">{renderDocLabel(idDoc)}</p>
                            <div className="flex items-center gap-2">
                              <button
                                type="button"
                                onClick={() => handleViewDocument(idDoc)}
                                className="text-[11px] font-bold text-amber-700 hover:underline inline-flex items-center gap-1 cursor-pointer"
                              >
                                <Eye className="w-3 h-3" /> View
                              </button>
                              <button
                                type="button"
                                onClick={() => handleDownloadDocument(idDoc)}
                                className="text-[11px] font-bold text-slate-600 hover:underline inline-flex items-center gap-1 cursor-pointer"
                              >
                                <Download className="w-3 h-3" /> Download
                              </button>
                            </div>
                          </div>
                        ) : (
                          <span className="text-slate-400 italic">Not uploaded</span>
                        )}
                      </td>
                      <td className="py-3.5 px-4">
                        {msDoc ? (
                          <div className="space-y-1">
                            <p className="font-semibold text-slate-800 truncate max-w-[140px]">
                              {msDoc.originalFilename}
                            </p>
                            <div className="flex items-center gap-2">
                              <button
                                type="button"
                                onClick={() => handleViewDocument(msDoc)}
                                className="text-[11px] font-bold text-amber-700 hover:underline inline-flex items-center gap-1 cursor-pointer"
                              >
                                <Eye className="w-3 h-3" /> View
                              </button>
                              <button
                                type="button"
                                onClick={() => handleDownloadDocument(msDoc)}
                                className="text-[11px] font-bold text-slate-600 hover:underline inline-flex items-center gap-1 cursor-pointer"
                              >
                                <Download className="w-3 h-3" /> Download
                              </button>
                            </div>
                          </div>
                        ) : (
                          <span className="text-slate-400 italic">Not uploaded</span>
                        )}
                      </td>
                      <td className="py-3.5 px-4">
                        <span className={`inline-flex px-2.5 py-0.5 rounded-full text-[11px] border ${statusCfg.cls}`}>
                          {statusCfg.label}
                        </span>
                        {app.documentsVerifiedAt && (
                          <p className="text-[10px] text-slate-500 mt-1">
                            By {app.documentsVerifiedByAdminName || 'Admin'} • {formatIstDateTime(app.documentsVerifiedAt)}
                          </p>
                        )}
                      </td>
                      <td className="py-3.5 px-4 text-right whitespace-nowrap">
                        <div className="inline-flex items-center gap-1.5">
                          <button
                            type="button"
                            onClick={() => setInspectApp(app)}
                            className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg border border-slate-200 hover:bg-slate-50 text-slate-700 font-bold cursor-pointer"
                          >
                            <Eye className="w-3.5 h-3.5" />
                            <span>View Docs</span>
                          </button>

                          {idDoc && msDoc && app.documentVerificationStatus !== 'VERIFIED' && (
                            <>
                              <button
                                type="button"
                                onClick={() => setVerifyTargetApp(app)}
                                className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg bg-emerald-600 hover:bg-emerald-700 text-white font-bold cursor-pointer"
                              >
                                <ShieldCheck className="w-3.5 h-3.5" />
                                <span>Verify</span>
                              </button>
                              <button
                                type="button"
                                onClick={() => {
                                  setReuploadTargetApp(app)
                                  setReuploadReason('')
                                  setReuploadDocType('ALL')
                                }}
                                className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg border border-amber-300 bg-amber-50 hover:bg-amber-100 text-amber-900 font-bold cursor-pointer"
                              >
                                <RotateCcw className="w-3.5 h-3.5" />
                                <span>Re-upload</span>
                              </button>
                            </>
                          )}

                          {app.documentVerificationStatus === 'VERIFIED' && !app.onboarded && (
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

                          {app.onboarded && (
                            <span className="inline-flex items-center gap-1 px-2.5 py-1 rounded-lg bg-[#0a192f] text-amber-400 font-mono font-bold text-[11px]">
                              Onboarded • {app.onboardedEmployeeId}
                            </span>
                          )}
                        </div>
                      </td>
                    </tr>
                  )
                })}
              </tbody>
            </table>
          </div>

          {/* Mobile / Tablet Cards */}
          <div className="xl:hidden divide-y divide-slate-200">
            {applications.map((app) => {
              const idDoc = app.documents?.find((d) => d.documentType === 'IDENTITY_DOCUMENT')
              const msDoc = app.documents?.find((d) => d.documentType === 'TENTH_MARKSHEET')
              const statusCfg = DOC_STATUS_CONFIG[app.documentVerificationStatus] || DOC_STATUS_CONFIG.NOT_SUBMITTED

              return (
                <div key={app.id} className="p-5 space-y-3 text-xs">
                  <div className="flex items-start justify-between gap-3">
                    <div className="flex items-center gap-3">
                      <SecurePhoto
                        apiPath={app.photoUrl}
                        alt={app.applicantName}
                        className="w-12 h-14 rounded-xl object-cover border border-slate-200 shrink-0"
                        fallbackClassName="w-12 h-14 rounded-xl bg-slate-100 border border-slate-200 flex items-center justify-center text-slate-400 shrink-0"
                      />
                      <div>
                        <p className="font-bold text-slate-900 text-sm">{app.applicantName}</p>
                        <p className="text-slate-600">{app.jobTitle}</p>
                        <p className="text-slate-500">{app.phone}</p>
                      </div>
                    </div>
                    <span className={`px-2.5 py-0.5 rounded-full text-[11px] border ${statusCfg.cls}`}>
                      {statusCfg.label}
                    </span>
                  </div>
                  <div className="flex flex-wrap gap-2">
                    <button
                      type="button"
                      onClick={() => setInspectApp(app)}
                      className="px-3 py-1.5 rounded-lg border border-slate-200 font-bold text-slate-700"
                    >
                      View Documents
                    </button>
                    {idDoc && msDoc && app.documentVerificationStatus !== 'VERIFIED' && (
                      <>
                        <button
                          type="button"
                          onClick={() => setVerifyTargetApp(app)}
                          className="px-3 py-1.5 rounded-lg bg-emerald-600 text-white font-bold"
                        >
                          Verify Documents
                        </button>
                        <button
                          type="button"
                          onClick={() => {
                            setReuploadTargetApp(app)
                            setReuploadReason('')
                            setReuploadDocType('ALL')
                          }}
                          className="px-3 py-1.5 rounded-lg border border-amber-300 bg-amber-50 text-amber-900 font-bold"
                        >
                          Request Re-upload
                        </button>
                      </>
                    )}
                    {app.documentVerificationStatus === 'VERIFIED' && !app.onboarded && (
                      <Button type="button" variant="primary" size="sm" onClick={() => setOnboardAppId(app.id)}>
                        Create Employee
                      </Button>
                    )}
                    {app.onboarded && (
                      <span className="px-2.5 py-1 rounded-lg bg-[#0a192f] text-amber-400 font-mono font-bold">
                        {app.onboardedEmployeeId}
                      </span>
                    )}
                  </div>
                </div>
              )
            })}
          </div>
        </div>
      )}

      {/* Inspect Documents Modal */}
      {inspectApp && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-950/70 backdrop-blur-xs">
          <div className="bg-white rounded-3xl max-w-2xl w-full border border-slate-200 shadow-2xl overflow-hidden max-h-[90vh] flex flex-col">
            <div className="px-6 py-5 bg-[#0a192f] text-white flex items-center justify-between">
              <div>
                <h3 className="text-base font-black">{inspectApp.applicantName} — Verification Dossier</h3>
                <p className="text-xs text-amber-400">#APP-{inspectApp.id} • {inspectApp.jobTitle}</p>
              </div>
              <button type="button" onClick={() => setInspectApp(null)} className="text-slate-400 hover:text-white">
                <X className="w-5 h-5" />
              </button>
            </div>

            <div className="p-6 overflow-y-auto space-y-5 text-xs">
              <div className="flex items-center gap-4 p-4 rounded-2xl bg-slate-50 border border-slate-200">
                <SecurePhoto
                  apiPath={inspectApp.photoUrl}
                  alt={inspectApp.applicantName}
                  className="w-16 h-20 rounded-xl object-cover border border-slate-300 shrink-0"
                  fallbackClassName="w-16 h-20 rounded-xl bg-white border border-slate-200 flex items-center justify-center text-slate-400 shrink-0"
                />
                <div className="space-y-1">
                  <p className="text-sm font-black text-slate-900">{inspectApp.applicantName}</p>
                  <p className="text-slate-600">{inspectApp.phone} • {inspectApp.email}</p>
                  <p className="text-slate-500">
                    Submitted: {inspectApp.documentsSubmittedAt ? formatIstDateTime(inspectApp.documentsSubmittedAt) : 'Not yet submitted'}
                  </p>
                </div>
              </div>

              {(!inspectApp.documents || inspectApp.documents.length === 0) ? (
                <div className="py-8 text-center text-slate-500 border border-dashed border-slate-200 rounded-2xl">
                  Applicant has not submitted verification documents yet.
                </div>
              ) : (
                <div className="space-y-3">
                  {inspectApp.documents.map((doc) => (
                    <div key={doc.id} className="p-4 rounded-2xl bg-slate-50 border border-slate-200 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                      <div>
                        <p className="font-black text-slate-900">{renderDocLabel(doc)}</p>
                        <p className="text-slate-500 mt-0.5">
                          {doc.originalFilename} • {(doc.fileSize / 1024 / 1024).toFixed(2)} MB • Status: <strong>{doc.verificationStatus}</strong>
                        </p>
                        {doc.reuploadReason && (
                          <p className="text-amber-900 mt-1">Re-upload Reason: {doc.reuploadReason}</p>
                        )}
                      </div>
                      <div className="flex items-center gap-2 shrink-0">
                        <Button type="button" variant="outline" size="sm" onClick={() => handleViewDocument(doc)} disabled={loadingFile}>
                          <Eye className="w-3.5 h-3.5" />
                          <span>View</span>
                        </Button>
                        <Button type="button" variant="secondary" size="sm" onClick={() => handleDownloadDocument(doc)} disabled={loadingFile}>
                          <Download className="w-3.5 h-3.5" />
                          <span>Download</span>
                        </Button>
                      </div>
                    </div>
                  ))}
                </div>
              )}

              <div className="pt-4 border-t border-slate-200 flex flex-wrap items-center justify-end gap-2">
                {inspectApp.documents?.length >= 2 && inspectApp.documentVerificationStatus !== 'VERIFIED' && (
                  <>
                    <Button
                      type="button"
                      variant="outline"
                      size="sm"
                      onClick={() => {
                        setReuploadTargetApp(inspectApp)
                        setReuploadReason('')
                        setReuploadDocType('ALL')
                      }}
                    >
                      <RotateCcw className="w-3.5 h-3.5" />
                      <span>Request Re-upload</span>
                    </Button>
                    <Button type="button" variant="primary" size="sm" onClick={() => setVerifyTargetApp(inspectApp)}>
                      <ShieldCheck className="w-3.5 h-3.5" />
                      <span>Verify Documents</span>
                    </Button>
                  </>
                )}
                {inspectApp.documentVerificationStatus === 'VERIFIED' && !inspectApp.onboarded && (
                  <Button
                    type="button"
                    variant="primary"
                    size="sm"
                    onClick={() => {
                      const targetId = inspectApp.id
                      setInspectApp(null)
                      setOnboardAppId(targetId)
                    }}
                  >
                    <UserCheck className="w-3.5 h-3.5" />
                    <span>Create Employee</span>
                  </Button>
                )}
              </div>
            </div>
          </div>
        </div>
      )}

      {/* Verify Confirmation Modal */}
      {verifyTargetApp && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-950/75 backdrop-blur-xs">
          <div className="bg-white rounded-3xl max-w-md w-full p-6 border border-slate-200 shadow-2xl space-y-4">
            <h3 className="text-lg font-black text-slate-900">Confirm Document Verification</h3>
            <p className="text-xs sm:text-sm text-slate-600 leading-relaxed">
              Mark both Identity Document and 10th Marksheet for <strong>{verifyTargetApp.applicantName}</strong> as <strong>VERIFIED</strong>? Verified documents are locked against applicant edits and unlock employee creation.
            </p>
            <div className="flex justify-end gap-3 pt-2">
              <Button type="button" variant="ghost" size="sm" onClick={() => setVerifyTargetApp(null)}>
                Cancel
              </Button>
              <Button type="button" variant="primary" size="sm" onClick={handleConfirmVerify} disabled={verifying}>
                {verifying && <Loader2 className="w-4 h-4 animate-spin" />}
                <span>Confirm Verification</span>
              </Button>
            </div>
          </div>
        </div>
      )}

      {/* Request Re-upload Modal */}
      {reuploadTargetApp && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-950/75 backdrop-blur-xs">
          <div className="bg-white rounded-3xl max-w-md w-full border border-slate-200 shadow-2xl overflow-hidden">
            <div className="px-6 py-4 bg-[#0a192f] text-white flex items-center justify-between">
              <h3 className="text-base font-black">Request Document Re-upload</h3>
              <button type="button" onClick={() => setReuploadTargetApp(null)} className="text-slate-400 hover:text-white">
                <X className="w-5 h-5" />
              </button>
            </div>
            <form onSubmit={handleSubmitReuploadRequest} className="p-6 space-y-4">
              <div>
                <label className="block text-xs font-bold text-slate-700 uppercase mb-1">
                  Target Document(s)
                </label>
                <select
                  value={reuploadDocType}
                  onChange={(e) => setReuploadDocType(e.target.value)}
                  className="w-full px-3.5 py-2.5 rounded-xl bg-slate-50 border border-slate-300 text-xs sm:text-sm font-semibold focus:border-amber-500 focus:outline-none"
                >
                  <option value="ALL">Both Identity Document & 10th Marksheet</option>
                  <option value="IDENTITY_DOCUMENT">Identity Document Only</option>
                  <option value="TENTH_MARKSHEET">10th Marksheet Only</option>
                </select>
              </div>
              <div>
                <label className="block text-xs font-bold text-slate-700 uppercase mb-1">
                  Re-upload Reason *
                </label>
                <textarea
                  rows={3}
                  required
                  minLength={3}
                  value={reuploadReason}
                  onChange={(e) => setReuploadReason(e.target.value)}
                  placeholder="Specify why the document needs to be re-uploaded (e.g., Aadhaar not masked or marksheet blurry)..."
                  className="w-full px-3.5 py-2.5 rounded-xl bg-slate-50 border border-slate-300 text-xs sm:text-sm focus:border-amber-500 focus:outline-none"
                />
              </div>
              <div className="flex justify-end gap-3 pt-2">
                <Button type="button" variant="ghost" size="sm" onClick={() => setReuploadTargetApp(null)}>
                  Cancel
                </Button>
                <Button type="submit" variant="primary" size="sm" disabled={submittingReupload || !reuploadReason.trim()}>
                  {submittingReupload && <Loader2 className="w-4 h-4 animate-spin" />}
                  <span>Send Re-upload Request</span>
                </Button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Decrypted Document Preview Modal */}
      {previewFile && (
        <div className="fixed inset-0 z-[60] flex items-center justify-center p-4 bg-slate-950/80 backdrop-blur-xs">
          <div className="bg-white rounded-3xl max-w-4xl w-full max-h-[92vh] flex flex-col overflow-hidden border border-slate-200 shadow-2xl">
            <div className="px-6 py-4 bg-[#0a192f] text-white flex items-center justify-between">
              <span className="text-sm font-black truncate">{previewFile.title}</span>
              <button type="button" onClick={closePreviewFile} className="text-slate-400 hover:text-white p-1">
                <X className="w-5 h-5" />
              </button>
            </div>
            <div className="flex-1 overflow-auto p-4 bg-slate-100 flex items-center justify-center min-h-[420px]">
              {previewFile.mimeType?.startsWith('image/') ? (
                <img src={previewFile.url} alt={previewFile.title} className="max-h-[75vh] rounded-xl shadow-md object-contain" />
              ) : (
                <iframe
                  title={previewFile.title}
                  src={previewFile.url}
                  className="w-full h-[74vh] rounded-xl border border-slate-300 bg-white"
                />
              )}
            </div>
          </div>
        </div>
      )}

      {/* Employee Onboarding Modal */}
      <EmployeeOnboardingModal
        applicationId={onboardAppId}
        isOpen={Boolean(onboardAppId)}
        onClose={() => setOnboardAppId(null)}
        onSuccess={(createdGuard) => {
          setSuccessMessage(
            `Security Guard employee "${createdGuard.fullName}" (${createdGuard.employeeId}) created successfully!`
          )
          fetchApplications()
        }}
      />
    </div>
  )
}

export default AdminDocumentVerification
