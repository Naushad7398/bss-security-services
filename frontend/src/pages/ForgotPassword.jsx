import React, { useState, useEffect } from 'react'
import { Link, useNavigate, useLocation } from 'react-router-dom'
import {
  Shield,
  Mail,
  ArrowLeft,
  ArrowRight,
  AlertCircle,
  CheckCircle2,
  Loader2,
} from 'lucide-react'
import Container from '../components/common/Container'
import Button from '../components/common/Button'
import { authApi } from '../services/api'

const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
const GENERIC_SUCCESS_MESSAGE =
  'If an account exists with this email address, a verification code has been sent.'

export const ForgotPassword = () => {
  const navigate = useNavigate()
  const location = useLocation()

  const [email, setEmail] = useState(location.state?.email || '')
  const [validationError, setValidationError] = useState('')
  const [error, setError] = useState('')
  const [successMessage, setSuccessMessage] = useState('')
  const [loading, setLoading] = useState(false)

  useEffect(() => {
    if (!successMessage) return
    const timer = setTimeout(() => {
      navigate('/verify-otp', {
        state: {
          email: email.trim().toLowerCase(),
          message: successMessage,
          otpRequestedAt: Date.now(),
        },
      })
    }, 1200)
    return () => clearTimeout(timer)
  }, [successMessage, email, navigate])

  const handleSubmit = async (e) => {
    e.preventDefault()
    const trimmed = email.trim()
    if (!trimmed) {
      setValidationError('Registered email address is required.')
      return
    }
    if (!EMAIL_REGEX.test(trimmed)) {
      setValidationError('Please enter a valid email address.')
      return
    }

    setValidationError('')
    setError('')
    setLoading(true)

    try {
      const response = await authApi.forgotPassword(trimmed)
      setSuccessMessage(response?.message || GENERIC_SUCCESS_MESSAGE)
    } catch (err) {
      setError(err.message || 'Unable to process password recovery request right now.')
    } finally {
      setLoading(false)
    }
  }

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
            <div className="text-center mb-8">
              <div className="inline-flex items-center justify-center w-14 h-14 rounded-2xl bg-[#0a192f] text-amber-400 mb-4 shadow-md shadow-slate-900/10">
                <Shield className="w-7 h-7 stroke-[2.2]" />
              </div>
              <h1 className="text-2xl sm:text-3xl font-black text-slate-900 tracking-tight">
                Forgot Password
              </h1>
              <p className="text-sm text-slate-600 mt-1.5">
                Enter your registered BSS account email to receive a 6-digit OTP
              </p>
            </div>

            {successMessage && (
              <div
                role="status"
                className="mb-6 p-4 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-900 text-sm space-y-2"
              >
                <div className="flex items-start gap-2.5">
                  <CheckCircle2 className="w-5 h-5 text-emerald-600 shrink-0 mt-0.5" />
                  <span className="font-medium leading-snug">{successMessage}</span>
                </div>
                <button
                  type="button"
                  onClick={() =>
                    navigate('/verify-otp', {
                      state: {
                        email: email.trim().toLowerCase(),
                        message: successMessage,
                        otpRequestedAt: Date.now(),
                      },
                    })
                  }
                  className="inline-flex items-center gap-1.5 text-xs font-bold text-amber-700 hover:text-amber-800 ml-7 cursor-pointer"
                >
                  <span>Proceed to OTP Verification</span>
                  <ArrowRight className="w-3.5 h-3.5" />
                </button>
              </div>
            )}

            {error && (
              <div
                role="alert"
                className="mb-6 p-4 rounded-xl bg-red-50 border border-red-200 text-red-700 text-sm flex items-start gap-2.5"
              >
                <AlertCircle className="w-5 h-5 text-red-600 shrink-0 mt-0.5" />
                <span className="leading-snug">{error}</span>
              </div>
            )}

            <form onSubmit={handleSubmit} noValidate className="space-y-5">
              <div>
                <label
                  htmlFor="forgot-email"
                  className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1.5"
                >
                  Registered Email Address
                </label>
                <div className="relative">
                  <div className="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none text-slate-400">
                    <Mail className="w-4 h-4" />
                  </div>
                  <input
                    id="forgot-email"
                    name="email"
                    type="email"
                    autoComplete="email"
                    value={email}
                    onChange={(e) => {
                      setEmail(e.target.value)
                      if (validationError) setValidationError('')
                      if (error) setError('')
                    }}
                    placeholder="Enter your registered email"
                    disabled={loading}
                    className={`w-full pl-10 pr-4 py-2.5 rounded-lg bg-slate-50 border text-slate-900 text-sm focus:outline-none transition-colors disabled:opacity-60 ${
                      validationError
                        ? 'border-red-400 focus:border-red-500 focus:ring-2 focus:ring-red-500/20'
                        : 'border-slate-300 focus:border-amber-500 focus:ring-2 focus:ring-amber-500/20'
                    }`}
                  />
                </div>
                {validationError && (
                  <p className="mt-1 text-xs text-red-600 font-medium">{validationError}</p>
                )}
              </div>

              <Button
                type="submit"
                variant="primary"
                size="md"
                disabled={loading}
                className="w-full justify-center py-3 text-xs font-black uppercase tracking-wider"
              >
                {loading ? (
                  <span className="flex items-center gap-2">
                    <Loader2 className="w-4 h-4 animate-spin" />
                    Sending OTP...
                  </span>
                ) : (
                  'Send OTP'
                )}
              </Button>
            </form>

            <div className="mt-8 pt-6 border-t border-slate-200 text-center">
              <Link
                to="/login"
                className="text-xs font-bold text-slate-600 hover:text-amber-600 transition-colors"
              >
                Remembered your password? Back to Login
              </Link>
            </div>
          </div>
        </div>
      </Container>
    </div>
  )
}

export default ForgotPassword
