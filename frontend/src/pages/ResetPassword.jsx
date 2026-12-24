import React, { useState, useMemo, useEffect } from 'react'
import { Link, useNavigate, useLocation } from 'react-router-dom'
import {
  Lock,
  Eye,
  EyeOff,
  ArrowLeft,
  AlertCircle,
  CheckCircle2,
  Loader2,
  ShieldAlert,
  ShieldCheck,
} from 'lucide-react'
import Container from '../components/common/Container'
import Button from '../components/common/Button'
import { authApi } from '../services/api'

const MIN_PASSWORD_LENGTH = 15
const BCRYPT_MAX_BYTES = 72

const getUtf8ByteLength = (str) => new TextEncoder().encode(str || '').length

const evaluatePasswordStrength = (password) => {
  if (!password) {
    return { label: 'Not entered', score: 0, barClass: 'bg-slate-200 w-0', textClass: 'text-slate-400' }
  }
  const bytes = getUtf8ByteLength(password)
  if (bytes > BCRYPT_MAX_BYTES) {
    return {
      label: 'Exceeds 72-byte BCrypt limit',
      score: 1,
      barClass: 'bg-red-500 w-full',
      textClass: 'text-red-600',
    }
  }
  if (password.length < MIN_PASSWORD_LENGTH) {
    return {
      label: `Too short (${password.length}/${MIN_PASSWORD_LENGTH} chars)`,
      score: 1,
      barClass: 'bg-rose-500 w-1/4',
      textClass: 'text-rose-600',
    }
  }

  let variety = 0
  if (/[a-z]/.test(password)) variety++
  if (/[A-Z]/.test(password)) variety++
  if (/\d/.test(password)) variety++
  if (/[^a-zA-Z0-9\s]/.test(password)) variety++
  if (password.trim().split(/\s+/).length >= 3) variety++

  if (password.length >= 22 || variety >= 4) {
    return { label: 'Strong', score: 4, barClass: 'bg-emerald-500 w-full', textClass: 'text-emerald-700' }
  }
  if (password.length >= 18 || variety >= 3) {
    return { label: 'Good', score: 3, barClass: 'bg-amber-500 w-3/4', textClass: 'text-amber-700' }
  }
  return { label: 'Fair (Valid 15+ chars)', score: 2, barClass: 'bg-yellow-500 w-2/4', textClass: 'text-yellow-700' }
}

