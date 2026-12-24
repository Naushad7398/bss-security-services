import React, { useState, useEffect, useRef } from 'react'
import { Link, useNavigate, useLocation } from 'react-router-dom'
import {
  ShieldCheck,
  ArrowLeft,
  Clock,
  RotateCcw,
  AlertCircle,
  CheckCircle2,
  Loader2,
  Mail,
} from 'lucide-react'
import Container from '../components/common/Container'
import Button from '../components/common/Button'
import { authApi } from '../services/api'

const OTP_DURATION_SECONDS = 300
const RESEND_COOLDOWN_SECONDS = 60

export const VerifyOTP = () => {
  const navigate = useNavigate()
  const location = useLocation()

  const email = location.state?.email || ''
  const initialBanner = location.state?.message || ''

  const [digits, setDigits] = useState(['', '', '', '', '', ''])
  const [otpSecondsLeft, setOtpSecondsLeft] = useState(OTP_DURATION_SECONDS)
  const [resendCooldown, setResendCooldown] = useState(RESEND_COOLDOWN_SECONDS)
  const [loading, setLoading] = useState(false)
  const [resending, setResending] = useState(false)
  const [error, setError] = useState('')
  const [infoMessage, setInfoMessage] = useState(initialBanner)

  const inputRefs = useRef([])

  useEffect(() => {
    inputRefs.current[0]?.focus()
  }, [])

  useEffect(() => {
    if (otpSecondsLeft <= 0) return
    const interval = setInterval(() => {
      setOtpSecondsLeft((prev) => (prev > 0 ? prev - 1 : 0))
    }, 1000)
    return () => clearInterval(interval)
  }, [otpSecondsLeft])

  useEffect(() => {
    if (resendCooldown <= 0) return
    const interval = setInterval(() => {
      setResendCooldown((prev) => (prev > 0 ? prev - 1 : 0))
    }, 1000)
    return () => clearInterval(interval)
  }, [resendCooldown])

  const formatCountdown = (totalSeconds) => {
    const mins = Math.floor(totalSeconds / 60)
    const secs = totalSeconds % 60
    return `${String(mins).padStart(2, '0')}:${String(secs).padStart(2, '0')}`
  }

  const handleDigitChange = (index, rawValue) => {
    const numeric = rawValue.replace(/\D/g, '')
    if (!numeric) {
      const next = [...digits]
      next[index] = ''
      setDigits(next)
      if (error) setError('')
      return
    }

    // Handle multi-digit typing / autofill neatly
    const chars = numeric.slice(0, 6 - index).split('')
    const next = [...digits]
    chars.forEach((ch, offset) => {
      if (index + offset < 6) {
        next[index + offset] = ch
      }
    })
    setDigits(next)
    if (error) setError('')

    const nextFocus = Math.min(index + chars.length, 5)
    inputRefs.current[nextFocus]?.focus()
  }

  const handleKeyDown = (index, e) => {
    if (e.key === 'Backspace') {
      if (digits[index]) {
        const next = [...digits]
        next[index] = ''
        setDigits(next)
      } else if (index > 0) {
        const next = [...digits]
        next[index - 1] = ''
        setDigits(next)
        inputRefs.current[index - 1]?.focus()
      }
      e.preventDefault()
    } else if (e.key === 'ArrowLeft' && index > 0) {
      inputRefs.current[index - 1]?.focus()
    } else if (e.key === 'ArrowRight' && index < 5) {
      inputRefs.current[index + 1]?.focus()
    }
  }

  const handlePaste = (e) => {
    e.preventDefault()
    const pasted = (e.clipboardData?.getData('text') || '').replace(/\D/g, '').slice(0, 6)
    if (!pasted) return
    const next = ['', '', '', '', '', '']
    pasted.split('').forEach((ch, i) => {
      next[i] = ch
    })
    setDigits(next)
    if (error) setError('')
    const focusIdx = Math.min(pasted.length, 5)
    inputRefs.current[focusIdx]?.focus()
  }

  const handleVerify = async (e) => {
    e.preventDefault()
    if (!email) {
      setError('Email address session missing. Please request an OTP again.')
      return
    }
    if (otpSecondsLeft <= 0) {
      setError('Verification code has expired. Please click Resend OTP to receive a new code.')
      return
    }
    const otp = digits.join('')
    if (otp.length !== 6) {
      setError('Please enter all 6 digits of your verification code.')
      return
    }

    setLoading(true)
    setError('')
    try {
      const response = await authApi.verifyOtp({ email, otp })
      navigate('/reset-password', {
        replace: true,
        state: {
          email,
          resetToken: response.resetToken,
          expiresInSeconds: response.expiresInSeconds,
        },
      })
    } catch (err) {
      setError(err.message || 'Invalid or expired verification code.')
    } finally {
      setLoading(false)
    }
  }

  const handleResend = async () => {
    if (!email || resendCooldown > 0 || resending) return
    setResending(true)
    setError('')
    try {
      const res = await authApi.resendOtp(email)
      setDigits(['', '', '', '', '', ''])
      setOtpSecondsLeft(OTP_DURATION_SECONDS)
      setResendCooldown(RESEND_COOLDOWN_SECONDS)
      setInfoMessage(res?.message || 'If an account exists with this email address, a verification code has been sent.')
      inputRefs.current[0]?.focus()
    } catch (err) {
      setError(err.message || 'Unable to resend OTP right now. Please wait before trying again.')
    } finally {
      setResending(false)
    }
  }

  if (!email) {
    return (
      <div className="pt-28 pb-16 lg:pt-36 lg:pb-24 bg-slate-50 min-h-screen flex items-center">
        <Container>
          <div className="max-w-md mx-auto bg-white rounded-3xl p-8 border border-slate-200 shadow-xl text-center space-y-4">
            <AlertCircle className="w-10 h-10 text-amber-500 mx-auto" />
            <h1 className="text-xl font-black text-slate-900">Email Session Required</h1>
            <p className="text-xs text-slate-600">
              Please enter your registered email first to request a 6-digit verification code.
            </p>
            <Button to="/forgot-password" variant="primary" size="md" className="w-full justify-center">
              Go to Forgot Password
            </Button>
          </div>
        </Container>
      </div>
    )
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
            <div className="text-center mb-6">
              <div className="inline-flex items-center justify-center w-14 h-14 rounded-2xl bg-[#0a192f] text-amber-400 mb-4 shadow-md shadow-slate-900/10">
                <ShieldCheck className="w-7 h-7 stroke-[2.2]" />
              </div>
              <h1 className="text-2xl sm:text-3xl font-black text-slate-900 tracking-tight">
                Verify OTP
              </h1>
              <p className="text-xs sm:text-sm text-slate-600 mt-1.5">
                Enter the 6-digit verification code sent to
              </p>
              <div className="mt-2 inline-flex items-center gap-2 px-3 py-1 rounded-full bg-slate-100 border border-slate-200 text-xs font-bold text-slate-800">
                <Mail className="w-3.5 h-3.5 text-amber-600" />
                <span>{email}</span>
              </div>
            </div>

            {infoMessage && (
              <div className="mb-5 p-3.5 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs flex items-start gap-2">
                <CheckCircle2 className="w-4 h-4 text-emerald-600 shrink-0 mt-0.5" />
                <span>{infoMessage}</span>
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

            {otpSecondsLeft === 0 && (
              <div className="mb-5 p-3.5 rounded-xl bg-amber-50 border border-amber-300 text-amber-900 text-xs font-semibold flex items-center gap-2">
                <Clock className="w-4 h-4 text-amber-600 shrink-0" />
                <span>This verification code has expired. Please request a new OTP below.</span>
              </div>
            )}

            <form onSubmit={handleVerify} noValidate className="space-y-6">
              <div>
                <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-3 text-center">
                  6-Digit Verification Code
                </label>
                <div className="grid grid-cols-6 gap-2 sm:gap-2.5" onPaste={handlePaste}>
                  {digits.map((digit, idx) => (
                    <input
                      key={idx}
                      ref={(el) => {
                        inputRefs.current[idx] = el
                      }}
                      type="text"
                      inputMode="numeric"
                      autoComplete={idx === 0 ? 'one-time-code' : 'off'}
                      maxLength={1}
                      aria-label={`OTP digit ${idx + 1} of 6`}
                      value={digit}
                      disabled={loading}
                      onChange={(e) => handleDigitChange(idx, e.target.value)}
                      onKeyDown={(e) => handleKeyDown(idx, e)}
                      className="w-full h-12 sm:h-13 text-center text-lg sm:text-xl font-black font-mono rounded-xl bg-slate-50 border border-slate-300 text-[#0a192f] focus:border-amber-500 focus:ring-2 focus:ring-amber-500/25 focus:outline-none transition-all disabled:opacity-60"
                    />
                  ))}
                </div>
              </div>

              {/* 5-Minute Validity Countdown */}
              <div className="flex items-center justify-center gap-2 text-xs font-bold">
                <Clock className={`w-4 h-4 ${otpSecondsLeft > 60 ? 'text-amber-600' : 'text-rose-600'}`} />
                <span className={otpSecondsLeft > 60 ? 'text-slate-700' : 'text-rose-700'}>
                  {otpSecondsLeft > 0
                    ? `Code expires in ${formatCountdown(otpSecondsLeft)}`
                    : 'Verification code expired'}
                </span>
              </div>

              <Button
                type="submit"
                variant="primary"
                size="md"
                disabled={loading || otpSecondsLeft <= 0}
                className="w-full justify-center py-3 text-xs font-black uppercase tracking-wider"
              >
                {loading ? (
                  <span className="flex items-center gap-2">
                    <Loader2 className="w-4 h-4 animate-spin" />
                    Verifying Code...
                  </span>
                ) : (
                  'Verify OTP'
                )}
              </Button>
            </form>

            {/* Resend & Change Email Options */}
            <div className="mt-6 pt-5 border-t border-slate-200 flex flex-col sm:flex-row items-center justify-between gap-3 text-xs">
              <button
                type="button"
                disabled={resendCooldown > 0 || resending}
                onClick={handleResend}
                className="inline-flex items-center gap-1.5 font-bold text-amber-700 hover:text-amber-800 disabled:text-slate-400 disabled:cursor-not-allowed cursor-pointer transition-colors"
              >
                <RotateCcw className={`w-3.5 h-3.5 ${resending ? 'animate-spin' : ''}`} />
                <span>
                  {resending
                    ? 'Sending...'
                    : resendCooldown > 0
                      ? `Resend OTP in ${resendCooldown}s`
                      : 'Resend OTP'}
                </span>
              </button>

              <Link
                to="/forgot-password"
                state={{ email }}
                className="font-bold text-slate-600 hover:text-[#0a192f] transition-colors"
              >
                Change Email
              </Link>
            </div>
          </div>
        </div>
      </Container>
    </div>
  )
}

export default VerifyOTP
