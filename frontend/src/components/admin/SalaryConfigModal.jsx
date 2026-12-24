import React, { useState, useEffect, useCallback, useMemo } from 'react'
import {
  X,
  IndianRupee,
  Search,
  History,
  Save,
  Loader2,
  AlertCircle,
  CheckCircle2,
  Calendar,
} from 'lucide-react'
import Button from '../common/Button'
import { adminSalariesApi } from '../../services/api'
import { formatDisplayDate, getTodayIstDateString } from '../../utils/attendance'
import { formatInr } from '../../utils/currency'

export const SalaryConfigModal = ({ isOpen, onClose, onSalaryUpdated }) => {
  const [guards, setGuards] = useState([])
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')
  const [search, setSearch] = useState('')

  const [selectedGuard, setSelectedGuard] = useState(null)
  const [monthlySalary, setMonthlySalary] = useState('')
  const [effectiveFrom, setEffectiveFrom] = useState(getTodayIstDateString())
  const [notes, setNotes] = useState('')
  const [saving, setSaving] = useState(false)

  const [historyGuard, setHistoryGuard] = useState(null)

  const fetchSalaries = useCallback(async () => {
    setLoading(true)
    setError('')
    try {
      const data = await adminSalariesApi.getAllGuardSalaries()
      setGuards(Array.isArray(data) ? data : [])
    } catch (err) {
      setError(err.message || 'Failed to load guard salary configurations.')
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    if (isOpen) {
      fetchSalaries()
      setSelectedGuard(null)
      setHistoryGuard(null)
      setSuccess('')
      setError('')
    }
  }, [isOpen, fetchSalaries])

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase()
    if (!q) return guards
    return guards.filter(
      (g) =>
        g.fullName?.toLowerCase().includes(q) ||
        g.employeeId?.toLowerCase().includes(q) ||
        g.deploymentSite?.toLowerCase().includes(q)
    )
  }, [guards, search])

  if (!isOpen) return null

  const openEditForm = (guard) => {
    setSelectedGuard(guard)
    setHistoryGuard(null)
    setMonthlySalary(guard.currentMonthlySalary ? String(guard.currentMonthlySalary) : '')
    setEffectiveFrom(getTodayIstDateString().slice(0, 8) + '01')
    setNotes('')
    setError('')
  }

  const handleSave = async (e) => {
    e.preventDefault()
    if (!selectedGuard) return
    const num = Number(monthlySalary)
    if (!Number.isFinite(num) || num <= 0) {
      setError('Enter a valid monthly salary greater than ₹0.')
      return
    }
    if (!effectiveFrom) {
      setError('Effective from date is required.')
      return
    }
    setSaving(true)
    setError('')
    setSuccess('')
    try {
      await adminSalariesApi.saveOrUpdateSalary({
        guardId: selectedGuard.guardId,
        monthlySalary: num,
        effectiveFrom,
        notes: notes.trim() || null,
      })
      setSuccess(
        `Saved monthly salary ${formatInr(num)} for ${selectedGuard.fullName} effective ${formatDisplayDate(effectiveFrom)}.`
      )
      setSelectedGuard(null)
      await fetchSalaries()
      if (onSalaryUpdated) onSalaryUpdated()
    } catch (err) {
      setError(err.message || 'Failed to save employee salary.')
    } finally {
      setSaving(false)
    }
  }

  const previewPerDay =
    Number(monthlySalary) > 0 ? Number(monthlySalary) / 30 : 0

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-950/75 backdrop-blur-xs">
      <div className="bg-white rounded-3xl max-w-5xl w-full border border-slate-200 shadow-2xl overflow-hidden max-h-[92vh] flex flex-col">
        <div className="px-6 py-4 bg-[#0a192f] text-white flex items-center justify-between shrink-0">
          <div className="flex items-center gap-2.5">
            <IndianRupee className="w-5 h-5 text-amber-400" />
            <div>
              <h2 className="text-lg font-black">Employee Salary Configuration &amp; History</h2>
              <p className="text-[11px] text-slate-300">
                Assign individual monthly salaries with effective dates. Historical payroll snapshots stay immutable.
              </p>
            </div>
          </div>
          <button type="button" onClick={onClose} className="text-slate-300 hover:text-white cursor-pointer">
            <X className="w-5 h-5" />
          </button>
        </div>

        <div className="p-6 overflow-y-auto space-y-4 text-xs">
          {success && (
            <div className="p-3.5 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 font-semibold flex items-center gap-2">
              <CheckCircle2 className="w-4 h-4 shrink-0" />
              <span>{success}</span>
            </div>
          )}

          {error && (
            <div className="p-3.5 rounded-xl bg-rose-50 border border-rose-200 text-rose-800 font-semibold flex items-center gap-2">
              <AlertCircle className="w-4 h-4 shrink-0" />
              <span>{error}</span>
            </div>
          )}

          {/* Inline Salary Editor */}
          {selectedGuard && (
            <form
              onSubmit={handleSave}
              className="p-4 rounded-2xl bg-amber-50/70 border border-amber-300 space-y-3"
            >
              <div className="flex items-center justify-between">
                <h3 className="font-black text-slate-900 text-sm">
                  Set / Revise Salary — {selectedGuard.fullName} ({selectedGuard.employeeId})
                </h3>
                <button
                  type="button"
                  onClick={() => setSelectedGuard(null)}
                  className="text-slate-500 hover:text-slate-800 font-bold"
                >
                  Close
                </button>
              </div>
              <div className="grid grid-cols-1 sm:grid-cols-4 gap-3">
                <div>
                  <label className="block text-[10px] font-bold uppercase text-slate-600 mb-1">
                    Monthly Salary (INR) *
                  </label>
                  <input
                    type="number"
                    step="0.01"
                    min="1"
                    required
                    value={monthlySalary}
                    onChange={(e) => setMonthlySalary(e.target.value)}
                    placeholder="e.g. 12000"
                    className="w-full px-3 py-2 rounded-xl bg-white border border-amber-300 text-sm font-bold"
                  />
                  {previewPerDay > 0 && (
                    <p className="text-[10px] text-amber-900 font-semibold mt-1">
                      Per-day rate (÷30): {formatInr(previewPerDay)}
                    </p>
                  )}
                </div>

                <div>
                  <label className="block text-[10px] font-bold uppercase text-slate-600 mb-1">
                    Effective From Date *
                  </label>
                  <input
                    type="date"
                    required
                    value={effectiveFrom}
                    onChange={(e) => setEffectiveFrom(e.target.value)}
                    className="w-full px-3 py-2 rounded-xl bg-white border border-amber-300 text-sm font-semibold"
                  />
                </div>

                <div className="sm:col-span-2">
                  <label className="block text-[10px] font-bold uppercase text-slate-600 mb-1">
                    Revision Notes (Optional)
                  </label>
                  <input
                    type="text"
                    value={notes}
                    onChange={(e) => setNotes(e.target.value)}
                    placeholder="e.g. Initial salary setup / Annual increment"
                    maxLength={500}
                    className="w-full px-3 py-2 rounded-xl bg-white border border-amber-300 text-sm"
                  />
                </div>
              </div>
              <div className="flex justify-end gap-2">
                <Button type="button" variant="ghost" size="sm" onClick={() => setSelectedGuard(null)}>
                  Cancel
                </Button>
                <Button type="submit" variant="primary" size="sm" disabled={saving}>
                  {saving ? <Loader2 className="w-3.5 h-3.5 animate-spin" /> : <Save className="w-3.5 h-3.5" />}
                  <span>Save Salary Record</span>
                </Button>
              </div>
            </form>
          )}

          {/* Salary History Drawer */}
          {historyGuard && (
            <div className="p-4 rounded-2xl bg-slate-50 border border-slate-300 space-y-2">
              <div className="flex items-center justify-between">
                <h3 className="font-black text-slate-900">
                  Salary Revision History — {historyGuard.fullName} ({historyGuard.employeeId})
                </h3>
                <button
                  type="button"
                  onClick={() => setHistoryGuard(null)}
                  className="text-slate-600 hover:text-slate-900 font-bold"
                >
                  Close History
                </button>
              </div>
              {!historyGuard.history?.length ? (
                <p className="text-slate-500">No salary revisions recorded yet.</p>
              ) : (
                <div className="overflow-x-auto">
                  <table className="w-full text-left border-collapse">
                    <thead>
                      <tr className="text-[10px] font-black uppercase text-slate-500 border-b border-slate-200">
                        <th className="py-2 pr-4">Monthly Salary</th>
                        <th className="py-2 pr-4">Per Day</th>
                        <th className="py-2 pr-4">Effective From</th>
                        <th className="py-2 pr-4">Effective To</th>
                        <th className="py-2 pr-4">Updated By</th>
                        <th className="py-2">Notes</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-200">
                      {historyGuard.history.map((h) => (
                        <tr key={h.id}>
                          <td className="py-2 pr-4 font-black text-slate-900">{formatInr(h.monthlySalary)}</td>
                          <td className="py-2 pr-4 text-slate-700">{formatInr(h.perDaySalary)}</td>
                          <td className="py-2 pr-4">{formatDisplayDate(h.effectiveFrom)}</td>
                          <td className="py-2 pr-4">
                            {h.effectiveTo ? (
                              formatDisplayDate(h.effectiveTo)
                            ) : (
                              <span className="px-2 py-0.5 rounded-full bg-emerald-50 text-emerald-800 border border-emerald-200 text-[10px] font-bold">
                                Current
                              </span>
                            )}
                          </td>
                          <td className="py-2 pr-4 text-slate-600">{h.createdByAdminName || 'Admin'}</td>
                          <td className="py-2 text-slate-600">{h.notes || '—'}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </div>
          )}

          {/* Search */}
          <div className="relative">
            <Search className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
            <input
              type="text"
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              placeholder="Search security guard by name, employee ID, or site..."
              className="w-full pl-9 pr-3 py-2 rounded-xl bg-slate-50 border border-slate-200 text-xs sm:text-sm"
            />
          </div>

          {/* Guards Table */}
          {loading ? (
            <div className="py-12 flex justify-center">
              <Loader2 className="w-6 h-6 text-amber-500 animate-spin" />
            </div>
          ) : (
            <div className="border border-slate-200 rounded-2xl overflow-hidden">
              <table className="w-full text-left border-collapse">
                <thead>
                  <tr className="bg-slate-50 border-b border-slate-200 text-[10px] font-black uppercase text-slate-500">
                    <th className="py-3 px-4">Employee</th>
                    <th className="py-3 px-4">Site &amp; Supervisor</th>
                    <th className="py-3 px-4 text-right">Current Salary</th>
                    <th className="py-3 px-4 text-right">Per Day</th>
                    <th className="py-3 px-4">Effective From</th>
                    <th className="py-3 px-4 text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {filtered.map((g) => (
                    <tr key={g.guardId} className="hover:bg-slate-50/70">
                      <td className="py-3 px-4">
                        <p className="font-bold text-slate-900">{g.fullName}</p>
                        <p className="font-mono text-[11px] text-slate-500">{g.employeeId}</p>
                      </td>
                      <td className="py-3 px-4 text-slate-700">
                        <p className="font-medium">{g.deploymentSite}</p>
                        <p className="text-[11px] text-slate-500">{g.supervisorName || 'Unassigned'}</p>
                      </td>
                      <td className="py-3 px-4 text-right font-black text-slate-900">
                        {g.currentMonthlySalary ? (
                          formatInr(g.currentMonthlySalary)
                        ) : (
                          <span className="text-rose-600 font-bold text-[11px]">Not Set</span>
                        )}
                      </td>
                      <td className="py-3 px-4 text-right text-slate-700">
                        {g.perDaySalary ? formatInr(g.perDaySalary) : '—'}
                      </td>
                      <td className="py-3 px-4 text-slate-600">
                        {g.effectiveFrom ? (
                          <span className="inline-flex items-center gap-1">
                            <Calendar className="w-3 h-3 text-slate-400" />
                            {formatDisplayDate(g.effectiveFrom)}
                          </span>
                        ) : (
                          '—'
                        )}
                      </td>
                      <td className="py-3 px-4 text-right whitespace-nowrap">
                        <div className="inline-flex items-center gap-1.5">
                          <button
                            type="button"
                            onClick={() => openEditForm(g)}
                            className="px-2.5 py-1.5 rounded-lg bg-[#0a192f] text-amber-400 font-bold hover:bg-slate-800 cursor-pointer"
                          >
                            {g.currentMonthlySalary ? 'Revise' : 'Set Salary'}
                          </button>
                          <button
                            type="button"
                            onClick={() => {
                              setSelectedGuard(null)
                              setHistoryGuard(g)
                            }}
                            className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg border border-slate-200 text-slate-700 hover:bg-slate-50 font-bold cursor-pointer"
                          >
                            <History className="w-3 h-3" />
                            <span>History ({g.historyCount || 0})</span>
                          </button>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      </div>
    </div>
  )
}

export default SalaryConfigModal
