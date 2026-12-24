import React, { useState, useEffect } from 'react'
import { useParams, useNavigate, Navigate, Link } from 'react-router-dom'
import Container from '../components/common/Container'
import Button from '../components/common/Button'
import {
  Briefcase,
  MapPin,
  Clock,
  ArrowLeft,
  CheckCircle2,
  AlertCircle,
  Loader2,
  Upload,
  User,
  FileText,
  ShieldCheck,
  X,
  AlertTriangle,
  Ruler,
  Camera,
  RefreshCw,
} from 'lucide-react'
import { jobsApi, applicationsApi } from '../services/api'
import { useAuth } from '../context/AuthContext'

const MAX_PHOTO_SIZE = 5 * 1024 * 1024 // 5 MB
const ALLOWED_PHOTO_EXTENSIONS = ['.jpg', '.jpeg', '.png']
const HEIGHT_FEET_OPTIONS = [4, 5, 6, 7]
const HEIGHT_INCHES_OPTIONS = Array.from({ length: 12 }, (_, idx) => idx)

const DECLARATION_TEXT =
  'I hereby declare that all information provided by me is true and correct to the best of my knowledge. I understand that providing false information may result in the rejection of my application.'

export const CareerApplication = () => {
  const { jobId } = useParams()
  const navigate = useNavigate()
  const { user, isAuthenticated, loading: authLoading, isAdmin, isSupervisor, logout } = useAuth()

  const [job, setJob] = useState(null)
  const [jobLoading, setJobLoading] = useState(true)
  const [jobError, setJobError] = useState('')

  const [formData, setFormData] = useState({
    fullName: '',
    address: '',
    phone: '',
    heightFeet: '5',
    heightInches: '6',
    declarationAccepted: false,
    futureRecruitmentConsent: false,
  })
  const [photoFile, setPhotoFile] = useState(null)
  const [photoPreviewUrl, setPhotoPreviewUrl] = useState(null)
  const [validationErrors, setValidationErrors] = useState({})
  const [submitting, setSubmitting] = useState(false)
  const [apiError, setApiError] = useState('')
  const [submittedResponse, setSubmittedResponse] = useState(null)

  // Fetch Job Details
  useEffect(() => {
    let isMounted = true
    const fetchJob = async () => {
      setJobLoading(true)
      setJobError('')
      try {
        const data = await jobsApi.getPublishedJobById(jobId)
        if (isMounted) setJob(data)
      } catch (err) {
        if (isMounted) {
          setJobError(err.message || 'Job opening not found or no longer accepting applications.')
        }
      } finally {
        if (isMounted) setJobLoading(false)
      }
    }

    if (jobId) {
      fetchJob()
    }
    return () => {
      isMounted = false
    }
  }, [jobId])

  // Auto-populate available details from authenticated user's profile
  useEffect(() => {
    if (user) {
      setFormData((prev) => ({
        ...prev,
        fullName: prev.fullName || user.fullName || '',
        phone: prev.phone || user.phone || '',
      }))
    }
  }, [user])

  // Clean up object URL on photo change or unmount
  useEffect(() => {
    if (!photoFile) {
      setPhotoPreviewUrl(null)
      return undefined
    }
    const url = URL.createObjectURL(photoFile)
    setPhotoPreviewUrl(url)
    return () => URL.revokeObjectURL(url)
  }, [photoFile])

  if (!authLoading && !isAuthenticated) {
    const redirectTarget = `/login?redirect=${encodeURIComponent(`/careers/apply/${jobId}`)}`
    return <Navigate to={redirectTarget} replace />
  }

  const handleChange = (e) => {
    const { name, value, type, checked } = e.target
    setFormData((prev) => ({
      ...prev,
      [name]: type === 'checkbox' ? checked : value,
    }))
    if (validationErrors[name]) {
      setValidationErrors((prev) => ({ ...prev, [name]: '' }))
    }
    if (apiError) setApiError('')
  }

  const handlePhotoChange = (e) => {
    const file = e.target.files?.[0]
    e.target.value = ''
    if (!file) return

    const dotIdx = file.name.lastIndexOf('.')
    const ext = dotIdx !== -1 ? file.name.substring(dotIdx).toLowerCase() : ''

    if (!ALLOWED_PHOTO_EXTENSIONS.includes(ext)) {
      setValidationErrors((prev) => ({
        ...prev,
        photo: 'Invalid image format. Only JPG, JPEG, and PNG files are allowed.',
      }))
      return
    }

    if (file.size > MAX_PHOTO_SIZE) {
      setValidationErrors((prev) => ({
        ...prev,
        photo: 'Photograph exceeds the 5 MB size limit. Please upload a smaller image.',
      }))
      return
    }

    setPhotoFile(file)
    setValidationErrors((prev) => ({ ...prev, photo: '' }))
    if (apiError) setApiError('')
  }

  const removePhoto = () => {
    setPhotoFile(null)
  }

  const validate = () => {
    const errors = {}

    if (!formData.fullName.trim()) {
      errors.fullName = 'Full Name is required'
    } else if (formData.fullName.trim().length > 150) {
      errors.fullName = 'Full Name must not exceed 150 characters'
    }

    if (!formData.address.trim()) {
      errors.address = 'Full Address is required'
    } else if (formData.address.trim().length > 500) {
      errors.address = 'Full Address must not exceed 500 characters'
    }

    const cleanPhone = formData.phone.trim()
    if (!cleanPhone) {
      errors.phone = 'Mobile number is required'
    } else if (cleanPhone.length < 10 || cleanPhone.length > 20) {
      errors.phone = 'Mobile number must be between 10 and 20 characters'
    }

    if (!formData.heightFeet) {
      errors.heightFeet = 'Please select height in feet'
    }
    if (formData.heightInches === '' || formData.heightInches === null) {
      errors.heightInches = 'Please select height in inches'
    }

    if (!photoFile) {
      errors.photo = 'Please upload your full size photograph (JPG, JPEG, or PNG)'
    }

    if (!formData.declarationAccepted) {
      errors.declarationAccepted = 'You must accept the mandatory declaration before submitting'
    }

    setValidationErrors(errors)
    return Object.keys(errors).length === 0
  }

  const handleSubmit = async (e) => {
    e.preventDefault()
    if (!validate()) return

    setSubmitting(true)
    setApiError('')

    try {
      const payload = new FormData()
      payload.append('fullName', formData.fullName.trim())
      payload.append('address', formData.address.trim())
      payload.append('phone', formData.phone.trim())
      payload.append('heightFeet', String(formData.heightFeet))
      payload.append('heightInches', String(formData.heightInches))
      payload.append('declarationAccepted', String(formData.declarationAccepted))
      payload.append('futureRecruitmentConsent', String(formData.futureRecruitmentConsent))
      payload.append('photo', photoFile)

      const response = await applicationsApi.apply(jobId, payload)
      setSubmittedResponse(response)
      window.scrollTo({ top: 0, behavior: 'smooth' })
    } catch (err) {
      setApiError(
        err.message ||
          'Failed to submit application. Please verify your details and photograph and try again.'
      )
      window.scrollTo({ top: 0, behavior: 'smooth' })
    } finally {
      setSubmitting(false)
    }
  }

  if (authLoading || jobLoading) {
    return (
      <div className="pt-28 pb-16 lg:pt-36 lg:pb-24 bg-slate-50 min-h-screen flex items-center justify-center">
        <div className="flex flex-col items-center gap-3">
          <Loader2 className="w-8 h-8 text-amber-500 animate-spin" />
          <p className="text-xs font-bold uppercase tracking-wider text-slate-500">
            Loading Application Portal...
          </p>
        </div>
      </div>
    )
  }

  if (jobError) {
    return (
      <div className="pt-28 pb-16 lg:pt-36 lg:pb-24 bg-slate-50 min-h-screen flex items-center justify-center">
        <Container>
          <div className="max-w-md mx-auto bg-white rounded-3xl p-8 border border-red-200 shadow-sm text-center space-y-4">
            <div className="w-12 h-12 rounded-2xl bg-red-50 text-red-600 flex items-center justify-center mx-auto">
              <AlertCircle className="w-6 h-6" />
            </div>
            <h2 className="text-lg font-bold text-slate-900">Position Unavailable</h2>
            <p className="text-xs text-slate-600 leading-relaxed">{jobError}</p>
            <Button onClick={() => navigate('/careers')} variant="secondary" size="md">
              <ArrowLeft className="w-4 h-4 mr-1.5" />
              <span>Return to Careers</span>
            </Button>
          </div>
        </Container>
      </div>
    )
  }

  return (
    <div className="pt-28 pb-16 lg:pt-36 lg:pb-24 bg-slate-50 min-h-screen">
      <Container>
        <div className="max-w-4xl mx-auto mb-6">
          <Link
            to="/careers"
            className="inline-flex items-center gap-2 text-xs font-bold text-slate-600 hover:text-amber-600 transition-colors uppercase tracking-wider"
          >
            <ArrowLeft className="w-4 h-4" />
            <span>Back to All Careers</span>
          </Link>
        </div>

        {/* Selected Job Banner */}
        {job && (
          <div className="max-w-4xl mx-auto mb-8 bg-[#0a192f] text-white rounded-3xl p-6 sm:p-8 border border-slate-800 shadow-xl">
            <div className="flex flex-col md:flex-row md:items-center justify-between gap-4">
              <div className="space-y-2">
                <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-amber-500/10 border border-amber-500/30 text-amber-400 text-[11px] font-bold uppercase tracking-wider">
                  <Briefcase className="w-3.5 h-3.5" />
                  <span>{job.department || 'Security Operations'}</span>
                </div>
                <h1 className="text-2xl sm:text-3xl font-black tracking-tight text-white">
                  {job.title}
                </h1>
                <div className="flex flex-wrap items-center gap-4 text-xs text-slate-300 pt-1">
                  {job.location && (
                    <span className="flex items-center gap-1.5">
                      <MapPin className="w-3.5 h-3.5 text-amber-400" />
                      {job.location}
                    </span>
                  )}
                  {job.employmentType && (
                    <span className="flex items-center gap-1.5 font-semibold text-amber-300">
                      <Clock className="w-3.5 h-3.5 text-amber-400" />
                      {job.employmentType}
                    </span>
                  )}
                </div>
              </div>
              <div className="shrink-0 bg-slate-900/70 border border-slate-800 rounded-2xl px-4 py-3 text-xs">
                <span className="text-[10px] uppercase tracking-wider text-amber-400 font-bold block">
                  Stage 1 Application
                </span>
                <span className="text-slate-300 mt-0.5 block">
                  Documents are collected only after approval
                </span>
              </div>
            </div>
          </div>
        )}

        <div className="max-w-4xl mx-auto">
          {isAdmin || isSupervisor ? (
            <div className="bg-white rounded-3xl p-8 sm:p-10 border border-slate-200 shadow-xl text-center space-y-4">
              <div className="w-16 h-16 rounded-2xl bg-amber-50 text-amber-600 flex items-center justify-center mx-auto border border-amber-200">
                <AlertTriangle className="w-8 h-8" />
              </div>
              <h2 className="text-xl sm:text-2xl font-black text-slate-900 tracking-tight">
                {isAdmin ? 'Administrator Account Detected' : 'Supervisor Account Detected'}
              </h2>
              <p className="text-xs sm:text-sm text-slate-600 max-w-md mx-auto leading-relaxed">
                You are currently signed in as {isAdmin ? 'an Administrator' : 'a Supervisor'} (
                <strong className="text-slate-800">{user?.email}</strong>). Internal portal accounts cannot submit candidate applications.
              </p>
              <div className="pt-2 flex flex-wrap items-center justify-center gap-3">
                <Button to={isAdmin ? '/admin' : '/supervisor'} variant="primary" size="md">
                  {isAdmin ? 'Go to Admin Portal' : 'Go to Supervisor Portal'}
                </Button>
                <Button onClick={logout} variant="secondary" size="md">
                  Sign Out to Apply as Candidate
                </Button>
              </div>
            </div>
          ) : submittedResponse ? (
            <div className="bg-white rounded-3xl p-8 sm:p-12 border border-emerald-200 shadow-xl text-center space-y-6">
              <div className="w-20 h-20 rounded-3xl bg-emerald-50 text-emerald-600 flex items-center justify-center mx-auto border border-emerald-200 shadow-inner">
                <CheckCircle2 className="w-10 h-10 stroke-[2.5]" />
              </div>

              <div className="space-y-2">
                <div className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-emerald-100 text-emerald-800 text-xs font-bold uppercase tracking-wider">
                  Application Registered
                </div>
                <h2 className="text-2xl sm:text-3xl font-black text-slate-900 tracking-tight">
                  Application Submitted Successfully!
                </h2>
                <p className="text-xs sm:text-sm text-slate-600 max-w-lg mx-auto leading-relaxed">
                  Thank you, <strong className="text-slate-900">{submittedResponse.applicantName || formData.fullName}</strong>. Your application for{' '}
                  <strong className="text-amber-700">{submittedResponse.jobTitle || job?.title}</strong> is now under review. If approved, you will be prompted to upload verification documents from your dashboard.
                </p>
              </div>

              <div className="bg-slate-50 rounded-2xl p-5 border border-slate-200 max-w-md mx-auto text-left text-xs space-y-2">
                <div className="flex justify-between items-center py-1 border-b border-slate-200">
                  <span className="text-slate-500 font-bold uppercase tracking-wider">Reference ID:</span>
                  <span className="font-mono font-bold text-slate-900 text-sm">
                    #APP-{submittedResponse.id}
                  </span>
                </div>
                <div className="flex justify-between items-center py-1 border-b border-slate-200">
                  <span className="text-slate-500 font-bold uppercase tracking-wider">Height:</span>
                  <span className="font-bold text-slate-900">
                    {submittedResponse.heightFormatted || `${formData.heightFeet} ft ${formData.heightInches} in`}
                  </span>
                </div>
                <div className="flex justify-between items-center py-1">
                  <span className="text-slate-500 font-bold uppercase tracking-wider">Initial Status:</span>
                  <span className="px-2.5 py-0.5 rounded-full bg-amber-100 text-amber-800 border border-amber-300 font-bold uppercase tracking-wider text-[11px]">
                    {submittedResponse.status || 'PENDING'}
                  </span>
                </div>
              </div>

              <div className="flex flex-wrap items-center justify-center gap-3 pt-2">
                <Button to="/my-applications" variant="primary" size="md">
                  <FileText className="w-4 h-4 mr-1.5" />
                  <span>View My Applications</span>
                </Button>
                <Button to="/careers" variant="secondary" size="md">
                  <ArrowLeft className="w-4 h-4 mr-1.5" />
                  <span>Back to Careers</span>
                </Button>
              </div>
            </div>
          ) : (
            <div className="bg-white rounded-3xl p-6 sm:p-10 border border-slate-200 shadow-xl space-y-8">
              <div className="border-b border-slate-200 pb-5">
                <h2 className="text-xl sm:text-2xl font-black text-slate-900 tracking-tight">
                  Security Candidate Application Form
                </h2>
                <p className="text-xs sm:text-sm text-slate-500 mt-1">
                  Complete your basic profile and upload a full size photograph. Identity documents (Aadhaar / 10th Marksheet) are only requested after initial approval.
                </p>
              </div>

              {apiError && (
                <div
                  role="alert"
                  className="p-4 rounded-2xl bg-rose-50 border border-rose-200 text-rose-800 text-xs sm:text-sm flex items-start gap-3"
                >
                  <AlertCircle className="w-5 h-5 text-rose-600 shrink-0 mt-0.5" />
                  <div className="flex-1 font-semibold leading-relaxed">{apiError}</div>
                  <button type="button" onClick={() => setApiError('')} className="text-rose-500 hover:text-rose-700">
                    <X className="w-4 h-4" />
                  </button>
                </div>
              )}

              <form onSubmit={handleSubmit} noValidate className="space-y-6">
                {/* 1. Candidate Personal Details */}
                <div>
                  <div className="flex items-center gap-2 mb-4 text-slate-900">
                    <User className="w-4 h-4 text-amber-500" />
                    <h3 className="text-sm font-black uppercase tracking-wider">
                      1. Personal & Contact Details
                    </h3>
                  </div>

                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                    <div>
                      <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1.5">
                        Full Name <span className="text-rose-500">*</span>
                      </label>
                      <input
                        type="text"
                        name="fullName"
                        value={formData.fullName}
                        onChange={handleChange}
                        placeholder="Enter your full name"
                        disabled={submitting}
                        className={`w-full px-4 py-3 rounded-xl bg-slate-50 border text-slate-900 text-xs sm:text-sm focus:outline-none transition-colors ${
                          validationErrors.fullName
                            ? 'border-rose-400 ring-2 ring-rose-500/20'
                            : 'border-slate-300 focus:border-amber-500 focus:bg-white'
                        }`}
                      />
                      {validationErrors.fullName && (
                        <p className="mt-1 text-xs text-rose-600 font-semibold">{validationErrors.fullName}</p>
                      )}
                    </div>

                    <div>
                      <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1.5">
                        Mobile Number <span className="text-rose-500">*</span>
                      </label>
                      <input
                        type="tel"
                        name="phone"
                        value={formData.phone}
                        onChange={handleChange}
                        placeholder="e.g. +91 98765 43210"
                        disabled={submitting}
                        className={`w-full px-4 py-3 rounded-xl bg-slate-50 border text-slate-900 text-xs sm:text-sm focus:outline-none transition-colors ${
                          validationErrors.phone
                            ? 'border-rose-400 ring-2 ring-rose-500/20'
                            : 'border-slate-300 focus:border-amber-500 focus:bg-white'
                        }`}
                      />
                      {validationErrors.phone && (
                        <p className="mt-1 text-xs text-rose-600 font-semibold">{validationErrors.phone}</p>
                      )}
                    </div>

                    <div className="sm:col-span-2">
                      <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1.5">
                        Full Address <span className="text-rose-500">*</span>
                      </label>
                      <textarea
                        name="address"
                        rows={3}
                        value={formData.address}
                        onChange={handleChange}
                        placeholder="House/Flat No., Street, Village/Colony, City, District, State, PIN Code"
                        disabled={submitting}
                        className={`w-full px-4 py-3 rounded-xl bg-slate-50 border text-slate-900 text-xs sm:text-sm focus:outline-none transition-colors ${
                          validationErrors.address
                            ? 'border-rose-400 ring-2 ring-rose-500/20'
                            : 'border-slate-300 focus:border-amber-500 focus:bg-white'
                        }`}
                      />
                      {validationErrors.address && (
                        <p className="mt-1 text-xs text-rose-600 font-semibold">{validationErrors.address}</p>
                      )}
                    </div>
                  </div>
                </div>

                {/* 2. Physical Height */}
                <div className="pt-4 border-t border-slate-200">
                  <div className="flex items-center gap-2 mb-4 text-slate-900">
                    <Ruler className="w-4 h-4 text-amber-500" />
                    <h3 className="text-sm font-black uppercase tracking-wider">
                      2. Physical Measurements
                    </h3>
                  </div>

                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 max-w-md">
                    <div>
                      <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1.5">
                        Height (Feet) <span className="text-rose-500">*</span>
                      </label>
                      <select
                        name="heightFeet"
                        value={formData.heightFeet}
                        onChange={handleChange}
                        disabled={submitting}
                        className="w-full px-4 py-3 rounded-xl bg-slate-50 border border-slate-300 text-slate-900 text-xs sm:text-sm font-semibold focus:border-amber-500 focus:outline-none focus:bg-white"
                      >
                        {HEIGHT_FEET_OPTIONS.map((ft) => (
                          <option key={ft} value={ft}>
                            {ft} Feet
                          </option>
                        ))}
                      </select>
                      {validationErrors.heightFeet && (
                        <p className="mt-1 text-xs text-rose-600 font-semibold">{validationErrors.heightFeet}</p>
                      )}
                    </div>

                    <div>
                      <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1.5">
                        Height (Inches) <span className="text-rose-500">*</span>
                      </label>
                      <select
                        name="heightInches"
                        value={formData.heightInches}
                        onChange={handleChange}
                        disabled={submitting}
                        className="w-full px-4 py-3 rounded-xl bg-slate-50 border border-slate-300 text-slate-900 text-xs sm:text-sm font-semibold focus:border-amber-500 focus:outline-none focus:bg-white"
                      >
                        {HEIGHT_INCHES_OPTIONS.map((inch) => (
                          <option key={inch} value={inch}>
                            {inch} {inch === 1 ? 'Inch' : 'Inches'}
                          </option>
                        ))}
                      </select>
                      {validationErrors.heightInches && (
                        <p className="mt-1 text-xs text-rose-600 font-semibold">{validationErrors.heightInches}</p>
                      )}
                    </div>
                  </div>
                </div>

                {/* 3. Full Size Photograph Upload */}
                <div className="pt-4 border-t border-slate-200">
                  <div className="flex items-center gap-2 mb-4 text-slate-900">
                    <Camera className="w-4 h-4 text-amber-500" />
                    <h3 className="text-sm font-black uppercase tracking-wider">
                      3. Full Size Photograph Upload <span className="text-rose-500">*</span>
                    </h3>
                  </div>

                  {!photoFile ? (
                    <label className="border-2 border-dashed border-slate-300 hover:border-amber-500 rounded-2xl p-6 sm:p-8 flex flex-col items-center justify-center gap-2.5 bg-slate-50/70 hover:bg-amber-50/20 cursor-pointer transition-colors group">
                      <input
                        type="file"
                        accept=".jpg,.jpeg,.png,image/jpeg,image/png"
                        onChange={handlePhotoChange}
                        disabled={submitting}
                        className="hidden"
                      />
                      <div className="w-12 h-12 rounded-2xl bg-amber-50 text-amber-600 flex items-center justify-center group-hover:scale-105 transition-transform">
                        <Upload className="w-6 h-6" />
                      </div>
                      <div className="text-center">
                        <span className="text-xs sm:text-sm font-bold text-slate-800 block">
                          Click to upload full size candidate photograph
                        </span>
                        <span className="text-[11px] text-slate-500 block mt-0.5">
                          Accepted formats: JPG, JPEG, PNG • Maximum size: 5 MB
                        </span>
                      </div>
                    </label>
                  ) : (
                    <div className="p-4 sm:p-5 rounded-2xl bg-slate-50 border border-slate-200 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
                      <div className="flex items-center gap-4 min-w-0">
                        {photoPreviewUrl && (
                          <img
                            src={photoPreviewUrl}
                            alt="Candidate upload preview"
                            className="w-20 h-24 rounded-xl object-cover border border-slate-300 shadow-xs shrink-0"
                          />
                        )}
                        <div className="min-w-0">
                          <p className="text-xs sm:text-sm font-bold text-slate-900 truncate">
                            {photoFile.name}
                          </p>
                          <p className="text-[11px] text-slate-500 font-mono mt-0.5">
                            {(photoFile.size / 1024 / 1024).toFixed(2)} MB • Verified Image Selected
                          </p>
                        </div>
                      </div>

                      <div className="flex items-center gap-2 shrink-0">
                        <label className="inline-flex items-center gap-1.5 px-3 py-2 rounded-xl border border-amber-300 bg-amber-50 hover:bg-amber-100 text-amber-900 text-xs font-bold cursor-pointer transition-colors">
                          <RefreshCw className="w-3.5 h-3.5" />
                          <span>Replace</span>
                          <input
                            type="file"
                            accept=".jpg,.jpeg,.png,image/jpeg,image/png"
                            onChange={handlePhotoChange}
                            disabled={submitting}
                            className="hidden"
                          />
                        </label>
                        <button
                          type="button"
                          onClick={removePhoto}
                          disabled={submitting}
                          className="inline-flex items-center gap-1.5 px-3 py-2 rounded-xl border border-rose-200 text-rose-700 hover:bg-rose-50 text-xs font-bold cursor-pointer transition-colors"
                        >
                          <X className="w-3.5 h-3.5" />
                          <span>Remove</span>
                        </button>
                      </div>
                    </div>
                  )}

                  {validationErrors.photo && (
                    <p className="mt-1.5 text-xs text-rose-600 font-semibold">{validationErrors.photo}</p>
                  )}
                </div>

                {/* 4. Declaration & Optional Future Consent */}
                <div className="pt-4 border-t border-slate-200 space-y-4">
                  <div
                    className={`p-4 rounded-2xl border ${
                      validationErrors.declarationAccepted
                        ? 'bg-rose-50/70 border-rose-300'
                        : 'bg-slate-50 border-slate-200'
                    }`}
                  >
                    <label className="flex items-start gap-3 cursor-pointer">
                      <input
                        type="checkbox"
                        name="declarationAccepted"
                        checked={formData.declarationAccepted}
                        onChange={handleChange}
                        disabled={submitting}
                        className="mt-0.5 rounded border-slate-300 text-amber-600 focus:ring-amber-500"
                      />
                      <span className="text-xs text-slate-800 leading-relaxed font-medium">
                        <strong className="text-slate-900 block mb-0.5">
                          Mandatory Declaration <span className="text-rose-500">*</span>
                        </strong>
                        {DECLARATION_TEXT}
                      </span>
                    </label>
                    {validationErrors.declarationAccepted && (
                      <p className="mt-2 text-xs text-rose-600 font-semibold pl-6">
                        {validationErrors.declarationAccepted}
                      </p>
                    )}
                  </div>

                  <div className="p-4 rounded-2xl bg-amber-50/40 border border-amber-200/80">
                    <label className="flex items-start gap-3 cursor-pointer">
                      <input
                        type="checkbox"
                        name="futureRecruitmentConsent"
                        checked={formData.futureRecruitmentConsent}
                        onChange={handleChange}
                        disabled={submitting}
                        className="mt-0.5 rounded border-slate-300 text-amber-600 focus:ring-amber-500"
                      />
                      <span className="text-xs text-slate-700 leading-relaxed">
                        <strong className="text-slate-900 block mb-0.5">
                          Future Recruitment Opportunities Consent (Optional)
                        </strong>
                        If my current application is not selected, I consent to BSS Suraksha Services retaining my contact details (Name, Mobile Number, Applied Role) to contact me for future security vacancies. You may withdraw this consent anytime from My Applications.
                      </span>
                    </label>
                  </div>
                </div>

                {/* Submit Button */}
                <div className="pt-4 border-t border-slate-200 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
                  <p className="text-[11px] text-slate-500 max-w-md">
                    Your photograph is stored in private encrypted storage and accessible only to authorized administrators.
                  </p>

                  <Button
                    type="submit"
                    variant="primary"
                    size="lg"
                    disabled={submitting || !formData.declarationAccepted}
                    className="w-full sm:w-auto"
                  >
                    {submitting ? (
                      <>
                        <Loader2 className="w-4 h-4 animate-spin mr-2" />
                        <span>Submitting Application...</span>
                      </>
                    ) : (
                      <>
                        <ShieldCheck className="w-4 h-4 mr-2" />
                        <span>Submit Application</span>
                      </>
                    )}
                  </Button>
                </div>
              </form>
            </div>
          )}
        </div>
      </Container>
    </div>
  )
}

export default CareerApplication
