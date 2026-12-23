import React, { useState, useEffect, useCallback, useMemo } from 'react'
import {
  CalendarCheck,
  Search,
  Lock,
  AlertCircle,
  Loader2,
  RefreshCw,
  Calendar,
  MapPin,
  UserCheck,
  Shield,
  BarChart3,
} from 'lucide-react'
import Button from '../../components/common/Button'
import { adminAttendanceApi, adminGuardsApi, adminSupervisorsApi } from '../../services/api'
import {
  ATTENDANCE_STATUS_CONFIG,
  formatDisplayDate,
  formatIstDateTime,
  getTodayIstDateString,
} from '../../utils/attendance'

export const AdminAttendance = () => {
  const istToday = getTodayIstDateString()
  const [activeTab, setActiveTab] = useState('DAILY') // 'DAILY' | 'MONTHLY'

  const [supervisors, setSupervisors] = useState([])
  const [sites, setSites] = useState([])

  // Shared filters
  const [searchQuery, setSearchQuery] = useState('')
  const [supervisorId, setSupervisorId] = useState('')
  const [siteFilter, setSiteFilter] = useState('')

  // Daily report state
  const [selectedDate, setSelectedDate] = useState(istToday)
  const [dailyStatusFilter, setDailyStatusFilter] = useState('ALL')
  const [dailyReport, setDailyReport] = useState(null)

  // Monthly report state
  const [selectedYear, setSelectedYear] = useState(Number(istToday.slice(0, 4)))
  const [selectedMonth, setSelectedMonth] = useState(Number(istToday.slice(5, 7)))
  const [monthlyReport, setMonthlyReport] = useState(null)

  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    const loadMetadata = async () => {
      try {
        const [supsData, guardsData] = await Promise.all([
          adminSupervisorsApi.getAllSupervisors(),
          adminGuardsApi.getAllGuards(),
        ])
        setSupervisors(Array.isArray(supsData) ? supsData : [])
        const uniqueSites = new Set()
        if (Array.isArray(guardsData)) {
          guardsData.forEach((g) => {
            if (g.deploymentSite) uniqueSites.add(g.deploymentSite)
          })
        }
        setSites(Array.from(uniqueSites).sort((a, b) => a.localeCompare(b)))
      } catch {
        // Non-blocking metadata load
      }
    }
    loadMetadata()
  }, [])

  const fetchReport = useCallback(async () => {
    setLoading(true)
    setError('')
    try {
      if (activeTab === 'DAILY') {
        const data = await adminAttendanceApi.getDailyReport({
          date: selectedDate,
          supervisorId: supervisorId || undefined,
          site: siteFilter || undefined,
          status: dailyStatusFilter !== 'ALL' ? dailyStatusFilter : undefined,
          search: searchQuery.trim() || undefined,
        })
        setDailyReport(data)
      } else {
        const data = await adminAttendanceApi.getMonthlyReport({
          year: selectedYear,
          month: selectedMonth,
          supervisorId: supervisorId || undefined,
          site: siteFilter || undefined,
          search: searchQuery.trim() || undefined,
        })
        setMonthlyReport(data)
      }
    } catch (err) {
      setError(err.message || 'Failed to load attendance report.')
    } finally {
      setLoading(false)
    }
  }, [
    activeTab,
    selectedDate,
    selectedYear,
    selectedMonth,
    supervisorId,
    siteFilter,
    dailyStatusFilter,
    searchQuery,
  ])

  useEffect(() => {
    fetchReport()
  }, [fetchReport])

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
            Guard Attendance Reports
          </h1>
          <p className="text-xs sm:text-sm text-slate-500 mt-1">
            Read-only daily and monthly attendance oversight across all deployment sites (Asia/Kolkata IST).
          </p>
        </div>
        <div className="flex items-center gap-2">
          <div className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-slate-100 border border-slate-200 text-xs font-bold text-slate-700">
            <Lock className="w-3.5 h-3.5 text-amber-600" />
            <span>No Admin Override</span>
          </div>
          <Button variant="outline" size="sm" onClick={fetchReport} disabled={loading}>
            <RefreshCw className={`w-3.5 h-3.5 ${loading ? 'animate-spin' : ''}`} />
            <span>Refresh</span>
          </Button>
        </div>
      </div>

      {/* Report Mode Switcher */}
      <div className="flex flex-wrap items-center gap-2">
        <button
          type="button"
          onClick={() => setActiveTab('DAILY')}
          className={`inline-flex items-center gap-2 px-4 py-2.5 rounded-xl text-xs font-black uppercase tracking-wider transition-all cursor-pointer ${
            activeTab === 'DAILY'
              ? 'bg-[#0a192f] text-amber-400 shadow-md'
              : 'bg-white border border-slate-200 text-slate-600 hover:bg-slate-50'
          }`}
        >
          <CalendarCheck className="w-4 h-4" />
          <span>Daily Attendance Report</span>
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
          <span>Monthly Attendance Report</span>
        </button>
      </div>

      {/* Filters */}
      <div className="bg-white rounded-2xl border border-slate-200 p-4 shadow-sm space-y-3">
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-5 gap-3">
          {activeTab === 'DAILY' ? (
            <div>
              <label className="block text-[10px] font-bold uppercase text-slate-500 mb-1">
                Attendance Date (IST)
              </label>
              <input
                type="date"
                value={selectedDate}
                max={istToday}
                onChange={(e) => setSelectedDate(e.target.value)}
                className="w-full px-3 py-2 rounded-xl bg-slate-50 border border-slate-200 text-xs sm:text-sm font-medium focus:border-amber-500 focus:outline-none"
              />
            </div>
          ) : (
            <>
              <div>
                <label className="block text-[10px] font-bold uppercase text-slate-500 mb-1">
                  Month
                </label>
                <select
                  value={selectedMonth}
                  onChange={(e) => setSelectedMonth(Number(e.target.value))}
                  className="w-full px-3 py-2 rounded-xl bg-slate-50 border border-slate-200 text-xs sm:text-sm font-medium focus:border-amber-500 focus:outline-none"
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
                  className="w-full px-3 py-2 rounded-xl bg-slate-50 border border-slate-200 text-xs sm:text-sm font-medium focus:border-amber-500 focus:outline-none"
                >
                  {yearOptions.map((yr) => (
                    <option key={yr} value={yr}>
                      {yr}
                    </option>
                  ))}
                </select>
              </div>
            </>
          )}

          <div>
            <label className="block text-[10px] font-bold uppercase text-slate-500 mb-1">
              Supervisor
            </label>
            <select
              value={supervisorId}
              onChange={(e) => setSupervisorId(e.target.value)}
              className="w-full px-3 py-2 rounded-xl bg-slate-50 border border-slate-200 text-xs sm:text-sm font-medium focus:border-amber-500 focus:outline-none"
            >
              <option value="">All Supervisors</option>
              <option value="0">Unassigned</option>
              {supervisors.map((sup) => (
                <option key={sup.id} value={String(sup.id)}>
                  {sup.fullName}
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
              className="w-full px-3 py-2 rounded-xl bg-slate-50 border border-slate-200 text-xs sm:text-sm font-medium focus:border-amber-500 focus:outline-none"
            >
              <option value="">All Sites</option>
              {sites.map((site) => (
                <option key={site} value={site}>
                  {site}
                </option>
              ))}
            </select>
          </div>

          <div className={activeTab === 'DAILY' ? 'lg:col-span-2' : ''}>
            <label className="block text-[10px] font-bold uppercase text-slate-500 mb-1">
              Search Guard / Employee ID
            </label>
            <div className="relative">
              <Search className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
              <input
                type="text"
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                placeholder="Search guard name, ID, site..."
                className="w-full pl-9 pr-3 py-2 rounded-xl bg-slate-50 border border-slate-200 text-xs sm:text-sm focus:border-amber-500 focus:outline-none"
              />
            </div>
          </div>
        </div>

        {activeTab === 'DAILY' && (
          <div className="flex flex-wrap items-center gap-2 pt-1">
            {['ALL', 'PRESENT', 'ABSENT', 'LEAVE', 'HALF_DAY', 'PENDING'].map((st) => (
              <button
                key={st}
                type="button"
                onClick={() => setDailyStatusFilter(st)}
                className={`px-3 py-1 rounded-lg text-[11px] font-bold transition-colors cursor-pointer ${
                  dailyStatusFilter === st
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
            Generating Attendance Report...
          </p>
        </div>
      ) : activeTab === 'DAILY' && dailyReport ? (
        <div className="space-y-6">
          {/* Lock banner */}
          <div
            className={`p-4 rounded-2xl border flex flex-col sm:flex-row sm:items-center justify-between gap-2 text-xs ${
              dailyReport.locked
                ? 'bg-slate-100 border-slate-300 text-slate-700'
                : 'bg-amber-50 border-amber-200 text-amber-900'
            }`}
          >
            <div className="flex items-center gap-2 font-bold">
              {dailyReport.locked ? (
                <>
                  <Lock className="w-4 h-4 text-slate-600 shrink-0" />
                  <span>
                    Historical Record ({formatDisplayDate(dailyReport.date)}) — Locked after midnight IST. Admin override is disabled.
                  </span>
                </>
              ) : (
                <>
                  <Calendar className="w-4 h-4 text-amber-600 shrink-0" />
                  <span>
                    Live IST Attendance Date ({formatDisplayDate(dailyReport.date)}) — Assigned supervisors can record/update today until 11:59 PM IST.
                  </span>
                </>
              )}
            </div>
            <span className="font-mono text-[11px] font-bold">
              IST Today: {dailyReport.istToday}
            </span>
          </div>

          {/* Summary Cards */}
          <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-6 gap-3">
            {[
              { label: 'Total Guards', val: dailyReport.summary.totalGuards, cls: 'text-slate-900' },
              { label: 'Present', val: dailyReport.summary.presentCount, cls: 'text-emerald-600' },
              { label: 'Absent', val: dailyReport.summary.absentCount, cls: 'text-rose-600' },
              { label: 'On Leave', val: dailyReport.summary.leaveCount, cls: 'text-blue-600' },
              { label: 'Half Day', val: dailyReport.summary.halfDayCount, cls: 'text-amber-600' },
              { label: 'Pending', val: dailyReport.summary.pendingCount, cls: 'text-slate-500' },
            ].map((card) => (
              <div key={card.label} className="bg-white rounded-2xl p-4 border border-slate-200 shadow-sm">
                <p className="text-[10px] font-bold uppercase tracking-wider text-slate-500">{card.label}</p>
                <p className={`text-2xl font-black mt-1 ${card.cls}`}>{card.val}</p>
              </div>
            ))}
          </div>

          {/* Daily Table */}
          <div className="bg-white rounded-3xl border border-slate-200 shadow-sm overflow-hidden">
            {dailyReport.records.length === 0 ? (
              <div className="py-14 text-center text-xs text-slate-500">
                No guard attendance records match the selected date and filters.
              </div>
            ) : (
              <>
                <div className="hidden lg:block overflow-x-auto">
                  <table className="w-full text-left border-collapse">
                    <thead>
                      <tr className="bg-slate-50 border-b border-slate-200 text-[11px] font-black uppercase tracking-wider text-slate-500">
                        <th className="py-3.5 px-5">Guard</th>
                        <th className="py-3.5 px-5">Site</th>
                        <th className="py-3.5 px-5">Supervisor</th>
                        <th className="py-3.5 px-5">Status</th>
                        <th className="py-3.5 px-4 text-center">OT</th>
                        <th className="py-3.5 px-5">Remarks</th>
                        <th className="py-3.5 px-5">Lock State</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-100 text-xs">
                      {dailyReport.records.map((rec) => {
                        const statusKey = rec.pending ? 'PENDING' : rec.status
                        const cfg = ATTENDANCE_STATUS_CONFIG[statusKey] || ATTENDANCE_STATUS_CONFIG.PENDING
                        return (
                          <tr key={rec.guardId} className="hover:bg-slate-50/70">
                            <td className="py-3.5 px-5">
                              <p className="font-bold text-slate-900 text-sm">{rec.fullName}</p>
                              <p className="text-[11px] font-mono text-slate-500">{rec.employeeId}</p>
                            </td>
                            <td className="py-3.5 px-5">
                              <span className="inline-flex items-center gap-1 text-slate-700 font-medium">
                                <MapPin className="w-3.5 h-3.5 text-amber-600" />
                                {rec.deploymentSite}
                              </span>
                            </td>
                            <td className="py-3.5 px-5 text-slate-700 font-medium">
                              {rec.supervisorName || 'Unassigned'}
                            </td>
                            <td className="py-3.5 px-5">
                              <span className={`inline-flex px-2.5 py-0.5 rounded-full text-[11px] font-bold border ${cfg.badgeClass}`}>
                                {cfg.label}
                              </span>
                            </td>
                            <td className="py-3.5 px-4 text-center">
                              {Number(rec.overtimeCount || 0) === 1 ? (
                                <span className="inline-flex px-2 py-0.5 rounded-full text-[10px] font-black bg-amber-50 text-amber-800 border border-amber-200">
                                  1 (Full OT)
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
                                <span className="text-[11px] font-semibold text-emerald-700">
                                  {rec.updatedAt ? `Updated ${formatIstDateTime(rec.updatedAt)}` : 'Open Today'}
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
                  {dailyReport.records.map((rec) => {
                    const statusKey = rec.pending ? 'PENDING' : rec.status
                    const cfg = ATTENDANCE_STATUS_CONFIG[statusKey] || ATTENDANCE_STATUS_CONFIG.PENDING
                    return (
                      <div key={rec.guardId} className="p-4 space-y-2 text-xs">
                        <div className="flex items-start justify-between gap-2">
                          <div>
                            <p className="font-bold text-slate-900 text-sm">{rec.fullName}</p>
                            <p className="font-mono text-slate-500">{rec.employeeId}</p>
                          </div>
                          <span className={`px-2.5 py-0.5 rounded-full text-[11px] font-bold border ${cfg.badgeClass}`}>
                            {cfg.label}
                          </span>
                        </div>
                        <p className="text-slate-600 flex items-center gap-1">
                          <MapPin className="w-3.5 h-3.5 text-amber-600" />
                          {rec.deploymentSite}
                        </p>
                        <p className="text-slate-600 flex items-center gap-1">
                          <UserCheck className="w-3.5 h-3.5 text-amber-600" />
                          Supervisor: {rec.supervisorName || 'Unassigned'}
                        </p>
                        {rec.remarks && <p className="text-slate-500 italic">"{rec.remarks}"</p>}
                      </div>
                    )
                  })}
                </div>
              </>
            )}
          </div>
        </div>
      ) : activeTab === 'MONTHLY' && monthlyReport ? (
        <div className="space-y-6">
          {/* Monthly Summary Cards */}
          <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-6 gap-3">
            {[
              { label: 'Guards Tracked', val: monthlyReport.summary.totalGuards, cls: 'text-slate-900' },
              { label: 'Present Days', val: monthlyReport.summary.presentCount, cls: 'text-emerald-600' },
              { label: 'Absent Days', val: monthlyReport.summary.absentCount, cls: 'text-rose-600' },
              { label: 'Leave Days', val: monthlyReport.summary.leaveCount, cls: 'text-blue-600' },
              { label: 'Half Days', val: monthlyReport.summary.halfDayCount, cls: 'text-amber-600' },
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

          {/* Guard-wise Monthly Breakdown */}
          <div className="bg-white rounded-3xl border border-slate-200 shadow-sm overflow-hidden">
            <div className="px-6 py-4 border-b border-slate-200 flex items-center justify-between">
              <div>
                <h3 className="text-base font-black text-slate-900">
                  {monthlyReport.monthName} — Guard Attendance Summary
                </h3>
                <p className="text-xs text-slate-500">
                  Total records logged this month: {monthlyReport.summary.totalRecords}
                </p>
              </div>
            </div>

            {monthlyReport.guardSummaries.length === 0 ? (
              <div className="py-14 text-center text-xs text-slate-500">
                No guards match the selected filters for {monthlyReport.monthName}.
              </div>
            ) : (
              <div className="overflow-x-auto">
                <table className="w-full text-left border-collapse">
                  <thead>
                    <tr className="bg-slate-50 border-b border-slate-200 text-[11px] font-black uppercase tracking-wider text-slate-500">
                      <th className="py-3 px-5">Guard</th>
                      <th className="py-3 px-5">Site</th>
                      <th className="py-3 px-5">Supervisor</th>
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
                        <td className="py-3.5 px-5 text-slate-700">{gs.supervisorName || 'Unassigned'}</td>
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

export default AdminAttendance
