import React, { useState, useEffect, useCallback } from 'react'
import Container from '../components/common/Container'
import SectionTitle from '../components/common/SectionTitle'
import Button from '../components/common/Button'
import SecurePhoto from '../components/common/SecureMedia'
import {
  Briefcase,
  Calendar,
  AlertCircle,
  Loader2,
  ArrowRight,
  Shield,
  FileText,
  X,
  Upload,
  CheckCircle2,
  RefreshCw,
  ShieldCheck,
} from 'lucide-react'
import { applicationsApi } from '../services/api'

const STATUS_CONFIG = {
  PENDING: {
    label: 'Pending',
    className: 'bg-amber-50 text-amber-800 border-amber-300',
    message: 'Your application is under review.',
  },
  APPROVED: {
    label: 'Approved',
    className: 'bg-emerald-50 text-emerald-800 border-emerald-300',
    message: 'Congratulations! Your application has been approved. Please complete document submission.',
  },
  REJECTED: {
    label: 'Rejected',
    className: 'bg-rose-50 text-rose-800 border-rose-300',
    message: 'Thank you for applying. Your application was not selected for this role at this time.',
  },
}

const DOC_STATUS_CONFIG = {
  NOT_SUBMITTED: {
    label: 'Not Submitted',
    className: 'bg-slate-100 text-slate-700 border-slate-300',
  },
  SUBMITTED: {
    label: 'Submitted (Awaiting Verification)',
    className: 'bg-blue-50 text-blue-800 border-blue-200',
  },
  VERIFIED: {
    label: 'Verified',
    className: 'bg-emerald-50 text-emerald-800 border-emerald-300 font-bold',
  },
  REUPLOAD_REQUIRED: {
    label: 'Re-upload Required',
    className: 'bg-amber-50 text-amber-900 border-amber-300 font-bold',
  },
}

