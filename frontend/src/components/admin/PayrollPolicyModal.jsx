import React, { useState, useEffect } from 'react'
import { X, ShieldCheck, Loader2, AlertCircle } from 'lucide-react'
import Button from '../common/Button'

export const PayrollPolicyModal = ({ isOpen, policy, onClose, onSaved }) => {
  const [formData, setFormData] = useState({
    policyName: 'BSS Standard Guard Payroll Policy',
    salaryDivisor: 30,
    leavePayFactor: '0.00',
    halfDayPayFactor: '0.50',
    paidHolidayPayFactor: '1.00',
    defaultPaidHolidays: 0,
    overtimeDayMultiplier: '1.00',
    statutoryOtRuleNote: '',
  })
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => {
    if (!policy) return
    setFormData({
      policyName: policy.policyName || 'BSS Standard Guard Payroll Policy',
      salaryDivisor: policy.salaryDivisor ?? 30,
      leavePayFactor: String(policy.leavePayFactor ?? '0.00'),
      halfDayPayFactor: String(policy.halfDayPayFactor ?? '0.50'),
      paidHolidayPayFactor: String(policy.paidHolidayPayFactor ?? '1.00'),
      defaultPaidHolidays: policy.defaultPaidHolidays ?? 0,
      overtimeDayMultiplier: String(policy.overtimeDayMultiplier ?? '1.00'),
      statutoryOtRuleNote: policy.statutoryOtRuleNote || '',
    })
  }, [policy, isOpen])

  if (!isOpen) return null

  const handleSubmit = async (e) => {
    e.preventDefault()
    setSaving(true)
    setError('')
    try {
      await onSaved({
        policyName: formData.policyName.trim() || 'BSS Standard Guard Payroll Policy',
        salaryDivisor: Number(formData.salaryDivisor),
        leavePayFactor: Number(formData.leavePayFactor),
        halfDayPayFactor: Number(formData.halfDayPayFactor),
        paidHolidayPayFactor: Number(formData.paidHolidayPayFactor),
        defaultPaidHolidays: Number(formData.defaultPaidHolidays),
        overtimeDayMultiplier: Number(formData.overtimeDayMultiplier),
        statutoryOtRuleNote: formData.statutoryOtRuleNote.trim() || null,
      })
      onClose()
    } catch (err) {
      setError(err.message || 'Failed to save payroll policy.')
    } finally {
      setSaving(false)
    }
  }

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-950/75 backdrop-blur-xs">
      <div className="bg-white rounded-3xl max-w-xl w-full border border-slate-200 shadow-2xl overflow-hidden max-h-[92vh] flex flex-col">
        <div className="px-6 py-4 bg-[#0a192f] text-white flex items-center justify-between shrink-0">
          <div className="flex items-center gap-2.5">
            <ShieldCheck className="w-5 h-5 text-amber-400" />
            <div>
              <h2 className="text-base font-black">Payroll Policy Configuration</h2>
              <p className="text-[11px] text-slate-300">
                Required before final payroll approval
              </p>
            </div>
          </div>
          <button type="button" onClick={onClose} className="text-slate-300 hover:text-white cursor-pointer">
            <X className="w-5 h-5" />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="p-6 space-y-4 overflow-y-auto text-xs">
          {error && (
            <div className="p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-800 font-semibold flex items-center gap-2">
              <AlertCircle className="w-4 h-4 shrink-0" />
              <span>{error}</span>
            </div>
          )}

          <div>
            <label className="block font-bold uppercase text-slate-700 mb-1">Policy Title</label>
            <input
              type="text"
              value={formData.policyName}
              onChange={(e) => setFormData((p) => ({ ...p, policyName: e.target.value }))}
              className="w-full px-3.5 py-2 rounded-xl bg-slate-50 border border-slate-300 text-sm"
            />
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <label className="block font-bold uppercase text-slate-700 mb-1">
                Monthly Salary Divisor
              </label>
              <input
                type="number"
                min={1}
                max={31}
                required
                value={formData.salaryDivisor}
                onChange={(e) => setFormData((p) => ({ ...p, salaryDivisor: e.target.value }))}
                className="w-full px-3.5 py-2 rounded-xl bg-slate-50 border border-slate-300 text-sm font-semibold"
              />
              <p className="text-[11px] text-slate-500 mt-0.5">Company default: 30 days</p>
            </div>

            <div>
              <label className="block font-bold uppercase text-slate-700 mb-1">
                OT Day Multiplier
              </label>
              <input
                type="number"
                step="0.01"
                min="0"
                max="3"
                required
                value={formData.overtimeDayMultiplier}
                onChange={(e) => setFormData((p) => ({ ...p, overtimeDayMultiplier: e.target.value }))}
                className="w-full px-3.5 py-2 rounded-xl bg-slate-50 border border-slate-300 text-sm font-semibold"
              />
              <p className="text-[11px] text-slate-500 mt-0.5">1.00 = 1 day pay per OT (2.00 = statutory 2x)</p>
            </div>

            <div>
              <label className="block font-bold uppercase text-slate-700 mb-1">
                Leave Pay Factor
              </label>
              <input
                type="number"
                step="0.01"
                min="0"
                max="2"
                required
                value={formData.leavePayFactor}
                onChange={(e) => setFormData((p) => ({ ...p, leavePayFactor: e.target.value }))}
                className="w-full px-3.5 py-2 rounded-xl bg-slate-50 border border-slate-300 text-sm"
              />
              <p className="text-[11px] text-slate-500 mt-0.5">0.00 = unpaid leave, 1.00 = paid leave</p>
            </div>

            <div>
              <label className="block font-bold uppercase text-slate-700 mb-1">
                Half-Day Pay Factor
              </label>
              <input
                type="number"
                step="0.01"
                min="0"
                max="1"
                required
                value={formData.halfDayPayFactor}
                onChange={(e) => setFormData((p) => ({ ...p, halfDayPayFactor: e.target.value }))}
                className="w-full px-3.5 py-2 rounded-xl bg-slate-50 border border-slate-300 text-sm"
              />
              <p className="text-[11px] text-slate-500 mt-0.5">Default 0.50 day pay</p>
            </div>

            <div>
              <label className="block font-bold uppercase text-slate-700 mb-1">
                Paid Holiday Factor
              </label>
              <input
                type="number"
                step="0.01"
                min="0"
                max="2"
                required
                value={formData.paidHolidayPayFactor}
                onChange={(e) => setFormData((p) => ({ ...p, paidHolidayPayFactor: e.target.value }))}
                className="w-full px-3.5 py-2 rounded-xl bg-slate-50 border border-slate-300 text-sm"
              />
            </div>

            <div>
              <label className="block font-bold uppercase text-slate-700 mb-1">
                Default Monthly Paid Holidays
              </label>
              <input
                type="number"
                min={0}
                max={31}
                required
                value={formData.defaultPaidHolidays}
                onChange={(e) => setFormData((p) => ({ ...p, defaultPaidHolidays: e.target.value }))}
                className="w-full px-3.5 py-2 rounded-xl bg-slate-50 border border-slate-300 text-sm"
              />
            </div>
          </div>

          <div>
            <label className="block font-bold uppercase text-slate-700 mb-1">
              Statutory &amp; Company Rule Notes
            </label>
            <textarea
              rows={2}
              value={formData.statutoryOtRuleNote}
              onChange={(e) => setFormData((p) => ({ ...p, statutoryOtRuleNote: e.target.value }))}
              className="w-full px-3.5 py-2 rounded-xl bg-slate-50 border border-slate-300 text-xs"
            />
          </div>

          <div className="pt-3 border-t border-slate-200 flex justify-end gap-2">
            <Button type="button" variant="ghost" size="sm" onClick={onClose}>
              Cancel
            </Button>
            <Button type="submit" variant="primary" size="sm" disabled={saving}>
              {saving && <Loader2 className="w-3.5 h-3.5 animate-spin" />}
              <span>Confirm &amp; Save Policy</span>
            </Button>
          </div>
        </form>
      </div>
    </div>
  )
}

export default PayrollPolicyModal
