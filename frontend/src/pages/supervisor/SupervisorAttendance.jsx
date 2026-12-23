import React, { useState, useEffect, useCallback, useMemo } from 'react'
import {
  CalendarCheck,
  Search,
  Lock,
  CheckCircle2,
  AlertCircle,
  Loader2,
  RefreshCw,
  MapPin,
  Save,
  X,
  Clock,
} from 'lucide-react'
import Button from '../../components/common/Button'
import { supervisorApi } from '../../services/api'
import {
  ATTENDANCE_STATUS_CONFIG,
  ATTENDANCE_STATUS_OPTIONS,
  formatDisplayDate,
  formatIstDateTime,
  getTodayIstDateString,
} from '../../utils/attendance'

export const SupervisorAttendance = () => {
  const istTodayFallback = getTodayIstDateString()
  const [selectedDate, setSelectedDate] = useState(istTodayFallback)
  const [report, setReport] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [successMessage, setSuccessMessage] = useState('')

  // Filters
  const [searchQuery, setSearchQuery] = useState('')
  const [siteFilter, setSiteFilter] = useState('')
  const [statusFilter, setStatusFilter] = useState('ALL')

  // Draft values keyed by guardId: { [guardId]: { status, overtime, remarks } }
  const [drafts, setDrafts] = useState({})
  const [savingGuardId, setSavingGuardId] = useState(null)

  const fetchDailyAttendance = useCallback(async () => {
    setLoading(true)
    setError('')
    try {
      const data = await supervisorApi.getDailyAttendance({
        date: selectedDate,
        search: searchQuery.trim() || undefined,
        site: siteFilter || undefined,
        status: statusFilter !== 'ALL' ? statusFilter : undefined,
      })
      setReport(data)

      const initialDrafts = {}
      ;(data?.records || []).forEach((rec) => {
        const st = rec.status || 'PRESENT'
        initialDrafts[rec.guardId] = {
          status: st,
          overtime: st === 'PRESENT' && Number(rec.overtimeCount || 0) === 1,
          remarks: rec.remarks || '',
        }
      })
      setDrafts(initialDrafts)
    } catch (err) {
      setError(err.message || 'Failed to load daily attendance roster.')
    } finally {
      setLoading(false)
    }
  }, [selectedDate, searchQuery, siteFilter, statusFilter])

  useEffect(() => {
    fetchDailyAttendance()
  }, [fetchDailyAttendance])

  useEffect(() => {
    if (!successMessage) return
    const t = setTimeout(() => setSuccessMessage(''), 4000)
    return () => clearTimeout(t)
  }, [successMessage])

  const uniqueSites = useMemo(() => {
    const set = new Set()
    ;(report?.records || []).forEach((r) => {
      if (r.deploymentSite) set.add(r.deploymentSite)
    })
    return Array.from(set).sort((a, b) => a.localeCompare(b))
  }, [report])

  const istToday = report?.istToday || istTodayFallback
  const isLocked = report ? Boolean(report.locked) : selectedDate !== istToday

  const updateDraftStatus = (guardId, nextStatus) => {
    if (isLocked) return
    setDrafts((prev) => {
      const curr = prev[guardId] || { status: 'PRESENT', overtime: false, remarks: '' }
      return {
        ...prev,
        [guardId]: {
          ...curr,
          status: nextStatus,
          // Enforce rule: OT allowed only when PRESENT; automatically reset for ABSENT, LEAVE, HALF_DAY
          overtime: nextStatus === 'PRESENT' ? curr.overtime : false,
        },
      }
    })
  }

  const updateDraftField = (guardId, field, value) => {
    if (isLocked) return
    setDrafts((prev) => {
      const curr = prev[guardId] || { status: 'PRESENT', overtime: false, remarks: '' }
      if (field === 'overtime' && curr.status !== 'PRESENT') {
        return prev
      }
      return {
        ...prev,
        [guardId]: {
          ...curr,
          [field]: value,
        },
      }
    })
  }

  const handleSaveRow = async (record) => {
    if (isLocked) return

    const draft = drafts[record.guardId] || {
      status: record.status || 'PRESENT',
      overtime: Number(record.overtimeCount || 0) === 1,
      remarks: record.remarks || '',
    }

    const overtimeCount = draft.status === 'PRESENT' && draft.overtime ? 1 : 0

    setSavingGuardId(record.guardId)
    setError('')
    setSuccessMessage('')
    try {
      if (record.attendanceId) {
        await supervisorApi.updateAttendance(record.attendanceId, {
          attendanceDate: selectedDate,
          status: draft.status,
          overtimeCount,
          remarks: draft.remarks,
        })
        setSuccessMessage(
          `Updated today's attendance${overtimeCount === 1 ? ' + Full OT (1)' : ''} for ${record.fullName} (${record.employeeId}).`
        )
      } else {
        await supervisorApi.markAttendance({
          guardId: record.guardId,
          attendanceDate: selectedDate,
          status: draft.status,
          overtimeCount,
          remarks: draft.remarks,
        })
        setSuccessMessage(
          `Saved attendance${overtimeCount === 1 ? ' + Full OT (1)' : ''} for ${record.fullName} (${record.employeeId}).`
        )
      }
      await fetchDailyAttendance()
    } catch (err) {
      setError(err.message || `Failed to save attendance for ${record.fullName}.`)
    } finally {
      setSavingGuardId(null)
    }
  }

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 pb-4 border-b border-slate-200">
        <div>
          <h1 className="text-2xl font-black text-slate-900 tracking-tight">
            Daily Attendance &amp; Overtime (OT) Management
          </h1>
          <p className="text-xs sm:text-sm text-slate-500 mt-1">
            Mark daily duty attendance and Full Overtime (0 = No OT, 1 = Full OT for Present guards only) in Asia/Kolkata IST.
          </p>
        </div>
        <div className="flex items-center gap-2">
          <Button
            variant="outline"
            size="sm"
            onClick={() => setSelectedDate(istToday)}
            disabled={selectedDate === istToday}
          >
            <Clock className="w-3.5 h-3.5" />
            <span>Jump to Today (IST)</span>
          </Button>
          <Button variant="outline" size="sm" onClick={fetchDailyAttendance} disabled={loading}>
            <RefreshCw className={`w-3.5 h-3.5 ${loading ? 'animate-spin' : ''}`} />
            <span>Refresh</span>
          </Button>
        </div>
      </div>

      {/* Lock Notice */}
      <div
        className={`p-4 rounded-2xl border flex flex-col sm:flex-row sm:items-center justify-between gap-2 text-xs ${
          isLocked
            ? 'bg-slate-100 border-slate-300 text-slate-800'
            : 'bg-amber-50 border-amber-200 text-amber-950'
        }`}
      >
        <div className="flex items-center gap-2 font-bold">
          {isLocked ? (
            <>
              <Lock className="w-4 h-4 text-slate-600 shrink-0" />
              <span>
                Attendance and OT for {formatDisplayDate(selectedDate)} are LOCKED. Previous dates lock automatically after midnight IST.
              </span>
            </>
          ) : (
            <>
              <CalendarCheck className="w-4 h-4 text-amber-600 shrink-0" />
              <span>
                Editing enabled for today ({formatDisplayDate(selectedDate)} IST). Both attendance and OT lock automatically at midnight IST.
              </span>
            </>
          )}
        </div>
        {isLocked && (
          <span className="inline-flex items-center gap-1 px-2.5 py-1 rounded-full bg-white border border-slate-300 text-[11px] font-black uppercase tracking-wider text-slate-700 shrink-0">
            <Lock className="w-3 h-3" />
            Locked
          </span>
        )}
      </div>

      {/* Notifications */}
      {successMessage && (
        <div className="p-4 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs font-semibold flex items-center justify-between">
          <div className="flex items-center gap-2">
            <CheckCircle2 className="w-4 h-4 text-emerald-600 shrink-0" />
            <span>{successMessage}</span>
          </div>
          <button type="button" onClick={() => setSuccessMessage('')}>
            <X className="w-4 h-4" />
          </button>
        </div>
      )}

      {error && (
        <div className="p-4 rounded-xl bg-rose-50 border border-rose-200 text-rose-800 text-xs font-semibold flex items-center justify-between">
          <div className="flex items-center gap-2">
            <AlertCircle className="w-4 h-4 text-rose-600 shrink-0" />
            <span>{error}</span>
          </div>
          <button type="button" onClick={() => setError('')}>
            <X className="w-4 h-4" />
          </button>
        </div>
      )}

      {/* Date & Filters */}
      <div className="bg-white rounded-2xl border border-slate-200 p-4 shadow-sm space-y-3">
        <div className="grid grid-cols-1 md:grid-cols-3 gap-3">
          <div>
            <label className="block text-[10px] font-bold uppercase text-slate-500 mb-1">
              Attendance Date (IST)
            </label>
            <input
              type="date"
              value={selectedDate}
              max={istToday}
              onChange={(e) => {
                if (e.target.value) setSelectedDate(e.target.value)
              }}
              className="w-full px-3.5 py-2 rounded-xl bg-slate-50 border border-slate-200 text-xs sm:text-sm font-semibold focus:border-amber-500 focus:outline-none"
            />
          </div>

          <div>
            <label className="block text-[10px] font-bold uppercase text-slate-500 mb-1">
              Deployment Site
            </label>
            <select
              value={siteFilter}
              onChange={(e) => setSiteFilter(e.target.value)}
              className="w-full px-3.5 py-2 rounded-xl bg-slate-50 border border-slate-200 text-xs sm:text-sm font-medium focus:border-amber-500 focus:outline-none"
            >
              <option value="">All Sites</option>
              {uniqueSites.map((s) => (
                <option key={s} value={s}>
                  {s}
                </option>
              ))}
            </select>
          </div>

          <div>
            <label className="block text-[10px] font-bold uppercase text-slate-500 mb-1">
              Search Guard
            </label>
            <div className="relative">
              <Search className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
              <input
                type="text"
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                placeholder="Search name, ID, site..."
                className="w-full pl-9 pr-3 py-2 rounded-xl bg-slate-50 border border-slate-200 text-xs sm:text-sm focus:border-amber-500 focus:outline-none"
              />
            </div>
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-2 pt-1">
          {['ALL', 'PENDING', 'PRESENT', 'ABSENT', 'LEAVE', 'HALF_DAY'].map((st) => (
            <button
              key={st}
              type="button"
              onClick={() => setStatusFilter(st)}
              className={`px-3 py-1 rounded-lg text-[11px] font-bold transition-colors cursor-pointer ${
                statusFilter === st
                  ? 'bg-[#0a192f] text-amber-400'
                  : 'bg-slate-100 text-slate-600 hover:bg-slate-200'
              }`}
            >
              {st === 'ALL' ? 'All Guards' : ATTENDANCE_STATUS_CONFIG[st]?.label || st}
            </button>
          ))}
        </div>
      </div>

      {/* Summary Bar (Strictly Attendance & OT Counts Only — No Salary Data) */}
      {report?.summary && (
        <div className="grid grid-cols-2 sm:grid-cols-4 lg:grid-cols-7 gap-3">
          {[
            { label: 'Total Assigned', val: report.summary.totalGuards, cls: 'text-slate-900' },
            { label: 'Present', val: report.summary.presentCount, cls: 'text-emerald-600' },
            { label: 'Full OT Marked', val: report.summary.totalOvertimeCount || 0, cls: 'text-amber-600' },
            { label: 'Absent', val: report.summary.absentCount, cls: 'text-rose-600' },
            { label: 'On Leave', val: report.summary.leaveCount, cls: 'text-blue-600' },
            { label: 'Half Day', val: report.summary.halfDayCount, cls: 'text-amber-700' },
            { label: 'Pending', val: report.summary.pendingCount, cls: 'text-slate-500' },
          ].map((c) => (
            <div key={c.label} className="bg-white rounded-2xl p-3.5 border border-slate-200 shadow-xs">
              <p className="text-[10px] font-bold uppercase tracking-wider text-slate-500">{c.label}</p>
              <p className={`text-xl font-black mt-0.5 ${c.cls}`}>{c.val}</p>
            </div>
          ))}
        </div>
      )}

      {/* Attendance & OT Marking Table */}
      {loading ? (
        <div className="py-16 flex flex-col items-center justify-center gap-3 bg-white rounded-3xl border border-slate-200">
          <Loader2 className="w-8 h-8 text-amber-500 animate-spin" />
          <p className="text-xs font-bold uppercase tracking-wider text-slate-500">
            Loading Attendance Sheet...
          </p>
        </div>
      ) : !report?.records?.length ? (
        <div className="py-16 text-center bg-white rounded-3xl border border-slate-200 text-xs text-slate-500">
          No assigned security guards match the selected date and filters.
        </div>
      ) : (
        <div className="bg-white rounded-3xl border border-slate-200 shadow-sm overflow-hidden">
          {/* Desktop Table View */}
          <div className="hidden lg:block overflow-x-auto">
            <table className="w-full text-left border-collapse">
              <thead>
                <tr className="bg-[#0a192f] text-white text-[11px] font-black uppercase tracking-wider">
                  <th className="py-3.5 px-4">Employee ID</th>
                  <th className="py-3.5 px-4">Guard Name</th>
                  <th className="py-3.5 px-4">Deployment Site</th>
                  <th className="py-3.5 px-4">Attendance Status</th>
                  <th className="py-3.5 px-4 text-center">OT Checkbox</th>
                  <th className="py-3.5 px-4">Remarks</th>
                  <th className="py-3.5 px-4 text-right">Save Action</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-200 text-xs">
                {report.records.map((rec) => {
                  const draft = drafts[rec.guardId] || {
                    status: rec.status || 'PRESENT',
                    overtime: Number(rec.overtimeCount || 0) === 1,
                    remarks: rec.remarks || '',
                  }
                  const currentBadgeKey = rec.pending ? 'PENDING' : rec.status
                  const badgeCfg = ATTENDANCE_STATUS_CONFIG[currentBadgeKey] || ATTENDANCE_STATUS_CONFIG.PENDING
                  const rowSaving = savingGuardId === rec.guardId
                  const otAllowed = !isLocked && draft.status === 'PRESENT'

                  return (
                    <tr key={rec.guardId} className="hover:bg-slate-50/70 align-top">
                      <td className="py-4 px-4 whitespace-nowrap">
                        <span className="font-mono text-xs font-bold px-2.5 py-1 rounded bg-slate-100 text-slate-800 border border-slate-200">
                          {rec.employeeId}
                        </span>
                      </td>

                      <td className="py-4 px-4">
                        <p className="font-black text-slate-900 text-sm">{rec.fullName}</p>
                        <div className="flex flex-wrap items-center gap-1.5 mt-1">
                          <span className={`inline-flex px-2 py-0.5 rounded-full text-[10px] font-bold border ${badgeCfg.badgeClass}`}>
                            {badgeCfg.label}
                          </span>
                          {rec.updatedAt && (
                            <span className="text-[10px] text-slate-400">
                              {formatIstDateTime(rec.updatedAt)}
                            </span>
                          )}
                        </div>
                      </td>

                      <td className="py-4 px-4 text-slate-700 font-medium max-w-[180px]">
                        <span className="inline-flex items-start gap-1.5">
                          <MapPin className="w-3.5 h-3.5 text-amber-600 shrink-0 mt-0.5" />
                          <span>{rec.deploymentSite}</span>
                        </span>
                      </td>

                      <td className="py-4 px-4">
                        <div className="grid grid-cols-2 gap-1.5 min-w-[190px]">
                          {ATTENDANCE_STATUS_OPTIONS.map((stOption) => {
                            const optCfg = ATTENDANCE_STATUS_CONFIG[stOption]
                            const selected =
                              (!rec.pending || !isLocked) && draft.status === stOption && !(isLocked && rec.pending)
                            return (
                              <button
                                key={stOption}
                                type="button"
                                disabled={isLocked || rowSaving}
                                onClick={() => updateDraftStatus(rec.guardId, stOption)}
                                className={`px-2.5 py-1.5 rounded-lg text-[11px] font-bold border transition-all ${
                                  isLocked
                                    ? selected
                                      ? `${optCfg.badgeClass} opacity-80 cursor-not-allowed`
                                      : 'bg-slate-50 border-slate-200 text-slate-400 cursor-not-allowed'
                                    : selected
                                      ? 'bg-[#0a192f] text-amber-400 border-[#0a192f] shadow-xs cursor-pointer'
                                      : 'bg-slate-50 border-slate-200 text-slate-700 hover:border-amber-400 hover:bg-amber-50/40 cursor-pointer'
                                }`}
                              >
                                {optCfg.label}
                              </button>
                            )
                          })}
                        </div>
                      </td>

                      <td className="py-4 px-4 text-center">
                        <label
                          className={`inline-flex flex-col items-center gap-1 select-none ${
                            otAllowed ? 'cursor-pointer' : 'cursor-not-allowed opacity-60'
                          }`}
                          title={
                            isLocked
                              ? 'Locked after midnight IST'
                              : draft.status !== 'PRESENT'
                                ? 'OT allowed only when attendance is PRESENT'
                                : 'Toggle Full OT (1)'
                          }
                        >
                          <input
                            type="checkbox"
                            disabled={!otAllowed || rowSaving}
                            checked={draft.status === 'PRESENT' && Boolean(draft.overtime)}
                            onChange={(e) => updateDraftField(rec.guardId, 'overtime', e.target.checked)}
                            className="w-4 h-4 rounded border-slate-300 text-amber-600 focus:ring-amber-500 disabled:cursor-not-allowed"
                          />
                          <span
                            className={`text-[10px] font-black uppercase ${
                              draft.status === 'PRESENT' && draft.overtime
                                ? 'text-amber-700'
                                : 'text-slate-400'
                            }`}
                          >
                            {draft.status === 'PRESENT' && draft.overtime ? 'Full OT (1)' : 'No OT (0)'}
                          </span>
                        </label>
                      </td>

                      <td className="py-4 px-4 min-w-[180px]">
                        <input
                          type="text"
                          disabled={isLocked || rowSaving}
                          value={draft.remarks}
                          onChange={(e) => updateDraftField(rec.guardId, 'remarks', e.target.value)}
                          placeholder={isLocked ? 'Remarks locked' : 'Optional shift remarks...'}
                          maxLength={500}
                          className="w-full px-3 py-2 rounded-xl bg-slate-50 border border-slate-200 text-xs text-slate-800 focus:border-amber-500 focus:outline-none disabled:bg-slate-100 disabled:text-slate-400 disabled:cursor-not-allowed"
                        />
                      </td>

                      <td className="py-4 px-4 text-right whitespace-nowrap">
                        {isLocked ? (
                          <span className="inline-flex items-center justify-center gap-1.5 px-3 py-2 rounded-xl bg-slate-100 border border-slate-300 text-slate-600 text-xs font-bold">
                            <Lock className="w-3.5 h-3.5" />
                            <span>Locked</span>
                          </span>
                        ) : (
                          <Button
                            type="button"
                            variant={rec.attendanceId ? 'secondary' : 'primary'}
                            size="sm"
                            disabled={rowSaving}
                            onClick={() => handleSaveRow(rec)}
                            className="justify-center"
                          >
                            {rowSaving ? (
                              <Loader2 className="w-3.5 h-3.5 animate-spin" />
                            ) : (
                              <Save className="w-3.5 h-3.5" />
                            )}
                            <span>{rec.attendanceId ? 'Update' : 'Save'}</span>
                          </Button>
                        )}
                      </td>
                    </tr>
                  )
                })}
              </tbody>
            </table>
          </div>

          {/* Mobile / Tablet Responsive Cards */}
          <div className="lg:hidden divide-y divide-slate-200">
            {report.records.map((rec) => {
              const draft = drafts[rec.guardId] || {
                status: rec.status || 'PRESENT',
                overtime: Number(rec.overtimeCount || 0) === 1,
                remarks: rec.remarks || '',
              }
              const currentBadgeKey = rec.pending ? 'PENDING' : rec.status
              const badgeCfg = ATTENDANCE_STATUS_CONFIG[currentBadgeKey] || ATTENDANCE_STATUS_CONFIG.PENDING
              const rowSaving = savingGuardId === rec.guardId
              const otAllowed = !isLocked && draft.status === 'PRESENT'

              return (
                <div key={rec.guardId} className="p-4 space-y-3 text-xs">
                  <div className="flex items-start justify-between gap-2">
                    <div>
                      <h3 className="font-black text-slate-900 text-sm">{rec.fullName}</h3>
                      <p className="font-mono text-[11px] font-bold text-slate-600">{rec.employeeId}</p>
                      <p className="text-slate-600 flex items-center gap-1 mt-1">
                        <MapPin className="w-3.5 h-3.5 text-amber-600 shrink-0" />
                        <span>{rec.deploymentSite}</span>
                      </p>
                    </div>
                    <span className={`px-2.5 py-0.5 rounded-full text-[10px] font-bold border ${badgeCfg.badgeClass}`}>
                      {badgeCfg.label}
                    </span>
                  </div>

                  <div className="grid grid-cols-2 sm:grid-cols-4 gap-1.5">
                    {ATTENDANCE_STATUS_OPTIONS.map((stOption) => {
                      const optCfg = ATTENDANCE_STATUS_CONFIG[stOption]
                      const selected =
                        (!rec.pending || !isLocked) && draft.status === stOption && !(isLocked && rec.pending)
                      return (
                        <button
                          key={stOption}
                          type="button"
                          disabled={isLocked || rowSaving}
                          onClick={() => updateDraftStatus(rec.guardId, stOption)}
                          className={`px-2.5 py-2 rounded-xl text-[11px] font-bold border transition-all ${
                            isLocked
                              ? selected
                                ? `${optCfg.badgeClass} opacity-80`
                                : 'bg-slate-50 border-slate-200 text-slate-400'
                              : selected
                                ? 'bg-[#0a192f] text-amber-400 border-[#0a192f]'
                                : 'bg-slate-50 border-slate-200 text-slate-700'
                          }`}
                        >
                          {optCfg.label}
                        </button>
                      )
                    })}
                  </div>

                  <div className="flex items-center justify-between p-2.5 rounded-xl bg-slate-50 border border-slate-200">
                    <span className="font-bold text-slate-700">Full Overtime (OT = 1)</span>
                    <label className="inline-flex items-center gap-2 cursor-pointer">
                      <input
                        type="checkbox"
                        disabled={!otAllowed || rowSaving}
                        checked={draft.status === 'PRESENT' && Boolean(draft.overtime)}
                        onChange={(e) => updateDraftField(rec.guardId, 'overtime', e.target.checked)}
                        className="w-4 h-4 rounded border-slate-300 text-amber-600 focus:ring-amber-500"
                      />
                      <span className="font-bold text-slate-800">
                        {draft.status === 'PRESENT' && draft.overtime ? '1 (Full OT)' : '0 (No OT)'}
                      </span>
                    </label>
                  </div>

                  <input
                    type="text"
                    disabled={isLocked || rowSaving}
                    value={draft.remarks}
                    onChange={(e) => updateDraftField(rec.guardId, 'remarks', e.target.value)}
                    placeholder={isLocked ? 'Remarks locked' : 'Optional shift remarks...'}
                    maxLength={500}
                    className="w-full px-3.5 py-2 rounded-xl bg-slate-50 border border-slate-200 text-xs text-slate-800"
                  />

                  <div className="flex justify-end">
                    {isLocked ? (
                      <span className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-slate-100 border border-slate-300 text-slate-600 text-xs font-bold">
                        <Lock className="w-3.5 h-3.5" />
                        Locked
                      </span>
                    ) : (
                      <Button
                        type="button"
                        variant={rec.attendanceId ? 'secondary' : 'primary'}
                        size="sm"
                        disabled={rowSaving}
                        onClick={() => handleSaveRow(rec)}
                      >
                        {rowSaving ? <Loader2 className="w-3.5 h-3.5 animate-spin" /> : <Save className="w-3.5 h-3.5" />}
                        <span>{rec.attendanceId ? 'Update' : 'Save'}</span>
                      </Button>
                    )}
                  </div>
                </div>
              )
            })}
          </div>
        </div>
      )}
    </div>
  )
}

export default SupervisorAttendance