export const MyApplications = () => {
  const [applications, setApplications] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [successMessage, setSuccessMessage] = useState('')
  const [withdrawingId, setWithdrawingId] = useState(null)

  const [selectedApp, setSelectedApp] = useState(null)

  const fetchApplications = useCallback(async () => {
    setLoading(true)
    setError('')
    try {
      const data = await applicationsApi.getMyApplications()
      setApplications(Array.isArray(data) ? data : [])
    } catch (err) {
      setError(err.message || 'Unable to retrieve your applications. Please try again.')
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    fetchApplications()
  }, [fetchApplications])

  const handleOpenDetails = async (appId) => {
    try {
      const fullDetails = await applicationsApi.getMyApplicationById(appId)
      setSelectedApp(fullDetails)
    } catch (err) {
      setError(err.message || 'Could not load application details.')
    }
  }

  const handleWithdrawConsent = async (appId) => {
    setWithdrawingId(appId)
    setError('')
    setSuccessMessage('')
    try {
      const updated = await applicationsApi.withdrawMyConsent(appId)
      setApplications((prev) => prev.map((a) => (a.id === appId ? updated : a)))
      if (selectedApp && selectedApp.id === appId) {
        setSelectedApp(updated)
      }
      setSuccessMessage('Future recruitment consent withdrawn and associated photograph removed.')
    } catch (err) {
      setError(err.message || 'Failed to withdraw consent.')
    } finally {
      setWithdrawingId(null)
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
    <div className="pt-28 pb-16 lg:pt-36 lg:pb-24 bg-slate-50 min-h-screen">
      <Container>
        <SectionTitle
          subtitle="Applicant Portal"
          title="My Job Applications"
          description="Track your application review status, submit post-approval verification documents, and monitor document verification progress."
        />

        {successMessage && (
          <div className="max-w-4xl mx-auto mb-6 p-4 rounded-2xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs font-semibold flex items-center justify-between">
            <div className="flex items-center gap-2">
              <CheckCircle2 className="w-4 h-4 text-emerald-600 shrink-0" />
              <span>{successMessage}</span>
            </div>
            <button type="button" onClick={() => setSuccessMessage('')}>
              <X className="w-4 h-4" />
            </button>
          </div>
        )}

        {loading && (
          <div className="my-16 flex flex-col items-center justify-center gap-3">
            <Loader2 className="w-8 h-8 text-amber-500 animate-spin" />
            <p className="text-xs font-bold uppercase tracking-wider text-slate-500">
              Loading Your Applications...
            </p>
          </div>
        )}

        {!loading && error && (
          <div className="my-12 p-8 rounded-3xl bg-white border border-red-200 text-center max-w-xl mx-auto shadow-sm">
            <div className="w-12 h-12 rounded-2xl bg-red-50 text-red-600 flex items-center justify-center mx-auto mb-3">
              <AlertCircle className="w-6 h-6" />
            </div>
            <h3 className="text-base font-bold text-slate-900 mb-1">Could Not Load Applications</h3>
            <p className="text-xs text-slate-600 mb-5">{error}</p>
            <Button onClick={fetchApplications} variant="secondary" size="sm">
              Retry
            </Button>
          </div>
        )}

        {!loading && !error && applications.length === 0 && (
          <div className="my-12 p-10 rounded-3xl bg-white border border-slate-200 text-center max-w-xl mx-auto shadow-sm">
            <div className="w-14 h-14 rounded-2xl bg-amber-50 text-amber-600 flex items-center justify-center mx-auto mb-4 border border-amber-200">
              <Briefcase className="w-7 h-7" />
            </div>
            <h3 className="text-lg font-bold text-slate-900 mb-1">No Applications Found</h3>
            <p className="text-xs text-slate-600 max-w-md mx-auto mb-6 leading-relaxed">
              You haven&apos;t applied for any positions yet. Explore our open security roles and submit your application online.
            </p>
            <Button to="/careers" variant="primary" size="md">
              <span>Browse Open Positions</span>
              <ArrowRight className="w-4 h-4 ml-1" />
            </Button>
          </div>
        )}

        {!loading && !error && applications.length > 0 && (
          <div className="my-10 space-y-5 max-w-4xl mx-auto">
            {applications.map((app) => {
              const statusCfg = STATUS_CONFIG[app.status] || {
                label: app.status,
                className: 'bg-slate-100 text-slate-800 border-slate-200',
                message: '',
              }
              const docStatus = app.documentVerificationStatus || 'NOT_SUBMITTED'
              const docCfg = DOC_STATUS_CONFIG[docStatus] || DOC_STATUS_CONFIG.NOT_SUBMITTED
              const isApproved = app.status === 'APPROVED'

              return (
                <div
                  key={app.id}
                  className="p-6 sm:p-7 rounded-2xl bg-white border border-slate-200 shadow-sm hover:border-amber-400 transition-all duration-200 space-y-4"
                >
                  <div className="flex flex-col md:flex-row md:items-start justify-between gap-4">
                    <div className="flex items-start gap-4 flex-1 min-w-0">
                      {app.hasPhoto && (
                        <SecurePhoto
                          apiPath={app.photoUrl}
                          alt={app.applicantName}
                          className="w-16 h-20 rounded-xl object-cover border border-slate-200 shrink-0"
                          fallbackClassName="w-16 h-20 rounded-xl bg-slate-100 border border-slate-200 flex items-center justify-center text-slate-400 shrink-0"
                        />
                      )}

                      <div className="space-y-2 flex-1 min-w-0">
                        <div className="flex flex-wrap items-center gap-2.5">
                          <span className="text-xs font-mono font-bold text-slate-500 bg-slate-100 px-2.5 py-1 rounded-md">
                            REF #{app.id}
                          </span>
                          <span className={`text-xs px-3 py-1 rounded-full border font-bold ${statusCfg.className}`}>
                            {statusCfg.label}
                          </span>
                          {isApproved && (
                            <span className={`text-xs px-3 py-1 rounded-full border font-semibold ${docCfg.className}`}>
                              Docs: {docCfg.label}
                            </span>
                          )}
                          {app.onboarded && (
                            <span className="text-xs px-3 py-1 rounded-full border font-bold bg-[#0a192f] text-amber-400 border-[#0a192f]">
                              Onboarded • {app.onboardedEmployeeId}
                            </span>
                          )}
                        </div>

                        <h3 className="text-lg font-bold text-slate-900">
                          {app.jobTitle || 'Security Position'}
                        </h3>

                        {app.department && (
                          <p className="text-xs font-semibold uppercase tracking-wider text-amber-700">
                            {app.department}
                          </p>
                        )}

                        <div className="flex flex-wrap items-center gap-4 text-xs text-slate-500">
                          <span className="flex items-center gap-1.5">
                            <Calendar className="w-3.5 h-3.5 text-slate-400" />
                            Applied: {formatDate(app.appliedAt)}
                          </span>
                          {app.heightFormatted && (
                            <span>Height: {app.heightFormatted}</span>
                          )}
                        </div>
                      </div>
                    </div>

                    <div className="shrink-0 flex flex-wrap md:flex-col items-center md:items-end gap-2">
                      {isApproved && docStatus === 'NOT_SUBMITTED' && (
                        <Button
                          to={`/my-applications/${app.id}/documents`}
                          variant="primary"
                          size="sm"
                          className="w-full md:w-auto text-xs"
                        >
                          <Upload className="w-3.5 h-3.5" />
                          <span>Upload Documents</span>
                        </Button>
                      )}
                      {isApproved && docStatus === 'REUPLOAD_REQUIRED' && (
                        <Button
                          to={`/my-applications/${app.id}/documents`}
                          variant="primary"
                          size="sm"
                          className="w-full md:w-auto text-xs"
                        >
                          <RefreshCw className="w-3.5 h-3.5" />
                          <span>Re-upload Documents</span>
                        </Button>
                      )}
                      {isApproved && (docStatus === 'SUBMITTED' || docStatus === 'VERIFIED') && (
                        <Button
                          to={`/my-applications/${app.id}/documents`}
                          variant="secondary"
                          size="sm"
                          className="w-full md:w-auto text-xs"
                        >
                          <ShieldCheck className="w-3.5 h-3.5" />
                          <span>View Documents</span>
                        </Button>
                      )}
                      <Button
                        onClick={() => handleOpenDetails(app.id)}
                        variant="outline"
                        size="sm"
                        className="w-full md:w-auto text-xs"
                      >
                        View Details
                      </Button>
                    </div>
                  </div>

                  {/* Stage Status Banner */}
                  {app.status === 'PENDING' && (
                    <div className="p-3.5 rounded-xl bg-amber-50/70 border border-amber-200 text-amber-900 text-xs font-medium">
                      {statusCfg.message}
                    </div>
                  )}

                  {app.status === 'APPROVED' && (
                    <div
                      className={`p-3.5 rounded-xl border text-xs space-y-1.5 ${
                        docStatus === 'REUPLOAD_REQUIRED'
                          ? 'bg-amber-50 border-amber-300 text-amber-950'
                          : 'bg-emerald-50/80 border-emerald-200 text-emerald-900'
                      }`}
                    >
                      <p className="font-bold">
                        {docStatus === 'NOT_SUBMITTED'
                          ? statusCfg.message
                          : docStatus === 'SUBMITTED'
                            ? 'Your documents have been submitted successfully and are waiting for admin verification.'
                            : docStatus === 'VERIFIED'
                              ? 'Your documents have been verified by administration. Verified documents are locked against modification.'
                              : 'Document re-upload requested by administration. Please update the requested document(s).'}
                      </p>
                      {docStatus === 'REUPLOAD_REQUIRED' && app.documentReuploadReason && (
                        <p className="text-xs bg-white/80 p-2.5 rounded-lg border border-amber-200">
                          <strong>Admin Reason:</strong> {app.documentReuploadReason}
                        </p>
                      )}
                    </div>
                  )}

                  {app.status === 'REJECTED' && (
                    <div className="p-3.5 rounded-xl bg-rose-50/80 border border-rose-200 text-rose-900 text-xs space-y-2">
                      <p className="font-semibold">{statusCfg.message}</p>
                      {app.rejectionReason && (
                        <p className="text-rose-800">
                          <strong>Reason:</strong> {app.rejectionReason}
                        </p>
                      )}
                      {app.futureRecruitmentConsent && !app.consentWithdrawn && (
                        <div className="pt-1 flex flex-wrap items-center justify-between gap-2 border-t border-rose-200/70">
                          <span className="text-[11px] text-rose-700">
                            Future recruitment contact consent is active.
                          </span>
                          <button
                            type="button"
                            disabled={withdrawingId === app.id}
                            onClick={() => handleWithdrawConsent(app.id)}
                            className="text-[11px] font-bold underline text-rose-800 hover:text-rose-950 cursor-pointer"
                          >
                            {withdrawingId === app.id ? 'Withdrawing...' : 'Withdraw Consent'}
                          </button>
                        </div>
                      )}
                      {app.consentWithdrawn && (
                        <p className="text-[11px] text-slate-600 italic">
                          Future recruitment consent withdrawn.
                        </p>
                      )}
                    </div>
                  )}
                </div>
              )
            })}
          </div>
        )}
      </Container>

      {/* Details Modal */}
      {selectedApp && (
        <div
          role="dialog"
          aria-modal="true"
          className="fixed inset-0 z-50 overflow-y-auto bg-slate-950/70 backdrop-blur-sm flex items-center justify-center p-4 sm:p-6"
        >
          <div className="relative bg-white rounded-3xl max-w-xl w-full border border-slate-200 shadow-2xl overflow-hidden my-8">
            <div className="bg-[#0a192f] text-white px-6 sm:px-8 py-5 flex items-center justify-between border-b border-slate-800">
              <div className="flex items-center gap-3">
                <div className="w-10 h-10 rounded-xl bg-amber-500/10 border border-amber-500/30 flex items-center justify-center text-amber-400">
                  <Shield className="w-5 h-5" />
                </div>
                <div>
                  <h2 className="text-base sm:text-lg font-black text-white">
                    Application #{selectedApp.id}
                  </h2>
                  <p className="text-xs text-amber-400 font-semibold">{selectedApp.jobTitle}</p>
                </div>
              </div>
              <button
                type="button"
                onClick={() => setSelectedApp(null)}
                className="p-2 rounded-lg text-slate-400 hover:text-white hover:bg-slate-800"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            <div className="p-6 sm:p-8 max-h-[calc(85vh-90px)] overflow-y-auto space-y-5 text-xs">
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 bg-slate-50 p-4 rounded-xl border border-slate-200">
                <div>
                  <span className="text-slate-500 block">Application Status</span>
                  <span className="font-bold text-slate-900">{selectedApp.status}</span>
                </div>
                <div>
                  <span className="text-slate-500 block">Document Verification</span>
                  <span className="font-bold text-slate-900">
                    {DOC_STATUS_CONFIG[selectedApp.documentVerificationStatus]?.label || selectedApp.documentVerificationStatus}
                  </span>
                </div>
                <div>
                  <span className="text-slate-500 block">Full Name</span>
                  <span className="font-semibold text-slate-900">{selectedApp.applicantName}</span>
                </div>
                <div>
                  <span className="text-slate-500 block">Mobile Number</span>
                  <span className="font-semibold text-slate-900">{selectedApp.phone}</span>
                </div>
                {selectedApp.heightFormatted && (
                  <div>
                    <span className="text-slate-500 block">Height</span>
                    <span className="font-semibold text-slate-900">{selectedApp.heightFormatted}</span>
                  </div>
                )}
                <div>
                  <span className="text-slate-500 block">Applied Date</span>
                  <span className="font-semibold text-slate-900">{formatDate(selectedApp.appliedAt)}</span>
                </div>
                {selectedApp.address && (
                  <div className="sm:col-span-2">
                    <span className="text-slate-500 block">Full Address</span>
                    <span className="font-semibold text-slate-900">{selectedApp.address}</span>
                  </div>
                )}
              </div>

              {selectedApp.hasResume && (
                <div className="p-3 rounded-xl bg-slate-50 border border-slate-200 flex items-center gap-2 text-slate-700">
                  <FileText className="w-4 h-4 text-amber-600 shrink-0" />
                  <span>Legacy resume file preserved on secure storage.</span>
                </div>
              )}

              <div className="pt-3 border-t border-slate-100 flex justify-end gap-2">
                {selectedApp.status === 'APPROVED' && (
                  <Button
                    to={`/my-applications/${selectedApp.id}/documents`}
                    variant="primary"
                    size="sm"
                    onClick={() => setSelectedApp(null)}
                  >
                    Manage Documents
                  </Button>
                )}
                <Button onClick={() => setSelectedApp(null)} variant="secondary" size="sm">
                  Close
                </Button>
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  )
}

export default MyApplications