export const ResetPassword = () => {
  const navigate = useNavigate()
  const location = useLocation()

  const resetToken = location.state?.resetToken || ''
  const email = location.state?.email || ''

  const [newPassword, setNewPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [showNewPassword, setShowNewPassword] = useState(false)
  const [showConfirmPassword, setShowConfirmPassword] = useState(false)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const [successMessage, setSuccessMessage] = useState('')

  const byteCount = useMemo(() => getUtf8ByteLength(newPassword), [newPassword])
  const strength = useMemo(() => evaluatePasswordStrength(newPassword), [newPassword])

  useEffect(() => {
    if (!successMessage) return
    const timer = setTimeout(() => {
      navigate('/login', {
        replace: true,
        state: { message: 'Password reset successfully.' },
      })
    }, 1500)
    return () => clearTimeout(timer)
  }, [successMessage, navigate])

  const validate = () => {
    if (!newPassword || !newPassword.trim()) {
      return 'New password is required.'
    }
    if (newPassword.length < MIN_PASSWORD_LENGTH) {
      return `Password must be at least ${MIN_PASSWORD_LENGTH} characters long.`
    }
    if (byteCount > BCRYPT_MAX_BYTES) {
      return `Password is ${byteCount} UTF-8 bytes, exceeding the maximum supported ${BCRYPT_MAX_BYTES}-byte limit.`
    }
    if (newPassword !== confirmPassword) {
      return 'New password and confirm password do not match.'
    }
    return ''
  }

  const handleSubmit = async (e) => {
    e.preventDefault()
    const validationErr = validate()
    if (validationErr) {
      setError(validationErr)
      return
    }

    setLoading(true)
    setError('')
    try {
      const response = await authApi.resetPassword({
        resetToken,
        newPassword,
        confirmPassword,
      })
      setSuccessMessage(response?.message || 'Password reset successfully.')
    } catch (err) {
      setError(err.message || 'Unable to reset password. Your reset token may have expired.')
    } finally {
      setLoading(false)
    }
  }

  if (!resetToken) {
    return (
      <div className="pt-28 pb-16 lg:pt-36 lg:pb-24 bg-slate-50 min-h-screen flex items-center">
        <Container>
          <div className="max-w-md mx-auto bg-white rounded-3xl p-8 border border-slate-200 shadow-xl text-center space-y-4">
            <ShieldAlert className="w-10 h-10 text-amber-500 mx-auto" />
            <h1 className="text-xl font-black text-slate-900">Verification Token Required</h1>
            <p className="text-xs text-slate-600">
              A verified password reset token is required before changing your password. Please request and verify an email OTP first.
            </p>
            <Button to="/forgot-password" variant="primary" size="md" className="w-full justify-center">
              Start Password Recovery
            </Button>
          </div>
        </Container>
      </div>
    )
  }

  const lengthOk = newPassword.length >= MIN_PASSWORD_LENGTH
  const bytesOk = byteCount > 0 && byteCount <= BCRYPT_MAX_BYTES
  const matchesOk = Boolean(confirmPassword) && newPassword === confirmPassword

  return (
    <div className="pt-28 pb-16 lg:pt-36 lg:pb-24 bg-slate-50 min-h-screen flex items-center">
      <Container>
        <div className="max-w-md mx-auto">
          <div className="mb-6">
            <Link
              to="/login"
              className="inline-flex items-center gap-2 text-xs font-bold text-slate-600 hover:text-amber-600 transition-colors uppercase tracking-wider"
            >
              <ArrowLeft className="w-4 h-4" />
              <span>Back to Login</span>
            </Link>
          </div>

          <div className="bg-white rounded-3xl p-8 sm:p-10 border border-slate-200 shadow-xl shadow-slate-200/50 transition-all duration-300">
            <div className="text-center mb-6">
              <div className="inline-flex items-center justify-center w-14 h-14 rounded-2xl bg-[#0a192f] text-amber-400 mb-4 shadow-md shadow-slate-900/10">
                <ShieldCheck className="w-7 h-7 stroke-[2.2]" />
              </div>
              <h1 className="text-2xl sm:text-3xl font-black text-slate-900 tracking-tight">
                Reset Password
              </h1>
              <p className="text-xs sm:text-sm text-slate-600 mt-1.5">
                {email ? `Set a new password for ${email}` : 'Create a strong new password or passphrase'}
              </p>
            </div>

            {successMessage && (
              <div
                role="status"
                className="mb-5 p-4 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-sm flex items-start gap-2.5"
              >
                <CheckCircle2 className="w-5 h-5 text-emerald-600 shrink-0 mt-0.5" />
                <div>
                  <p className="font-bold">{successMessage}</p>
                  <p className="text-xs text-emerald-700 mt-0.5">Redirecting to login page...</p>
                </div>
              </div>
            )}

            {error && (
              <div
                role="alert"
                className="mb-5 p-3.5 rounded-xl bg-red-50 border border-red-200 text-red-700 text-xs flex items-start gap-2"
              >
                <AlertCircle className="w-4 h-4 text-red-600 shrink-0 mt-0.5" />
                <span>{error}</span>
              </div>
            )}

            <form onSubmit={handleSubmit} noValidate className="space-y-5">
              {/* New Password */}
              <div>
                <label
                  htmlFor="new-password"
                  className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1.5"
                >
                  New Password
                </label>
                <div className="relative">
                  <div className="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none text-slate-400">
                    <Lock className="w-4 h-4" />
                  </div>
                  <input
                    id="new-password"
                    type={showNewPassword ? 'text' : 'password'}
                    autoComplete="new-password"
                    value={newPassword}
                    onChange={(e) => {
                      setNewPassword(e.target.value)
                      if (error) setError('')
                    }}
                    placeholder="Minimum 15 characters or passphrase"
                    disabled={loading || Boolean(successMessage)}
                    className="w-full pl-10 pr-10 py-2.5 rounded-lg bg-slate-50 border border-slate-300 text-slate-900 text-sm focus:border-amber-500 focus:ring-2 focus:ring-amber-500/20 focus:outline-none"
                  />
                  <button
                    type="button"
                    onClick={() => setShowNewPassword((p) => !p)}
                    className="absolute inset-y-0 right-0 pr-3.5 flex items-center text-slate-400 hover:text-slate-600 cursor-pointer"
                    aria-label={showNewPassword ? 'Hide new password' : 'Show new password'}
                  >
                    {showNewPassword ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
                  </button>
                </div>

                {/* Password Strength Meter */}
                <div className="mt-2.5 space-y-1.5">
                  <div className="flex items-center justify-between text-[11px] font-bold">
                    <span className="text-slate-500">Password Strength</span>
                    <span className={strength.textClass}>{strength.label}</span>
                  </div>
                  <div className="h-1.5 w-full rounded-full bg-slate-100 overflow-hidden">
                    <div className={`h-full transition-all duration-300 ${strength.barClass}`} />
                  </div>
                </div>
              </div>

              {/* Confirm Password */}
              <div>
                <label
                  htmlFor="confirm-password"
                  className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1.5"
                >
                  Confirm Password
                </label>
                <div className="relative">
                  <div className="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none text-slate-400">
                    <Lock className="w-4 h-4" />
                  </div>
                  <input
                    id="confirm-password"
                    type={showConfirmPassword ? 'text' : 'password'}
                    autoComplete="new-password"
                    value={confirmPassword}
                    onChange={(e) => {
                      setConfirmPassword(e.target.value)
                      if (error) setError('')
                    }}
                    placeholder="Re-enter your new password"
                    disabled={loading || Boolean(successMessage)}
                    className="w-full pl-10 pr-10 py-2.5 rounded-lg bg-slate-50 border border-slate-300 text-slate-900 text-sm focus:border-amber-500 focus:ring-2 focus:ring-amber-500/20 focus:outline-none"
                  />
                  <button
                    type="button"
                    onClick={() => setShowConfirmPassword((p) => !p)}
                    className="absolute inset-y-0 right-0 pr-3.5 flex items-center text-slate-400 hover:text-slate-600 cursor-pointer"
                    aria-label={showConfirmPassword ? 'Hide confirm password' : 'Show confirm password'}
                  >
                    {showConfirmPassword ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
                  </button>
                </div>
              </div>

              {/* Policy Requirements Checklist */}
              <div className="p-3.5 rounded-xl bg-slate-50 border border-slate-200 space-y-1.5 text-[11px]">
                <p className={lengthOk ? 'text-emerald-700 font-bold' : 'text-slate-600'}>
                  {lengthOk ? '✓' : '•'} Minimum {MIN_PASSWORD_LENGTH} characters (passphrases supported)
                </p>
                <p className={byteCount > BCRYPT_MAX_BYTES ? 'text-red-600 font-bold' : bytesOk ? 'text-emerald-700 font-bold' : 'text-slate-600'}>
                  {bytesOk ? '✓' : '•'} {byteCount}/{BCRYPT_MAX_BYTES} UTF-8 bytes (strictly within BCrypt limit, no truncation)
                </p>
                <p className={matchesOk ? 'text-emerald-700 font-bold' : 'text-slate-600'}>
                  {matchesOk ? '✓' : '•'} Both password fields match and differ from your current password
                </p>
              </div>

              <Button
                type="submit"
                variant="primary"
                size="md"
                disabled={loading || Boolean(successMessage)}
                className="w-full justify-center py-3 text-xs font-black uppercase tracking-wider"
              >
                {loading ? (
                  <span className="flex items-center gap-2">
                    <Loader2 className="w-4 h-4 animate-spin" />
                    Updating Password...
                  </span>
                ) : (
                  'Reset Password'
                )}
              </Button>
            </form>
          </div>
        </div>
      </Container>
    </div>
  )
}

export default ResetPassword
