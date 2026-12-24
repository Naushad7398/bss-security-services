import React, { useState, useEffect, useCallback } from 'react'
import { useParams, Link } from 'react-router-dom'
import Container from '../components/common/Container'
import Button from '../components/common/Button'
import {
  ArrowLeft,
  ShieldCheck,
  Upload,
  FileCheck,
  AlertCircle,
  CheckCircle2,
  Loader2,
  Lock,
  Eye,
  X,
  RefreshCw,
  FileText,
  Shield,
} from 'lucide-react'
import { applicationsApi, fetchAuthorizedBlob } from '../services/api'

const MAX_FILE_SIZE = 5 * 1024 * 1024 // 5 MB
const ALLOWED_EXTENSIONS = ['.pdf', '.jpg', '.jpeg', '.png']

const DOC_STATUS_LABELS = {
  NOT_SUBMITTED: { label: 'Not Submitted', cls: 'bg-slate-100 text-slate-700 border-slate-300' },
  SUBMITTED: { label: 'Submitted (Awaiting Verification)', cls: 'bg-blue-50 text-blue-800 border-blue-200' },
  VERIFIED: { label: 'Verified & Locked', cls: 'bg-emerald-50 text-emerald-800 border-emerald-300' },
  REUPLOAD_REQUIRED: { label: 'Re-upload Required', cls: 'bg-amber-50 text-amber-900 border-amber-300' },
}

