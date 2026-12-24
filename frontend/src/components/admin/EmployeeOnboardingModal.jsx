import React, { useEffect, useState } from 'react'
import { ShieldCheck, Loader2, AlertCircle, X, UserCheck } from 'lucide-react'
import Button from '../common/Button'
import SecurePhoto from '../common/SecureMedia'
import { adminGuardsApi, adminSupervisorsApi } from '../../services/api'
import { getTodayIstDateString } from '../../utils/attendance'

export const EmployeeOnboardingModal = ({ applicationId, isOpen, onClose, onSuccess }) => {
  const [loading, setLoading] = useState(true)
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState('')
  const [prefill, setPrefill] = useState(null)
  const [supervisors, setSupervisors] = useState([])

  const [formData, setFormData] = useState({
    employeeId: '',
    joiningDate: getTodayIstDateString(),
    designation: 'Security Guard',
    deploymentSite: '',
    supervisorId: '',
    active: true,
  })

  useEffect(() => {
    if (!isOpen || !applicationId) return

    let cancelled = false
    const load = async () => {
      setLoading(true)
      setError('')
      try {
        const [prefillData, supData] = await Promise.all([
          adminGuardsApi.getOnboardingPrefill(applicationId),
          adminSupervisorsApi.getAllSupervisors({ enabled: true }),
        ])
        if (cancelled) return
        setPrefill(prefillData)
        setSupervisors(Array.isArray(supData) ? supData : [])
        setFormData({
          employeeId: prefillData.suggestedEmployeeId || '',
          joiningDate: prefillData.suggestedJoiningDate || getTodayIstDateString(),
          designation: prefillData.suggestedDesignation || 'Security Guard',
          deploymentSite: '',
          supervisorId: '',
          active: true,
        })
      } catch (err) {
        if (!cancelled) {
          setError(err.message || 'Unable to load candidate onboarding details.')
        }
      } finally {
        if (!cancelled) setLoading(false)
      }
    }
    load()

    return () => {
      cancelled = true
    }
  }, [isOpen, applicationId])

  if (!isOpen) return null

  const handleSubmit = async (e) => {
    e.preventDefault()
    if (!formData.deploymentSite.trim()) {
      setError('Deployment site is required.')
      return
    }
    if (!formData.designation.trim()) {
      setError('Designation is required.')
      return
    }
    if (!formData.joiningDate) {
      setError('Joining date is required.')
      return
    }

    setSubmitting(true)
    setError('')
    try {
      const createdGuard = await adminGuardsApi.createEmployeeFromApplication(applicationId, {
        employeeId: formData.employeeId.trim() || null,
        joiningDate: formData.joiningDate,
        designation: formData.designation.trim(),
        deploymentSite: formData.deploymentSite.trim(),
        supervisorId: formData.supervisorId ? Number(formData.supervisorId) : null,
        active: formData.active,
      })
      if (onSuccess) onSuccess(createdGuard)
      onClose()
    } catch (err) {
      setError(err.message || 'Failed to create security guard employee.')
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-950/70 backdrop-blur-xs">
      <div className="bg-white rounded-3xl max-w-xl w-full border border-slate-200 shadow-2xl overflow-hidden max-h-[92vh] flex flex-col">
        <div className="px-6 py-5 bg-[#0a192f] text-white flex items-center justify-between shrink-0">
          <div className="flex items-center gap-2.5">
            <ShieldCheck className="w-5 h-5 text-amber-400" />
            <div>
              <h2 className="text-lg font-black">Create Security Guard Employee</h2>
              <p className="text-[11px] text-amber-300">Application #APP-{applicationId} • Verified Candidate</p>
            </div>
          </div>
          <button type="button" onClick={onClose} className="text-slate-400 hover:text-white p-1">
            <X className="w-5 h-5" />
          </button>
        </div>

        <div className="p-6 overflow-y-auto space-y-5">
          {loading ? (
            <div className="py-12 flex flex-col items-center gap-3">
              <Loader2 className="w-7 h-7 text-amber-500 animate-spin" />
              <p className="text-xs font-bold text-slate-500 uppercase">Preparing Onboarding Profile...</p>
            </div>
          ) : error && !prefill ? (
            <div className="p-4 rounded-2xl bg-rose-50 border border-rose-200 text-rose-800 text-xs font-semibold flex items-center gap-2">
              <AlertCircle className="w-4 h-4 text-rose-600 shrink-0" />
              <span>{error}</span>
            </div>
          ) : prefill ? (
            <>
              {/* Auto-populated Candidate Summary */}
              <div className="p-4 rounded-2xl bg-slate-50 border border-slate-200 flex items-start gap-4">
                <SecurePhoto
                  apiPath={prefill.photoUrl}
                  alt={prefill.fullName}
                  className="w-16 h-20 rounded-xl object-cover border border-slate-300 shrink-0"
                  fallbackClassName="w-16 h-20 rounded-xl bg-white border border-slate-200 flex items-center justify-center text-slate-400 shrink-0"
                />
                <div className="text-xs space-y-1 flex-1 min-w-0">
                  <p className="text-sm font-black text-slate-900">{prefill.fullName}</p>
                  <p className="text-slate-600">Mobile: <strong className="text-slate-800">{prefill.phone}</strong></p>
                  {prefill.height && (
                    <p className="text-slate-600">Height: <strong className="text-slate-800">{prefill.height}</strong></p>
                  )}
                  {prefill.address && (
                    <p className="text-slate-500 leading-snug">{prefill.address}</p>
                  )}
                </div>
              </div>

              {error && (
                <div className="p-3.5 rounded-xl bg-rose-50 border border-rose-200 text-rose-800 text-xs font-semibold flex items-center gap-2">
                  <AlertCircle className="w-4 h-4 text-rose-600 shrink-0" />
                  <span>{error}</span>
                </div>
              )}

              <form onSubmit={handleSubmit} className="space-y-4">
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                  <div>
                    <label className="block text-xs font-bold text-slate-700 uppercase mb-1">
                      Employee ID *
                    </label>
                    <input
                      type="text"
                      value={formData.employeeId}
                      onChange={(e) => setFormData((p) => ({ ...p, employeeId: e.target.value }))}
                      required
                      className="w-full px-3.5 py-2.5 rounded-xl bg-slate-50 border border-slate-300 text-sm font-mono font-bold focus:border-amber-500 focus:outline-none"
                    />
                  </div>
                  <div>
                    <label className="block text-xs font-bold text-slate-700 uppercase mb-1">
                      Joining Date *
                    </label>
                    <input
                      type="date"
                      value={formData.joiningDate}
                      onChange={(e) => setFormData((p) => ({ ...p, joiningDate: e.target.value }))}
                      required
                      className="w-full px-3.5 py-2.5 rounded-xl bg-slate-50 border border-slate-300 text-sm focus:border-amber-500 focus:outline-none"
                    />
                  </div>
                </div>

                <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                  <div>
                    <label className="block text-xs font-bold text-slate-700 uppercase mb-1">
                      Designation *
                    </label>
                    <input
                      type="text"
                      value={formData.designation}
                      onChange={(e) => setFormData((p) => ({ ...p, designation: e.target.value }))}
                      placeholder="e.g. Security Guard"
                      required
                      className="w-full px-3.5 py-2.5 rounded-xl bg-slate-50 border border-slate-300 text-sm focus:border-amber-500 focus:outline-none"
                    />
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
                      required
                      className="w-full px-3.5 py-2.5 rounded-xl bg-slate-50 border border-slate-300 text-sm focus:border-amber-500 focus:outline-none"
                    />
                  </div>
                </div>

                <div>
                  <label className="block text-xs font-bold text-slate-700 uppercase mb-1">
                    Assign Supervisor
                  </label>
                  <select
                    value={formData.supervisorId}
                    onChange={(e) => setFormData((p) => ({ ...p, supervisorId: e.target.value }))}
                    className="w-full px-3.5 py-2.5 rounded-xl bg-slate-50 border border-slate-300 text-sm focus:border-amber-500 focus:outline-none"
                  >
                    <option value="">-- Assign Later --</option>
                    {supervisors.map((sup) => (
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
                  <span>Active guard status (eligible for attendance from joining date)</span>
                </label>

                <div className="p-3 rounded-xl bg-amber-50/70 border border-amber-200 text-[11px] text-amber-900">
                  Security guards are managed under Attendance & Guard Roster without creating separate portal login accounts.
                </div>

                <div className="pt-3 border-t border-slate-200 flex justify-end gap-3">
                  <Button type="button" variant="ghost" size="sm" onClick={onClose}>
                    Cancel
                  </Button>
                  <Button type="submit" variant="primary" size="sm" disabled={submitting}>
                    {submitting ? <Loader2 className="w-4 h-4 animate-spin" /> : <UserCheck className="w-4 h-4" />}
                    <span>{submitting ? 'Creating Employee...' : 'Create Employee'}</span>
                  </Button>
                </div>
              </form>
            </>
          ) : null}
        </div>
      </div>
    </div>
  )
}

export default EmployeeOnboardingModal
