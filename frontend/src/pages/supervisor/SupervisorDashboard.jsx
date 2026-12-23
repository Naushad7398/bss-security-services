import React, { useState, useEffect, useCallback } from 'react'
import { Link } from 'react-router-dom'
import {
  Users,
  UserCheck,
  UserX,
  CalendarOff,
  Clock,
  CalendarCheck,
  History,
  AlertCircle,
  Loader2,
  Shield,
  ArrowRight,
  MapPin,
  RefreshCw,
} from 'lucide-react'
import Button from '../../components/common/Button'
import { supervisorApi } from '../../services/api'
import { useAuth } from '../../context/AuthContext'
import { ATTENDANCE_STATUS_CONFIG, formatDisplayDate } from '../../utils/attendance'

export const SupervisorDashboard = () => {
  const { user } = useAuth()
  const [dashboard, setDashboard] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const fetchDashboard = useCallback(async () => {
    setLoading(true)
    setError('')
    try {
      const data = await supervisorApi.getDashboard()
      setDashboard(data)
    } catch (err) {
      setError(err.message || 'Failed to load supervisor dashboard.')
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    fetchDashboard()
  }, [fetchDashboard])

  const roster = dashboard?.todayRoster || []

  return (
    <div className="space-y-8">
      {/* Welcome Banner */}
      <div className="bg-gradient-to-r from-[#0a192f] via-slate-900 to-[#0f2744] rounded-3xl p-6 sm:p-8 text-white border border-slate-800 shadow-xl flex flex-col lg:flex-row lg:items-center justify-between gap-6">
        <div>
          <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-amber-500/10 border border-amber-500/20 text-amber-400 text-xs font-bold uppercase tracking-wider mb-3">
            <Shield className="w-3.5 h-3.5" />
            <span>Supervisor Command Desk • {dashboard ? formatDisplayDate(dashboard.istDate) : 'IST Today'}</span>
          </div>
          <h1 className="text-2xl sm:text-3xl font-black tracking-tight text-white">
            Welcome, {user?.fullName || 'Supervisor'}
          </h1>
          <p className="text-xs sm:text-sm text-slate-300 mt-1 max-w-xl">
            Manage today&apos;s security guard attendance, monitor deployment site readiness, and review historical attendance logs.
          </p>
        </div>
        <div className="flex flex-wrap items-center gap-3">
          <Button to="/supervisor/attendance" variant="primary" size="md">
            <CalendarCheck className="w-4 h-4" />
            <span>Mark Today&apos;s Attendance</span>
          </Button>
          <Button to="/supervisor/history" variant="outlineGold" size="md">
            <History className="w-4 h-4" />
            <span>History & Reports</span>
          </Button>
        </div>
      </div>

      {loading && (
        <div className="py-20 flex flex-col items-center justify-center gap-3 bg-white rounded-3xl border border-slate-200">
          <Loader2 className="w-8 h-8 text-amber-500 animate-spin" />
          <p className="text-xs font-bold uppercase tracking-wider text-slate-500">
            Loading Supervisor Attendance Metrics...
          </p>
        </div>
      )}

      {!loading && error && (
        <div className="p-8 rounded-3xl bg-white border border-rose-200 text-center max-w-xl mx-auto shadow-sm">
          <div className="w-12 h-12 rounded-2xl bg-rose-50 text-rose-600 flex items-center justify-center mx-auto mb-3">
            <AlertCircle className="w-6 h-6" />
          </div>
          <h3 className="text-base font-bold text-slate-900 mb-1">Could Not Load Dashboard</h3>
          <p className="text-xs text-slate-600 mb-5">{error}</p>
          <Button onClick={fetchDashboard} variant="secondary" size="sm">
            Retry
          </Button>
        </div>
      )}

      {!loading && !error && dashboard && (
        <>
          {/* 5 Required Core Metrics */}
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-4">
            <div className="bg-white rounded-2xl p-5 border border-slate-200 shadow-sm flex items-center justify-between">
              <div>
                <p className="text-[11px] font-bold uppercase tracking-wider text-slate-500">
                  Total Assigned Guards
                </p>
                <p className="text-2xl sm:text-3xl font-black text-slate-900 mt-1">
                  {dashboard.totalAssignedGuards}
                </p>
                <p className="text-[11px] text-slate-500 mt-1">
                  {dashboard.inactiveAssignedGuards > 0
                    ? `${dashboard.inactiveAssignedGuards} inactive`
                    : 'Active duty roster'}
                </p>
              </div>
              <div className="w-11 h-11 rounded-xl bg-[#0a192f] text-amber-400 flex items-center justify-center shrink-0">
                <Users className="w-5 h-5" />
              </div>
            </div>

            <div className="bg-white rounded-2xl p-5 border border-slate-200 shadow-sm flex items-center justify-between">
              <div>
                <p className="text-[11px] font-bold uppercase tracking-wider text-slate-500">
                  Present Guards
                </p>
                <p className="text-2xl sm:text-3xl font-black text-emerald-600 mt-1">
                  {dashboard.presentCount}
                </p>
                <p className="text-[11px] text-emerald-700 font-semibold mt-1">
                  {dashboard.halfDayCount > 0 ? `+ ${dashboard.halfDayCount} Half Day` : 'On duty today'}
                </p>
              </div>
              <div className="w-11 h-11 rounded-xl bg-emerald-50 text-emerald-600 border border-emerald-200 flex items-center justify-center shrink-0">
                <UserCheck className="w-5 h-5" />
              </div>
            </div>

            <div className="bg-white rounded-2xl p-5 border border-slate-200 shadow-sm flex items-center justify-between">
              <div>
                <p className="text-[11px] font-bold uppercase tracking-wider text-slate-500">
                  Absent Guards
                </p>
                <p className="text-2xl sm:text-3xl font-black text-rose-600 mt-1">
                  {dashboard.absentCount}
                </p>
                <p className="text-[11px] text-slate-500 mt-1">Marked absent today</p>
              </div>
              <div className="w-11 h-11 rounded-xl bg-rose-50 text-rose-600 border border-rose-200 flex items-center justify-center shrink-0">
                <UserX className="w-5 h-5" />
              </div>
            </div>

            <div className="bg-white rounded-2xl p-5 border border-slate-200 shadow-sm flex items-center justify-between">
              <div>
                <p className="text-[11px] font-bold uppercase tracking-wider text-slate-500">
                  Guards on Leave
                </p>
                <p className="text-2xl sm:text-3xl font-black text-blue-600 mt-1">
                  {dashboard.leaveCount}
                </p>
                <p className="text-[11px] text-slate-500 mt-1">Approved leave</p>
              </div>
              <div className="w-11 h-11 rounded-xl bg-blue-50 text-blue-600 border border-blue-200 flex items-center justify-center shrink-0">
                <CalendarOff className="w-5 h-5" />
              </div>
            </div>

            <div className="bg-white rounded-2xl p-5 border border-slate-200 shadow-sm flex items-center justify-between">
              <div>
                <p className="text-[11px] font-bold uppercase tracking-wider text-slate-500">
                  Attendance Pending
                </p>
                <p className="text-2xl sm:text-3xl font-black text-amber-600 mt-1">
                  {dashboard.pendingCount}
                </p>
                <p className="text-[11px] text-amber-700 font-semibold mt-1">
                  Due before midnight IST
                </p>
              </div>
              <div className="w-11 h-11 rounded-xl bg-amber-50 text-amber-600 border border-amber-200 flex items-center justify-center shrink-0">
                <Clock className="w-5 h-5" />
              </div>
            </div>
          </div>

          {/* Today's Roster Summary */}
          <div className="bg-white rounded-3xl p-6 sm:p-7 border border-slate-200 shadow-sm">
            <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-5 pb-4 border-b border-slate-100">
              <div>
                <h2 className="text-lg font-black text-slate-900">
                  Today&apos;s Assigned Guard Roster ({formatDisplayDate(dashboard.istDate)})
                </h2>
                <p className="text-xs text-slate-500">
                  {dashboard.markedCount} marked • {dashboard.todayOvertimeCount || 0} full OT • {dashboard.pendingCount} pending (Asia/Kolkata IST)
                </p>
              </div>
              <div className="flex items-center gap-3">
                <button
                  type="button"
                  onClick={fetchDashboard}
                  className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg border border-slate-200 text-xs font-bold text-slate-700 hover:bg-slate-50 cursor-pointer"
                >
                  <RefreshCw className="w-3.5 h-3.5" />
                  <span>Refresh</span>
                </button>
                <Link
                  to="/supervisor/attendance"
                  className="inline-flex items-center gap-1 text-xs font-bold text-amber-600 hover:text-amber-700"
                >
                  <span>Open Attendance Sheet</span>
                  <ArrowRight className="w-3.5 h-3.5" />
                </Link>
              </div>
            </div>

            {roster.length === 0 ? (
              <div className="py-12 text-center text-xs text-slate-500">
                No active security guards are currently assigned to your supervision.
              </div>
            ) : (
              <div className="grid grid-cols-1 md:grid-cols-2 gap-3.5">
                {roster.slice(0, 8).map((item) => {
                  const statusKey = item.pending ? 'PENDING' : item.status
                  const cfg = ATTENDANCE_STATUS_CONFIG[statusKey] || ATTENDANCE_STATUS_CONFIG.PENDING
                  return (
                    <div
                      key={item.guardId}
                      className="p-4 rounded-2xl bg-slate-50 border border-slate-200/80 flex items-center justify-between gap-3"
                    >
                      <div className="min-w-0">
                        <div className="flex items-center gap-2">
                          <p className="font-bold text-sm text-slate-900 truncate">{item.fullName}</p>
                          <span className="font-mono text-[10px] px-1.5 py-0.5 rounded bg-white border border-slate-200 text-slate-600">
                            {item.employeeId}
                          </span>
                        </div>
                        <p className="text-xs text-slate-500 flex items-center gap-1 mt-1 truncate">
                          <MapPin className="w-3.5 h-3.5 text-amber-600 shrink-0" />
                          <span className="truncate">{item.deploymentSite}</span>
                        </p>
                      </div>
                      <span
                        className={`shrink-0 px-2.5 py-1 rounded-full text-[11px] font-bold border ${cfg.badgeClass}`}
                      >
                        {cfg.label}
                      </span>
                    </div>
                  )
                })}
              </div>
            )}
          </div>
        </>
      )}
    </div>
  )
}

export default SupervisorDashboard