export const ApplicantDocumentUpload = () => {
  const { applicationId } = useParams()

  const [application, setApplication] = useState(null)
  const [documents, setDocuments] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [successMessage, setSuccessMessage] = useState('')

  // Form states
  const [identityMethod, setIdentityMethod] = useState('MASKED_AADHAAR')
  const [alternativeLabel, setAlternativeLabel] = useState('PAN Card')
  const [identityFile, setIdentityFile] = useState(null)
  const [identityPreviewUrl, setIdentityPreviewUrl] = useState(null)

  const [marksheetFile, setMarksheetFile] = useState(null)
  const [marksheetPreviewUrl, setMarksheetPreviewUrl] = useState(null)

  const [declarationAccepted, setDeclarationAccepted] = useState(false)
  const [submitting, setSubmitting] = useState(false)
  const [validationErrors, setValidationErrors] = useState({})

  // Preview modal for already-uploaded encrypted docs
  const [viewerModal, setViewerModal] = useState(null)
  const [viewerLoading, setViewerLoading] = useState(false)

  const loadData = useCallback(async () => {
    setLoading(true)
    setError('')
    try {
      const [appData, docsData] = await Promise.all([
        applicationsApi.getMyApplicationById(applicationId),
        applicationsApi.getMyDocuments(applicationId),
      ])
      setApplication(appData)
      const list = Array.isArray(docsData) ? docsData : []
      setDocuments(list)

      const existingIdDoc = list.find((d) => d.documentType === 'IDENTITY_DOCUMENT')
      if (existingIdDoc?.identityMethod) {
        setIdentityMethod(existingIdDoc.identityMethod)
      }
      if (existingIdDoc?.alternativeDocumentLabel) {
        setAlternativeLabel(existingIdDoc.alternativeDocumentLabel)
      }
    } catch (err) {
      setError(err.message || 'Unable to load application details for document submission.')
    } finally {
      setLoading(false)
    }
  }, [applicationId])

  useEffect(() => {
    loadData()
  }, [loadData])

  useEffect(() => {
    if (!identityFile || !identityFile.type.startsWith('image/')) {
      setIdentityPreviewUrl(null)
      return undefined
    }
    const url = URL.createObjectURL(identityFile)
    setIdentityPreviewUrl(url)
    return () => URL.revokeObjectURL(url)
  }, [identityFile])

  useEffect(() => {
    if (!marksheetFile || !marksheetFile.type.startsWith('image/')) {
      setMarksheetPreviewUrl(null)
      return undefined
    }
    const url = URL.createObjectURL(marksheetFile)
    setMarksheetPreviewUrl(url)
    return () => URL.revokeObjectURL(url)
  }, [marksheetFile])

  const existingIdentityDoc = documents.find((d) => d.documentType === 'IDENTITY_DOCUMENT')
  const existingMarksheetDoc = documents.find((d) => d.documentType === 'TENTH_MARKSHEET')

  const isApproved = application?.status === 'APPROVED'
  const overallDocStatus = application?.documentVerificationStatus || 'NOT_SUBMITTED'
  const isVerifiedLocked = overallDocStatus === 'VERIFIED'

  const identityLocked =
    isVerifiedLocked ||
    (existingIdentityDoc &&
      existingIdentityDoc.verificationStatus !== 'REUPLOAD_REQUIRED' &&
      overallDocStatus === 'SUBMITTED')

  const marksheetLocked =
    isVerifiedLocked ||
    (existingMarksheetDoc &&
      existingMarksheetDoc.verificationStatus !== 'REUPLOAD_REQUIRED' &&
      overallDocStatus === 'SUBMITTED')

  const canSubmitForm =
    isApproved &&
    !isVerifiedLocked &&
    (overallDocStatus === 'NOT_SUBMITTED' || overallDocStatus === 'REUPLOAD_REQUIRED')

  const handleFileSelect = (file, target) => {
    if (!file) return
    const dotIdx = file.name.lastIndexOf('.')
    const ext = dotIdx !== -1 ? file.name.substring(dotIdx).toLowerCase() : ''

    if (!ALLOWED_EXTENSIONS.includes(ext)) {
      setValidationErrors((prev) => ({
        ...prev,
        [target]: 'Invalid file type. Accepted formats: PDF, JPG, JPEG, PNG.',
      }))
      return
    }
    if (file.size > MAX_FILE_SIZE) {
      setValidationErrors((prev) => ({
        ...prev,
        [target]: 'File size exceeds 5 MB maximum limit.',
      }))
      return
    }

    setValidationErrors((prev) => ({ ...prev, [target]: '' }))
    setError('')
    if (target === 'identityDocument') setIdentityFile(file)
    if (target === 'tenthMarksheet') setMarksheetFile(file)
  }

  const handlePreviewSelectedFile = (file) => {
    if (!file) return
    const url = URL.createObjectURL(file)
    setViewerModal({
      title: file.name,
      mimeType: file.type || 'application/pdf',
      url,
      isLocal: true,
    })
  }

  const handleViewExistingDocument = async (doc) => {
    setViewerLoading(true)
    setError('')
    try {
      const { blob, mimeType, filename } = await fetchAuthorizedBlob(
        `/api/applications/my/${applicationId}/documents/${doc.id}/content`
      )
      const url = URL.createObjectURL(blob)
      setViewerModal({
        title: doc.originalFilename || filename,
        mimeType,
        url,
        isLocal: false,
      })
    } catch (err) {
      setError(err.message || 'Unable to load document preview.')
    } finally {
      setViewerLoading(false)
    }
  }

  const closeViewer = () => {
    if (viewerModal?.url) {
      URL.revokeObjectURL(viewerModal.url)
    }
    setViewerModal(null)
  }

  const validate = () => {
    const errors = {}
    const needsIdentity =
      !existingIdentityDoc || existingIdentityDoc.verificationStatus === 'REUPLOAD_REQUIRED'
    const needsMarksheet =
      !existingMarksheetDoc || existingMarksheetDoc.verificationStatus === 'REUPLOAD_REQUIRED'

    if (needsIdentity && !identityFile) {
      errors.identityDocument = 'Please upload your Identity Document (Masked Aadhaar or Alternative ID).'
    }
    if (identityFile && identityMethod === 'ALTERNATIVE_ID' && !alternativeLabel.trim()) {
      errors.alternativeLabel = 'Please specify the alternative identity document type.'
    }
    if (needsMarksheet && !marksheetFile) {
      errors.tenthMarksheet = 'Please upload your 10th Marksheet.'
    }
    if (!declarationAccepted) {
      errors.declaration = 'You must accept the document authenticity declaration.'
    }
    setValidationErrors(errors)
    return Object.keys(errors).length === 0
  }

  const handleSubmit = async (e) => {
    e.preventDefault()
    if (!canSubmitForm || !validate()) return

    setSubmitting(true)
    setError('')
    setSuccessMessage('')
    try {
      const payload = new FormData()
      if (identityFile) {
        payload.append('identityMethod', identityMethod)
        if (identityMethod === 'ALTERNATIVE_ID') {
          payload.append('alternativeDocumentLabel', alternativeLabel.trim())
        }
        payload.append('identityDocument', identityFile)
      }
      if (marksheetFile) {
        payload.append('tenthMarksheet', marksheetFile)
      }
      payload.append('documentDeclarationAccepted', String(declarationAccepted))

      await applicationsApi.uploadMyDocuments(applicationId, payload)
      setIdentityFile(null)
      setMarksheetFile(null)
      setDeclarationAccepted(false)
      setSuccessMessage('Your documents have been submitted successfully and are waiting for admin verification.')
      await loadData()
      window.scrollTo({ top: 0, behavior: 'smooth' })
    } catch (err) {
      setError(err.message || 'Failed to upload documents. Please review files and try again.')
    } finally {
      setSubmitting(false)
    }
  }

  if (loading) {
    return (
      <div className="pt-28 pb-16 lg:pt-36 lg:pb-24 bg-slate-50 min-h-screen flex items-center justify-center">
        <div className="flex flex-col items-center gap-3">
          <Loader2 className="w-8 h-8 text-amber-500 animate-spin" />
          <p className="text-xs font-bold uppercase tracking-wider text-slate-500">
            Loading Document Submission Portal...
          </p>
        </div>
      </div>
    )
  }

  const statusMeta = DOC_STATUS_LABELS[overallDocStatus] || DOC_STATUS_LABELS.NOT_SUBMITTED

  return (
    <div className="pt-28 pb-16 lg:pt-36 lg:pb-24 bg-slate-50 min-h-screen">
      <Container>
        <div className="max-w-3xl mx-auto space-y-6">
          <Link
            to="/my-applications"
            className="inline-flex items-center gap-2 text-xs font-bold text-slate-600 hover:text-amber-600 transition-colors uppercase tracking-wider"
          >
            <ArrowLeft className="w-4 h-4" />
            <span>Back to My Applications</span>
          </Link>

          {/* Header Card */}
          <div className="bg-[#0a192f] text-white rounded-3xl p-6 sm:p-8 border border-slate-800 shadow-xl">
            <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
              <div>
                <div className="inline-flex items-center gap-2 text-xs font-bold uppercase tracking-wider text-amber-400 mb-2">
                  <ShieldCheck className="w-4 h-4" />
                  <span>Stage 2 Verification • Application #APP-{applicationId}</span>
                </div>
                <h1 className="text-xl sm:text-2xl font-black text-white">
                  {application?.jobTitle || 'Verification Document Submission'}
                </h1>
                <p className="text-xs text-slate-300 mt-1">
                  Candidate: <strong className="text-white">{application?.applicantName}</strong>
                </p>
              </div>
              <span className={`px-3.5 py-1.5 rounded-full text-xs font-bold border self-start ${statusMeta.cls}`}>
                {statusMeta.label}
              </span>
            </div>
          </div>

          {successMessage && (
            <div className="p-5 rounded-2xl bg-emerald-50 border border-emerald-200 text-emerald-900 text-xs sm:text-sm font-bold flex items-start gap-3">
              <CheckCircle2 className="w-5 h-5 text-emerald-600 shrink-0 mt-0.5" />
              <span>{successMessage}</span>
            </div>
          )}

          {error && (
            <div className="p-4 rounded-2xl bg-rose-50 border border-rose-200 text-rose-800 text-xs sm:text-sm font-semibold flex items-center justify-between gap-3">
              <div className="flex items-center gap-2">
                <AlertCircle className="w-5 h-5 text-rose-600 shrink-0" />
                <span>{error}</span>
              </div>
              <button type="button" onClick={() => setError('')}>
                <X className="w-4 h-4" />
              </button>
            </div>
          )}

          {/* Guard when application is not APPROVED */}
          {application && !isApproved ? (
            <div className="bg-white rounded-3xl p-8 border border-rose-200 text-center space-y-4">
              <div className="w-12 h-12 rounded-2xl bg-rose-50 text-rose-600 flex items-center justify-center mx-auto">
                <Lock className="w-6 h-6" />
              </div>
              <h2 className="text-lg font-black text-slate-900">Document Upload Not Available</h2>
              <p className="text-xs sm:text-sm text-slate-600 max-w-md mx-auto">
                Document submission is only enabled after an administrator approves your application. Current application status: <strong>{application.status}</strong>.
              </p>
              <Button to="/my-applications" variant="secondary" size="sm">
                Return to My Applications
              </Button>
            </div>
          ) : application ? (
            <div className="bg-white rounded-3xl p-6 sm:p-8 border border-slate-200 shadow-lg space-y-6">
              {/* Privacy Notice */}
              <div className="p-4 rounded-2xl bg-slate-50 border border-slate-200 text-xs text-slate-700 leading-relaxed space-y-1">
                <div className="flex items-center gap-2 font-black text-slate-900 uppercase tracking-wider text-[11px]">
                  <Shield className="w-4 h-4 text-amber-600" />
                  <span>Privacy & Document Security Notice</span>
                </div>
                <p>
                  Documents are collected solely for identity verification and statutory PSARA onboarding compliance. All files are encrypted at rest (AES-256), stored privately with randomized references, and accessible only to authorized administrators with audit logging. Please upload a <strong>masked Aadhaar</strong> (first 8 digits hidden) or an accepted alternative government ID.
                </p>
              </div>

              {/* Re-upload Reason Notice */}
              {overallDocStatus === 'REUPLOAD_REQUIRED' && application.documentReuploadReason && (
                <div className="p-4 rounded-2xl bg-amber-50 border border-amber-300 text-amber-950 text-xs space-y-1">
                  <p className="font-black uppercase tracking-wider text-[11px]">
                    Admin Re-upload Request Reason
                  </p>
                  <p className="font-medium leading-relaxed">{application.documentReuploadReason}</p>
                </div>
              )}

              {/* Verified Lock Notice */}
              {isVerifiedLocked && (
                <div className="p-4 rounded-2xl bg-emerald-50 border border-emerald-200 text-emerald-900 text-xs flex items-center gap-3">
                  <Lock className="w-5 h-5 text-emerald-700 shrink-0" />
                  <div>
                    <p className="font-bold">Documents Verified & Locked</p>
                    <p className="mt-0.5">
                      Your documents have been verified by {application.documentsVerifiedByAdminName || 'Administration'}. Modification is disabled unless an administrator requests a re-upload.
                    </p>
                  </div>
                </div>
              )}

              {/* Submitted waiting notice */}
              {overallDocStatus === 'SUBMITTED' && !successMessage && (
                <div className="p-4 rounded-2xl bg-blue-50 border border-blue-200 text-blue-900 text-xs font-semibold flex items-center gap-2.5">
                  <CheckCircle2 className="w-5 h-5 text-blue-600 shrink-0" />
                  <span>Your documents have been submitted successfully and are waiting for admin verification.</span>
                </div>
              )}

              {/* Existing Submitted Documents Overview */}
              {documents.length > 0 && (
                <div className="space-y-3">
                  <h3 className="text-xs font-black uppercase tracking-wider text-slate-500">
                    Uploaded Documents
                  </h3>
                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                    {documents.map((doc) => {
                      const docBadge = DOC_STATUS_LABELS[doc.verificationStatus] || DOC_STATUS_LABELS.SUBMITTED
                      return (
                        <div key={doc.id} className="p-4 rounded-2xl bg-slate-50 border border-slate-200 space-y-2 text-xs">
                          <div className="flex items-start justify-between gap-2">
                            <div>
                              <p className="font-black text-slate-900">
                                {doc.documentType === 'IDENTITY_DOCUMENT'
                                  ? doc.identityMethod === 'ALTERNATIVE_ID'
                                    ? `Alternative ID (${doc.alternativeDocumentLabel || 'ID'})`
                                    : 'Masked Aadhaar Card'
                                  : '10th Marksheet'}
                              </p>
                              <p className="text-[11px] text-slate-500 truncate max-w-[180px]">
                                {doc.originalFilename}
                              </p>
                            </div>
                            <span className={`px-2 py-0.5 rounded-full text-[10px] font-bold border ${docBadge.cls}`}>
                              {doc.verificationStatus}
                            </span>
                          </div>
                          {doc.reuploadReason && (
                            <p className="text-[11px] text-amber-900 bg-amber-50 p-2 rounded-lg border border-amber-200">
                              Reason: {doc.reuploadReason}
                            </p>
                          )}
                          <button
                            type="button"
                            disabled={viewerLoading}
                            onClick={() => handleViewExistingDocument(doc)}
                            className="inline-flex items-center gap-1.5 text-xs font-bold text-amber-700 hover:text-amber-800 cursor-pointer"
                          >
                            <Eye className="w-3.5 h-3.5" />
                            <span>Preview Uploaded Document</span>
                          </button>
                        </div>
                      )
                    })}
                  </div>
                </div>
              )}

              {/* Upload Form */}
              {canSubmitForm && (
                <form onSubmit={handleSubmit} className="space-y-6 pt-2 border-t border-slate-200">
                  {/* 1. Identity Document */}
                  {!identityLocked && (
                    <div className="space-y-3">
                      <label className="block text-xs font-black uppercase tracking-wider text-slate-800">
                        1. Identity Document <span className="text-rose-500">*</span>
                      </label>

                      <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                        <label
                          className={`p-3.5 rounded-xl border text-xs cursor-pointer flex items-start gap-2.5 ${
                            identityMethod === 'MASKED_AADHAAR'
                              ? 'bg-amber-50/70 border-amber-500 text-slate-900'
                              : 'bg-slate-50 border-slate-200 text-slate-600'
                          }`}
                        >
                          <input
                            type="radio"
                            name="identityMethod"
                            value="MASKED_AADHAAR"
                            checked={identityMethod === 'MASKED_AADHAAR'}
                            onChange={(e) => setIdentityMethod(e.target.value)}
                            className="mt-0.5 text-amber-600"
                          />
                          <span>
                            <strong className="block text-slate-900">Masked Aadhaar Card</strong>
                            <span className="text-[11px]">Upload masked Aadhaar showing last 4 digits only</span>
                          </span>
                        </label>

                        <label
                          className={`p-3.5 rounded-xl border text-xs cursor-pointer flex items-start gap-2.5 ${
                            identityMethod === 'ALTERNATIVE_ID'
                              ? 'bg-amber-50/70 border-amber-500 text-slate-900'
                              : 'bg-slate-50 border-slate-200 text-slate-600'
                          }`}
                        >
                          <input
                            type="radio"
                            name="identityMethod"
                            value="ALTERNATIVE_ID"
                            checked={identityMethod === 'ALTERNATIVE_ID'}
                            onChange={(e) => setIdentityMethod(e.target.value)}
                            className="mt-0.5 text-amber-600"
                          />
                          <span>
                            <strong className="block text-slate-900">Alternative Identity Document</strong>
                            <span className="text-[11px]">PAN Card, Voter ID, Driving License, or Passport</span>
                          </span>
                        </label>
                      </div>

                      {identityMethod === 'ALTERNATIVE_ID' && (
                        <div>
                          <label className="block text-[11px] font-bold uppercase text-slate-600 mb-1">
                            Alternative Document Type *
                          </label>
                          <select
                            value={alternativeLabel}
                            onChange={(e) => setAlternativeLabel(e.target.value)}
                            className="w-full sm:w-72 px-3.5 py-2.5 rounded-xl bg-slate-50 border border-slate-300 text-xs font-semibold focus:border-amber-500 focus:outline-none"
                          >
                            <option value="PAN Card">PAN Card</option>
                            <option value="Voter ID Card">Voter ID Card</option>
                            <option value="Driving License">Driving License</option>
                            <option value="Passport">Passport</option>
                          </select>
                          {validationErrors.alternativeLabel && (
                            <p className="text-xs text-rose-600 mt-1">{validationErrors.alternativeLabel}</p>
                          )}
                        </div>
                      )}

                      {!identityFile ? (
                        <label className="border-2 border-dashed border-slate-300 hover:border-amber-500 rounded-2xl p-6 flex flex-col items-center justify-center gap-2 bg-slate-50/60 hover:bg-amber-50/20 cursor-pointer transition-colors">
                          <input
                            type="file"
                            accept=".pdf,.jpg,.jpeg,.png,application/pdf,image/jpeg,image/png"
                            onChange={(e) => handleFileSelect(e.target.files?.[0], 'identityDocument')}
                            className="hidden"
                          />
                          <Upload className="w-6 h-6 text-amber-600" />
                          <span className="text-xs font-bold text-slate-800">
                            Click to upload {identityMethod === 'MASKED_AADHAAR' ? 'Masked Aadhaar' : alternativeLabel}
                          </span>
                          <span className="text-[11px] text-slate-500">PDF, JPG, JPEG, PNG • Max 5 MB</span>
                        </label>
                      ) : (
                        <div className="p-4 rounded-2xl bg-amber-50/50 border border-amber-200 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                          <div className="flex items-center gap-3 min-w-0">
                            {identityPreviewUrl ? (
                              <img
                                src={identityPreviewUrl}
                                alt="Identity document preview"
                                className="w-14 h-14 rounded-xl object-cover border border-slate-300 shrink-0"
                              />
                            ) : (
                              <div className="w-12 h-12 rounded-xl bg-amber-500/15 text-amber-700 flex items-center justify-center shrink-0">
                                <FileCheck className="w-5 h-5" />
                              </div>
                            )}
                            <div className="min-w-0">
                              <p className="text-xs font-bold text-slate-900 truncate">{identityFile.name}</p>
                              <p className="text-[11px] text-slate-500 font-mono">
                                {(identityFile.size / 1024 / 1024).toFixed(2)} MB
                              </p>
                            </div>
                          </div>
                          <div className="flex items-center gap-2 shrink-0">
                            <button
                              type="button"
                              onClick={() => handlePreviewSelectedFile(identityFile)}
                              className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg border border-slate-300 bg-white text-slate-700 text-xs font-bold"
                            >
                              <Eye className="w-3.5 h-3.5" />
                              <span>Preview</span>
                            </button>
                            <label className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg border border-amber-300 bg-amber-50 text-amber-900 text-xs font-bold cursor-pointer">
                              <RefreshCw className="w-3.5 h-3.5" />
                              <span>Replace</span>
                              <input
                                type="file"
                                accept=".pdf,.jpg,.jpeg,.png,application/pdf,image/jpeg,image/png"
                                onChange={(e) => handleFileSelect(e.target.files?.[0], 'identityDocument')}
                                className="hidden"
                              />
                            </label>
                            <button
                              type="button"
                              onClick={() => setIdentityFile(null)}
                              className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg border border-rose-200 text-rose-700 text-xs font-bold"
                            >
                              <X className="w-3.5 h-3.5" />
                              <span>Remove</span>
                            </button>
                          </div>
                        </div>
                      )}
                      {validationErrors.identityDocument && (
                        <p className="text-xs text-rose-600 font-semibold">{validationErrors.identityDocument}</p>
                      )}
                    </div>
                  )}

                  {/* 2. 10th Marksheet */}
                  {!marksheetLocked && (
                    <div className="space-y-3 pt-4 border-t border-slate-200">
                      <label className="block text-xs font-black uppercase tracking-wider text-slate-800">
                        2. 10th Marksheet Upload <span className="text-rose-500">*</span>
                      </label>

                      {!marksheetFile ? (
                        <label className="border-2 border-dashed border-slate-300 hover:border-amber-500 rounded-2xl p-6 flex flex-col items-center justify-center gap-2 bg-slate-50/60 hover:bg-amber-50/20 cursor-pointer transition-colors">
                          <input
                            type="file"
                            accept=".pdf,.jpg,.jpeg,.png,application/pdf,image/jpeg,image/png"
                            onChange={(e) => handleFileSelect(e.target.files?.[0], 'tenthMarksheet')}
                            className="hidden"
                          />
                          <FileText className="w-6 h-6 text-amber-600" />
                          <span className="text-xs font-bold text-slate-800">
                            Click to upload 10th Board Marksheet / Certificate
                          </span>
                          <span className="text-[11px] text-slate-500">PDF, JPG, JPEG, PNG • Max 5 MB</span>
                        </label>
                      ) : (
                        <div className="p-4 rounded-2xl bg-amber-50/50 border border-amber-200 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                          <div className="flex items-center gap-3 min-w-0">
                            {marksheetPreviewUrl ? (
                              <img
                                src={marksheetPreviewUrl}
                                alt="10th Marksheet preview"
                                className="w-14 h-14 rounded-xl object-cover border border-slate-300 shrink-0"
                              />
                            ) : (
                              <div className="w-12 h-12 rounded-xl bg-amber-500/15 text-amber-700 flex items-center justify-center shrink-0">
                                <FileCheck className="w-5 h-5" />
                              </div>
                            )}
                            <div className="min-w-0">
                              <p className="text-xs font-bold text-slate-900 truncate">{marksheetFile.name}</p>
                              <p className="text-[11px] text-slate-500 font-mono">
                                {(marksheetFile.size / 1024 / 1024).toFixed(2)} MB
                              </p>
                            </div>
                          </div>
                          <div className="flex items-center gap-2 shrink-0">
                            <button
                              type="button"
                              onClick={() => handlePreviewSelectedFile(marksheetFile)}
                              className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg border border-slate-300 bg-white text-slate-700 text-xs font-bold"
                            >
                              <Eye className="w-3.5 h-3.5" />
                              <span>Preview</span>
                            </button>
                            <label className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg border border-amber-300 bg-amber-50 text-amber-900 text-xs font-bold cursor-pointer">
                              <RefreshCw className="w-3.5 h-3.5" />
                              <span>Replace</span>
                              <input
                                type="file"
                                accept=".pdf,.jpg,.jpeg,.png,application/pdf,image/jpeg,image/png"
                                onChange={(e) => handleFileSelect(e.target.files?.[0], 'tenthMarksheet')}
                                className="hidden"
                              />
                            </label>
                            <button
                              type="button"
                              onClick={() => setMarksheetFile(null)}
                              className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg border border-rose-200 text-rose-700 text-xs font-bold"
                            >
                              <X className="w-3.5 h-3.5" />
                              <span>Remove</span>
                            </button>
                          </div>
                        </div>
                      )}
                      {validationErrors.tenthMarksheet && (
                        <p className="text-xs text-rose-600 font-semibold">{validationErrors.tenthMarksheet}</p>
                      )}
                    </div>
                  )}

                  {/* 3. Document Declaration */}
                  <div className="p-4 rounded-2xl bg-slate-50 border border-slate-200">
                    <label className="flex items-start gap-3 cursor-pointer text-xs text-slate-800">
                      <input
                        type="checkbox"
                        checked={declarationAccepted}
                        onChange={(e) => {
                          setDeclarationAccepted(e.target.checked)
                          setValidationErrors((p) => ({ ...p, declaration: '' }))
                        }}
                        className="mt-0.5 rounded border-slate-300 text-amber-600 focus:ring-amber-500"
                      />
                      <span>
                        <strong className="block text-slate-900 mb-0.5">
                          Document Verification Declaration <span className="text-rose-500">*</span>
                        </strong>
                        I confirm that the uploaded identity document and 10th marksheet are authentic, unaltered, and belong to me. I authorize BSS Suraksha Services Pvt. Ltd. to verify these documents for statutory security onboarding.
                      </span>
                    </label>
                    {validationErrors.declaration && (
                      <p className="text-xs text-rose-600 font-semibold mt-2 pl-6">
                        {validationErrors.declaration}
                      </p>
                    )}
                  </div>

                  <div className="flex justify-end">
                    <Button type="submit" variant="primary" size="lg" disabled={submitting || !declarationAccepted}>
                      {submitting ? (
                        <>
                          <Loader2 className="w-4 h-4 animate-spin" />
                          <span>Encrypting & Submitting Documents...</span>
                        </>
                      ) : (
                        <>
                          <ShieldCheck className="w-4 h-4" />
                          <span>Submit Verification Documents</span>
                        </>
                      )}
                    </Button>
                  </div>
                </form>
              )}
            </div>
          ) : null}
        </div>
      </Container>

      {/* Preview Modal */}
      {viewerModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-950/80 backdrop-blur-xs">
          <div className="bg-white rounded-3xl max-w-3xl w-full max-h-[90vh] flex flex-col overflow-hidden border border-slate-200 shadow-2xl">
            <div className="px-6 py-4 bg-[#0a192f] text-white flex items-center justify-between">
              <span className="text-sm font-black truncate">{viewerModal.title}</span>
              <button type="button" onClick={closeViewer} className="text-slate-400 hover:text-white p-1">
                <X className="w-5 h-5" />
              </button>
            </div>
            <div className="flex-1 overflow-auto p-4 bg-slate-100 flex items-center justify-center min-h-[380px]">
              {viewerModal.mimeType?.startsWith('image/') ? (
                <img src={viewerModal.url} alt={viewerModal.title} className="max-h-[72vh] rounded-xl shadow-md object-contain" />
              ) : (
                <iframe
                  title={viewerModal.title}
                  src={viewerModal.url}
                  className="w-full h-[70vh] rounded-xl border border-slate-300 bg-white"
                />
              )}
            </div>
          </div>
        </div>
      )}
    </div>
  )
}

export default ApplicantDocumentUpload
