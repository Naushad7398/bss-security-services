import React, { useState } from 'react'
import { Link, useNavigate, useLocation } from 'react-router-dom'
import { motion } from 'framer-motion'
import {
  Shield,
  Lock,
  Mail,
  Eye,
  EyeOff,
  ArrowLeft,
  AlertCircle,
  CheckCircle2,
  Loader2,
} from 'lucide-react'
import bssLogo from '../assets/images/logo.png'
import { useAuth } from '../context/AuthContext'

// Auto-discovers any local corporate security MP4/WebM placed in src/assets/videos/
const videoModules = import.meta.glob('../assets/videos/*.{mp4,webm,mov}', {
  eager: true,
  import: 'default',
})
const backgroundVideoSrc = Object.values(videoModules)[0] || null
const DAYLIGHT_GUARD_POSTER = '/09c69507-5027-450b-86c9-711d31372e55.png'

export const Login = () => {
  const navigate = useNavigate()
  const location = useLocation()
  const { login } = useAuth()

  const [formData, setFormData] = useState({
    email: '',
    password: '',
  })
  const [showPassword, setShowPassword] = useState(false)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const [validationErrors, setValidationErrors] = useState({})
  const [videoReady, setVideoReady] = useState(false)

  // Success message passed from registration or password reset redirect (if present)
  const registrationSuccess = location.state?.message || ''

  const handleChange = (e) => {
    const { name, value } = e.target
    setFormData((prev) => ({ ...prev, [name]: value }))
    if (validationErrors[name]) {
      setValidationErrors((prev) => ({ ...prev, [name]: '' }))
    }
    if (error) setError('')
  }

  const validate = () => {
    const errors = {}
    if (!formData.email.trim()) {
      errors.email = 'Email address is required'
    } else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(formData.email.trim())) {
      errors.email = 'Please provide a valid email address'
    }

    if (!formData.password) {
      errors.password = 'Password is required'
    }

    setValidationErrors(errors)
    return Object.keys(errors).length === 0
  }

  const handleSubmit = async (e) => {
    e.preventDefault()
    if (!validate()) return

    setLoading(true)
    setError('')

    try {
      const userProfile = await login({
        email: formData.email.trim(),
        password: formData.password,
      })

      const requestedRoute = location.state?.from
      const requestedPath = requestedRoute?.pathname
        ? `${requestedRoute.pathname}${requestedRoute.search || ''}${requestedRoute.hash || ''}`
        : ''
      const role = userProfile?.role
      const isAdmin = role === 'ADMIN'
      const isSupervisor = role === 'SUPERVISOR'

      const isAllowedDestination = (pathname) => {
        if (!pathname) return false
        if (pathname.startsWith('/admin')) return isAdmin
        if (pathname.startsWith('/supervisor')) return isSupervisor
        if (pathname.startsWith('/my-applications') || pathname.startsWith('/careers/apply')) {
          return role === 'APPLICANT'
        }
        return true
      }

      // Preserve protected destinations when the authenticated role is allowed to use them.
      if (requestedPath && isAllowedDestination(requestedRoute.pathname)) {
        navigate(requestedPath, { replace: true })
      } else if (isAdmin) {
        navigate('/admin', { replace: true })
      } else if (isSupervisor) {
        navigate('/supervisor', { replace: true })
      } else {
        navigate('/careers', { replace: true })
      }
    } catch (err) {
      setError(err.message || 'Invalid email or password. Please verify your credentials.')
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="relative min-h-screen w-full overflow-hidden bg-[#F5F5F5] flex items-center justify-center pt-28 pb-14 px-4 sm:px-6 lg:pt-32">
      {/* Full-Screen Natural Daylight Corporate Security Media Layer */}
      <div className="absolute inset-0 z-0 overflow-hidden pointer-events-none">
        {!videoReady && (
          <motion.img
            src={DAYLIGHT_GUARD_POSTER}
            alt="Uniformed BSS security guard on duty at a modern corporate building in daylight"
            initial={{ scale: 1.03 }}
            animate={{ scale: [1.03, 1.07, 1.03] }}
            transition={{ duration: 22, repeat: Infinity, ease: 'easeInOut' }}
            className="w-full h-full object-cover object-center"
          />
        )}

        <video
          autoPlay
          muted
          loop
          playsInline
          poster={DAYLIGHT_GUARD_POSTER}
          onCanPlay={() => setVideoReady(true)}
          onError={() => setVideoReady(false)}
          className={`w-full h-full object-cover object-center transition-opacity duration-700 ${
            videoReady ? 'opacity-100' : 'opacity-0'
          }`}
          aria-hidden="true"
        >
          {backgroundVideoSrc && <source src={backgroundVideoSrc} type="video/mp4" />}
        </video>

        {/* Subtle Light Neutral Daylight Veil (No dark navy or blue overlays) */}
        <div
          className="absolute inset-0"
          style={{
            background:
              'linear-gradient(135deg, rgba(245, 245, 245, 0.22) 0%, rgba(255, 255, 255, 0.12) 50%, rgba(245, 245, 245, 0.24) 100%)',
          }}
        />
      </div>

      {/* Centered Glassmorphism Login Card Container */}
      <motion.div
        initial={{ opacity: 0, y: 24, scale: 0.98 }}
        animate={{ opacity: 1, y: 0, scale: 1 }}
        transition={{ duration: 0.6, ease: [0.16, 1, 0.3, 1] }}
        className="relative z-10 w-full max-w-md mx-auto"
      >
        {/* Back to Home Link */}
        <div className="mb-4 flex justify-start">
          <Link
            to="/"
            className="inline-flex items-center gap-2 px-4 py-2 rounded-full text-xs font-bold uppercase tracking-wider text-[#222222] transition-all duration-200 hover:-translate-y-0.5 hover:border-[#FBBF24]"
            style={{
              background: 'rgba(255, 255, 255, 0.45)',
              backdropFilter: 'blur(14px)',
              WebkitBackdropFilter: 'blur(14px)',
              border: '1px solid rgba(255, 255, 255, 0.65)',
              boxShadow: '0 6px 20px rgba(0, 0, 0, 0.08)',
            }}
          >
            <ArrowLeft className="w-4 h-4 text-[#222222]" />
            <span>Back to Home</span>
          </Link>
        </div>

        {/* Floating Frosted White Glassmorphism Login Card */}
        <motion.div
          animate={{ y: [0, -5, 0] }}
          transition={{ duration: 6, repeat: Infinity, ease: 'easeInOut' }}
          className="p-7 sm:p-10 transition-shadow duration-300"
          style={{
            background: 'rgba(255, 255, 255, 0.25)',
            backdropFilter: 'blur(20px)',
            WebkitBackdropFilter: 'blur(20px)',
            border: '1px solid rgba(255, 255, 255, 0.55)',
            borderRadius: '24px',
            boxShadow:
              '0 24px 60px rgba(0, 0, 0, 0.14), inset 0 1px 0 rgba(255, 255, 255, 0.55)',
          }}
        >
          {/* Header / Original BSS Logo */}
          <div className="text-center mb-7">
            <div className="inline-flex items-center justify-center w-20 h-20 rounded-2xl bg-white/60 border border-white/80 p-2 mb-4 shadow-md shadow-black/5">
              {bssLogo ? (
                <img
                  src={bssLogo}
                  alt="BSS Suraksha Services Logo"
                  className="w-full h-full object-contain"
                />
              ) : (
                <Shield className="w-9 h-9 text-[#FBBF24] stroke-[2.2]" />
              )}
            </div>
            <h1 className="text-2xl sm:text-3xl font-black text-[#222222] tracking-tight drop-shadow-xs">
              Welcome Back
            </h1>
            <p className="text-xs sm:text-sm font-semibold text-[#222222]/85 mt-1.5">
              Sign in to access your BSS Suraksha Services account
            </p>
          </div>

          {/* Registration / Password Reset Success Banner */}
          {registrationSuccess && (
            <div
              role="status"
              className="mb-5 p-3.5 rounded-xl bg-white/70 border border-emerald-500/40 text-[#222222] text-xs sm:text-sm font-semibold flex items-start gap-2.5 shadow-xs"
            >
              <CheckCircle2 className="w-5 h-5 text-emerald-600 shrink-0 mt-0.5" />
              <span>{registrationSuccess}</span>
            </div>
          )}

          {/* Error Banner */}
          {error && (
            <div
              role="alert"
              className="mb-5 p-3.5 rounded-xl bg-white/75 border border-red-500/45 text-red-700 text-xs sm:text-sm font-semibold flex items-start gap-2.5 shadow-xs"
            >
              <AlertCircle className="w-5 h-5 text-red-600 shrink-0 mt-0.5" />
              <span className="leading-snug">{error}</span>
            </div>
          )}

          {/* Login Form */}
          <form onSubmit={handleSubmit} noValidate className="space-y-5">
            {/* Email Field */}
            <div>
              <label
                htmlFor="email"
                className="block text-xs font-extrabold text-[#222222] uppercase tracking-wider mb-1.5"
              >
                Email Address
              </label>
              <div className="relative">
                <div className="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none text-[#222222]/70">
                  <Mail className="w-4 h-4" />
                </div>
                <input
                  id="email"
                  name="email"
                  type="email"
                  autoComplete="email"
                  value={formData.email}
                  onChange={handleChange}
                  placeholder="Enter your registered email"
                  disabled={loading}
                  className={`w-full pl-10 pr-4 py-3 rounded-xl bg-white/45 hover:bg-white/60 focus:bg-white/75 text-[#222222] placeholder:text-[#222222]/55 text-sm font-medium focus:outline-none transition-all duration-200 disabled:opacity-60 disabled:cursor-not-allowed border ${
                    validationErrors.email
                      ? 'border-red-500 focus:border-red-600 focus:ring-2 focus:ring-red-500/25'
                      : 'border-white/70 focus:border-[#FBBF24] focus:ring-2 focus:ring-[#FBBF24]/40'
                  }`}
                />
              </div>
              {validationErrors.email && (
                <p className="mt-1.5 text-xs text-red-700 font-bold bg-white/65 px-2.5 py-1 rounded-lg inline-block">
                  {validationErrors.email}
                </p>
              )}
            </div>

            {/* Password Field */}
            <div>
              <label
                htmlFor="password"
                className="block text-xs font-extrabold text-[#222222] uppercase tracking-wider mb-1.5"
              >
                Password
              </label>
              <div className="relative">
                <div className="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none text-[#222222]/70">
                  <Lock className="w-4 h-4" />
                </div>
                <input
                  id="password"
                  name="password"
                  type={showPassword ? 'text' : 'password'}
                  autoComplete="current-password"
                  value={formData.password}
                  onChange={handleChange}
                  placeholder="Enter your password"
                  disabled={loading}
                  className={`w-full pl-10 pr-11 py-3 rounded-xl bg-white/45 hover:bg-white/60 focus:bg-white/75 text-[#222222] placeholder:text-[#222222]/55 text-sm font-medium focus:outline-none transition-all duration-200 disabled:opacity-60 disabled:cursor-not-allowed border ${
                    validationErrors.password
                      ? 'border-red-500 focus:border-red-600 focus:ring-2 focus:ring-red-500/25'
                      : 'border-white/70 focus:border-[#FBBF24] focus:ring-2 focus:ring-[#FBBF24]/40'
                  }`}
                />
                <button
                  type="button"
                  onClick={() => setShowPassword((prev) => !prev)}
                  className="absolute inset-y-0 right-0 pr-3.5 flex items-center text-[#222222]/75 hover:text-[#222222] focus:outline-none cursor-pointer transition-colors"
                  aria-label={showPassword ? 'Hide password' : 'Show password'}
                >
                  {showPassword ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
                </button>
              </div>
              {validationErrors.password && (
                <p className="mt-1.5 text-xs text-red-700 font-bold bg-white/65 px-2.5 py-1 rounded-lg inline-block">
                  {validationErrors.password}
                </p>
              )}

              {/* Forgot Password Link */}
              <div className="mt-2.5 flex justify-end">
                <Link
                  to="/forgot-password"
                  className="text-xs font-extrabold text-[#222222] hover:text-black px-2.5 py-1 rounded-lg bg-white/35 hover:bg-[#FBBF24]/45 border border-white/50 transition-all duration-200"
                >
                  Forgot Password?
                </Link>
              </div>
            </div>

            {/* Golden Sign In Button with Black Text */}
            <div className="pt-1">
              <motion.button
                type="submit"
                disabled={loading}
                whileHover={{ y: loading ? 0 : -1.5, scale: loading ? 1 : 1.01 }}
                whileTap={{ scale: loading ? 1 : 0.985 }}
                className="w-full py-3.5 px-6 rounded-xl bg-[#FBBF24] hover:bg-[#F59E0B] text-black font-black text-xs sm:text-sm uppercase tracking-wider shadow-lg shadow-amber-500/30 hover:shadow-xl hover:shadow-amber-500/40 border border-amber-300/80 transition-all duration-200 cursor-pointer disabled:opacity-60 disabled:cursor-not-allowed flex items-center justify-center"
              >
                {loading ? (
                  <span className="flex items-center gap-2">
                    <Loader2 className="w-4 h-4 animate-spin text-black" />
                    <span>Signing In...</span>
                  </span>
                ) : (
                  <span>Sign In</span>
                )}
              </motion.button>
            </div>
          </form>

          {/* Footer / Applicant Registration Link */}
          <div className="mt-7 pt-5 border-t border-white/55 text-center space-y-2.5">
            <p className="text-xs font-semibold text-[#222222]">
              New applicant looking to join BSS?{' '}
              <Link
                to="/register"
                className="inline-block font-black text-[#222222] underline decoration-[#FBBF24] decoration-2 underline-offset-4 hover:text-black hover:bg-[#FBBF24]/30 px-1.5 py-0.5 rounded transition-colors ml-1"
              >
                Register Now
              </Link>
            </p>
          </div>
        </motion.div>
      </motion.div>
    </div>
  )
}

export default Login
