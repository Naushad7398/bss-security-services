import React, { useState, useEffect, useCallback, useMemo } from 'react'
import {
  History,
  BarChart3,
  Search,
  Lock,
  AlertCircle,
  Loader2,
  RefreshCw,
  MapPin,
  Calendar,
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

export const SupervisorAttendanceHistory = () => {
  const istToday = getTodayIstDateString()
  const [activeTab, setActiveTab] = useState('HISTORY') // 'HISTORY' | 'MONTHLY'

  const [guards, setGuards] = useState([])
  const [historyRecords, setHistoryRecords] = useState([])
  const [monthlyReport, setMonthlyReport] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  // Filters
  const [searchQuery, setSearchQuery] = useState('')
  const [siteFilter, setSiteFilter] = useState('')
  const [guardIdFilter, setGuardIdFilter] = useState('')
  const [statusFilter, setStatusFilter] = useState('ALL')
  const [startDate, setStartDate] = useState('')
  const [endDate, setEndDate] = useState('')

  // Monthly selectors
  const [selectedYear, setSelectedYear] = useState(Number(istToday.slice(0, 4)))
  const [selectedMonth, setSelectedMonth] = useState(Number(istToday.slice(5, 7)))

  useEffect(() => {
    const loadGuards = async () => {
      try {
        const data = await supervisorApi.getAssignedGuards()
        setGuards(Array.isArray(data) ? data : [])
      } catch {
        // Non-blocking
      }
    }
    loadGuards()
  }, [])

  const uniqueSites = useMemo(() => {
    const set = new Set()
    guards.forEach((g) => {
      if (g.deploymentSite) set.add(g.deploymentSite)
    })
    return Array.from(set).sort((a, b) => a.localeCompare(b))
  }, [guards])

  const fetchData = useCallback(async () => {
    setLoading(true)
    setError('')
    try {
      if (activeTab === 'HISTORY') {
        const data = await supervisorApi.getAttendanceHistory({
          startDate: startDate || undefined,
          endDate: endDate || undefined,
          guardId: guardIdFilter || undefined,
          status: statusFilter !== 'ALL' ? statusFilter : undefined,
          site: siteFilter || undefined,
          search: searchQuery.trim() || undefined,
        })
        setHistoryRecords(Array.isArray(data) ? data : [])
      } else {
        const data = await supervisorApi.getMonthlyReport({
          year: selectedYear,
          month: selectedMonth,
          site: siteFilter || undefined,
          search: searchQuery.trim() || undefined,
        })
        setMonthlyReport(data)
      }
    } catch (err) {
      setError(err.message || 'Failed to load attendance records.')
    } finally {
      setLoading(false)
    }
  }, [
    activeTab,
    startDate,
    endDate,
    guardIdFilter,
    statusFilter,
    siteFilter,
    searchQuery,
    selectedYear,
    selectedMonth,
  ])

  useEffect(() => {
    fetchData()
  }, [fetchData])

  const yearOptions = useMemo(() => {
    const curr = Number(istToday.slice(0, 4))
    return [curr - 2, curr - 1, curr, curr + 1]
  }, [istToday])

  const monthNames = [
    'January', 'February', 'March', 'April', 'May', 'June',
    'July', 'August', 'September', 'October', 'November', 'December',
  ]

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 pb-4 border-b border-slate-200">
        <div>
          <h1 className="text-2xl font-black text-slate-900 tracking-tight">
            Attendance History & Monthly Reports
          </h1>
          <p className="text-xs sm:text-sm text-slate-500 mt-1">
            Review date-wise logs and monthly attendance summaries for your assigned security guards.
          </p>
        </div>
        <Button variant="outline" size="sm" onClick={fetchData} disabled={loading}>
          <RefreshCw className={`w-3.5 h-3.5 ${loading ? 'animate-spin' : ''}`} />
          <span>Refresh</span>
        </Button>
      </div>

      {/* Mode Switcher */}
      <div className="flex flex-wrap items-center gap-2">
        <button
          type="button"
          onClick={() => setActiveTab('HISTORY')}
          className={`inline-flex items-center gap-2 px-4 py-2.5 rounded-xl text-xs font-black uppercase tracking-wider transition-all cursor-pointer ${
            activeTab === 'HISTORY'
              ? 'bg-[#0a192f] text-amber-400 shadow-md'
              : 'bg-white border border-slate-200 text-slate-600 hover:bg-slate-50'
          }`}
        >
          <History className="w-4 h-4" />
          <span>Date-Wise History</span>
        </button>
        <button
          type="button"
          onClick={() => setActiveTab('MONTHLY')}
          className={`inline-flex items-center gap-2 px-4 py-2.5 rounded-xl text-xs font-black uppercase tracking-wider transition-all cursor-pointer ${
            activeTab === 'MONTHLY'
              ? 'bg-[#0a192f] text-amber-400 shadow-md'
              : 'bg-white border border-slate-200 text-slate-600 hover:bg-slate-50'
          }`}
        >
          <BarChart3 className="w-4 h-4" />
          <span>Monthly Summary Report</span>
        </button>
      </div>

      {/* Filter Bar */}
      <div className="bg-white rounded-2xl border border-slate-200 p-4 shadow-sm space-y-3">
        {activeTab === 'HISTORY' ? (
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-3">
            <div>
              <label className="block text-[10px] font-bold uppercase text-slate-500 mb-1">
                From Date
              </label>
              <input
                type="date"
                value={startDate}
                max={istToday}
                onChange={(e) => setStartDate(e.target.value)}
                className="w-full px-3 py-2 rounded-xl bg-slate-50 border border-slate-200 text-xs sm:text-sm focus:border-amber-500 focus:outline-none"
              />
            </div>
            <div>
              <label className="block text-[10px] font-bold uppercase text-slate-500 mb-1">
                To Date
              </label>
              <input
                type="date"
                value={endDate}
                max={istToday}
                onChange={(e) => setEndDate(e.target.value)}
                className="w-full px-3 py-2 rounded-xl bg-slate-50 border border-slate-200 text-xs sm:text-sm focus:border-amber-500 focus:outline-none"
              />
            </div>
            <div>
              <label className="block text-[10px] font-bold uppercase text-slate-500 mb-1">
                Security Guard
              </label>
              <select
                value={guardIdFilter}
                onChange={(e) => setGuardIdFilter(e.target.value)}
                className="w-full px-3 py-2 rounded-xl bg-slate-50 border border-slate-200 text-xs sm:text-sm focus:border-amber-500 focus:outline-none"
              >
                <option value="">All Assigned Guards</option>
                {guards.map((g) => (
                  <option key={g.id} value={String(g.id)}>
                    {g.fullName} ({g.employeeId})
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="block text-[10px] font-bold uppercase text-slate-500 mb-1">
                Deployment Site
              </label>
              <select
                value={siteFilter}
                onChange={(e) => setSiteFilter(e.target.value)}
                className="w-full px-3 py-2 rounded-xl bg-slate-50 border border-slate-200 text-xs sm:text-sm focus:border-amber-500 focus:outline-none"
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
                Search
              </label>
              <div className="relative">
                <Search className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
                <input
                  type="text"
                  value={searchQuery}
                  onChange={(e) => setSearchQuery(e.target.value)}
                  placeholder="Guard, ID, remarks..."
                  className="w-full pl-9 pr-3 py-2 rounded-xl bg-slate-50 border border-slate-200 text-xs sm:text-sm focus:border-amber-500 focus:outline-none"
                />
              </div>
            </div>
          </div>
        ) : (
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3">
            <div>
              <label className="block text-[10px] font-bold uppercase text-slate-500 mb-1">
                Month
              </label>
              <select
                value={selectedMonth}
                onChange={(e) => setSelectedMonth(Number(e.target.value))}
                className="w-full px-3 py-2 rounded-xl bg-slate-50 border border-slate-200 text-xs sm:text-sm focus:border-amber-500 focus:outline-none"
              >
                {monthNames.map((name, idx) => (
                  <option key={name} value={idx + 1}>
                    {name}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="block text-[10px] font-bold uppercase text-slate-500 mb-1">
                Year
              </label>
              <select
                value={selectedYear}
                onChange={(e) => setSelectedYear(Number(e.target.value))}
                className="w-full px-3 py-2 rounded-xl bg-slate-50 border border-slate-200 text-xs sm:text-sm focus:border-amber-500 focus:outline-none"
              >
                {yearOptions.map((yr) => (
                  <option key={yr} value={yr}>
                    {yr}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="block text-[10px] font-bold uppercase text-slate-500 mb-1">
                Deployment Site
              </label>
              <select
                value={siteFilter}
                onChange={(e) => setSiteFilter(e.target.value)}
                className="w-full px-3 py-2 rounded-xl bg-slate-50 border border-slate-200 text-xs sm:text-sm focus:border-amber-500 focus:outline-none"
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
                  placeholder="Name or employee ID..."
                  className="w-full pl-9 pr-3 py-2 rounded-xl bg-slate-50 border border-slate-200 text-xs sm:text-sm focus:border-amber-500 focus:outline-none"
                />
              </div>
            </div>
          </div>
        )}

        {activeTab === 'HISTORY' && (
          <div className="flex flex-wrap items-center gap-2 pt-1">
            {['ALL', ...ATTENDANCE_STATUS_OPTIONS].map((st) => (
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
                {st === 'ALL' ? 'All Statuses' : ATTENDANCE_STATUS_CONFIG[st]?.label || st}
              </button>
            ))}
          </div>
        )}
      </div>

      {error && (
        <div className="p-4 rounded-xl bg-rose-50 border border-rose-200 text-rose-800 text-xs font-semibold flex items-center gap-2">
          <AlertCircle className="w-4 h-4 text-rose-600 shrink-0" />
          <span>{error}</span>
        </div>
      )}

      {loading ? (
        <div className="py-16 flex flex-col items-center justify-center gap-3 bg-white rounded-3xl border border-slate-200">
          <Loader2 className="w-8 h-8 text-amber-500 animate-spin" />
          <p className="text-xs font-bold uppercase tracking-wider text-slate-500">
            Loading Attendance Records...
          </p>
        </div>
      ) : activeTab === 'HISTORY' ? (
        <div className="bg-white rounded-3xl border border-slate-200 shadow-sm overflow-hidden">
          {historyRecords.length === 0 ? (
            <div className="py-16 text-center text-xs text-slate-500">
              No attendance history records match your selected filters.
            </div>
          ) : (
            <>
              <div className="hidden lg:block overflow-x-auto">
                <table className="w-full text-left border-collapse">
                  <thead>
                    <tr className="bg-slate-50 border-b border-slate-200 text-[11px] font-black uppercase tracking-wider text-slate-500">
                      <th className="py-3.5 px-5">Date (IST)</th>
                      <th className="py-3.5 px-5">Guard</th>
                      <th className="py-3.5 px-5">Site</th>
                      <th className="py-3.5 px-5">Status</th>
                      <th className="py-3.5 px-4 text-center">OT</th>
                      <th className="py-3.5 px-5">Remarks</th>
                      <th className="py-3.5 px-5">Record State</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100 text-xs">
                    {historyRecords.map((rec) => {
                      const cfg = ATTENDANCE_STATUS_CONFIG[rec.status] || ATTENDANCE_STATUS_CONFIG.PENDING
                      return (
                        <tr key={rec.id} className="hover:bg-slate-50/70">
                          <td className="py-3.5 px-5 font-semibold text-slate-800">
                            <span className="inline-flex items-center gap-1.5">
                              <Calendar className="w-3.5 h-3.5 text-amber-600" />
                              {formatDisplayDate(rec.attendanceDate)}
                            </span>
                          </td>
                          <td className="py-3.5 px-5">
                            <p className="font-bold text-slate-900">{rec.guardName}</p>
                            <p className="text-[11px] font-mono text-slate-500">{rec.employeeId}</p>
                          </td>
                          <td className="py-3.5 px-5 text-slate-700">
                            <span className="inline-flex items-center gap-1">
                              <MapPin className="w-3.5 h-3.5 text-amber-600" />
                              {rec.deploymentSite}
                            </span>
                          </td>
                          <td className="py-3.5 px-5">
                            <span className={`inline-flex px-2.5 py-0.5 rounded-full text-[11px] font-bold border ${cfg.badgeClass}`}>
                              {cfg.label}
                            </span>
                          </td>
                          <td className="py-3.5 px-4 text-center">
                            {Number(rec.overtimeCount || 0) === 1 ? (
                              <span className="inline-flex px-2 py-0.5 rounded-full text-[10px] font-black bg-amber-50 text-amber-800 border border-amber-200">
                                Full OT (1)
                              </span>
                            ) : (
                              <span className="text-slate-400">0</span>
                            )}
                          </td>
                          <td className="py-3.5 px-5 text-slate-600 max-w-xs truncate">
                            {rec.remarks || '—'}
                          </td>
                          <td className="py-3.5 px-5">
                            {rec.locked ? (
                              <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-[11px] font-bold bg-slate-100 text-slate-700 border border-slate-300">
                                <Lock className="w-3 h-3" />
                                Locked
                              </span>
                            ) : (
                              <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-[11px] font-bold bg-amber-50 text-amber-900 border border-amber-200">
                                Open Today ({formatIstDateTime(rec.updatedAt)})
                              </span>
                            )}
                          </td>
                        </tr>
                      )
                    })}
                  </tbody>
                </table>
              </div>

              {/* Mobile Cards */}
              <div className="lg:hidden divide-y divide-slate-200">
                {historyRecords.map((rec) => {
                  const cfg = ATTENDANCE_STATUS_CONFIG[rec.status] || ATTENDANCE_STATUS_CONFIG.PENDING
                  return (
                    <div key={rec.id} className="p-4 space-y-2 text-xs">
                      <div className="flex items-start justify-between gap-2">
                        <div>
                          <p className="font-bold text-slate-900 text-sm">{rec.guardName}</p>
                          <p className="font-mono text-slate-500">
                            {rec.employeeId} • {formatDisplayDate(rec.attendanceDate)}
                          </p>
                        </div>
                        <div className="flex flex-col items-end gap-1">
                          <span className={`px-2.5 py-0.5 rounded-full text-[11px] font-bold border ${cfg.badgeClass}`}>
                            {cfg.label}
                          </span>
                          {rec.locked && (
                            <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded-full text-[10px] font-bold bg-slate-100 text-slate-700 border border-slate-300">
                              <Lock className="w-2.5 h-2.5" />
                              Locked
                            </span>
                          )}
                        </div>
                      </div>
                      <p className="text-slate-600 flex items-center gap-1">
                        <MapPin className="w-3.5 h-3.5 text-amber-600" />
                        {rec.deploymentSite}
                        {Number(rec.overtimeCount || 0) === 1 && (
                          <span className="ml-2 px-2 py-0.5 rounded-full text-[10px] font-black bg-amber-50 text-amber-800 border border-amber-200">
                            Full OT (1)
                          </span>
                        )}
                      </p>
                      {rec.remarks && <p className="text-slate-500 italic">"{rec.remarks}"</p>}
                    </div>
                  )
                })}
              </div>
            </>
          )}
        </div>
      ) : monthlyReport ? (
        <div className="space-y-6">
          {/* Monthly Summary Cards */}
          <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-7 gap-3">
            {[
              { label: 'Assigned Guards', val: monthlyReport.summary.totalGuards, cls: 'text-slate-900' },
              { label: 'Present Days', val: monthlyReport.summary.presentCount, cls: 'text-emerald-600' },
              { label: 'Total Full OT', val: monthlyReport.summary.totalOvertimeCount || 0, cls: 'text-amber-600' },
              { label: 'Absent Days', val: monthlyReport.summary.absentCount, cls: 'text-rose-600' },
              { label: 'Leave Days', val: monthlyReport.summary.leaveCount, cls: 'text-blue-600' },
              { label: 'Half Days', val: monthlyReport.summary.halfDayCount, cls: 'text-amber-700' },
              {
                label: 'Attendance Rate',
                val: `${monthlyReport.summary.attendanceRatePercentage}%`,
                cls: 'text-[#0a192f]',
              },
            ].map((card) => (
              <div key={card.label} className="bg-white rounded-2xl p-4 border border-slate-200 shadow-sm">
                <p className="text-[10px] font-bold uppercase tracking-wider text-slate-500">{card.label}</p>
                <p className={`text-2xl font-black mt-1 ${card.cls}`}>{card.val}</p>
              </div>
            ))}
          </div>

          <div className="bg-white rounded-3xl border border-slate-200 shadow-sm overflow-hidden">
            <div className="px-6 py-4 border-b border-slate-200">
              <h3 className="text-base font-black text-slate-900">
                {monthlyReport.monthName} — Assigned Guard Summary
              </h3>
              <p className="text-xs text-slate-500">
                Total attendance entries recorded: {monthlyReport.summary.totalRecords}
              </p>
            </div>
            {monthlyReport.guardSummaries.length === 0 ? (
              <div className="py-14 text-center text-xs text-slate-500">
                No guard attendance summary available for {monthlyReport.monthName}.
              </div>
            ) : (
              <div className="overflow-x-auto">
                <table className="w-full text-left border-collapse">
                  <thead>
                    <tr className="bg-slate-50 border-b border-slate-200 text-[11px] font-black uppercase tracking-wider text-slate-500">
                      <th className="py-3 px-5">Guard</th>
                      <th className="py-3 px-5">Site</th>
                      <th className="py-3 px-4 text-center">Present</th>
                      <th className="py-3 px-4 text-center">Full OT</th>
                      <th className="py-3 px-4 text-center">Absent</th>
                      <th className="py-3 px-4 text-center">Leave</th>
                      <th className="py-3 px-4 text-center">Half Day</th>
                      <th className="py-3 px-4 text-center">Marked</th>
                      <th className="py-3 px-5 text-right">Rate</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100 text-xs">
                    {monthlyReport.guardSummaries.map((gs) => (
                      <tr key={gs.guardId} className="hover:bg-slate-50/70">
                        <td className="py-3.5 px-5">
                          <p className="font-bold text-slate-900">{gs.fullName}</p>
                          <p className="text-[11px] font-mono text-slate-500">{gs.employeeId}</p>
                        </td>
                        <td className="py-3.5 px-5 text-slate-700">{gs.deploymentSite}</td>
                        <td className="py-3.5 px-4 text-center font-bold text-emerald-700">{gs.presentDays}</td>
                        <td className="py-3.5 px-4 text-center font-bold text-amber-700">{gs.totalOvertimeDays || 0}</td>
                        <td className="py-3.5 px-4 text-center font-bold text-rose-700">{gs.absentDays}</td>
                        <td className="py-3.5 px-4 text-center font-bold text-blue-700">{gs.leaveDays}</td>
                        <td className="py-3.5 px-4 text-center font-bold text-amber-700">{gs.halfDays}</td>
                        <td className="py-3.5 px-4 text-center font-bold text-slate-800">{gs.totalMarkedDays}</td>
                        <td className="py-3.5 px-5 text-right">
                          <span className="inline-flex px-2.5 py-0.5 rounded-full bg-amber-50 text-amber-900 border border-amber-200 font-black">
                            {gs.attendancePercentage}%
                          </span>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </div>
      ) : null}
    </div>
  )
}

export default SupervisorAttendanceHistory
