import React from 'react'
import {
  X,
  FileDown,
  AlertTriangle,
  Lock,
  CheckCircle2,
  Calendar,
  Loader2,
} from 'lucide-react'
import Button from '../common/Button'
import { ATTENDANCE_STATUS_CONFIG, formatDisplayDate, formatIstDateTime } from '../../utils/attendance'
import { formatDaysCount, formatInr } from '../../utils/currency'

const BREAKDOWN_EXTRA_STATUS = {
  MISSING: {
    label: 'Missing (Review)',
    cls: 'bg-amber-50 text-amber-900 border-amber-300',
  },
  BEFORE_JOINING: {
    label: 'Before Joining',
    cls: 'bg-slate-100 text-slate-500 border-slate-200',
  },
  FUTURE: {
    label: 'Upcoming',
    cls: 'bg-slate-50 text-slate-400 border-slate-200',
  },
}

export const PayrollDetailsModal = ({
  payroll,
  loading,
  onClose,
  onDownloadPdf,
  downloadingPdf,
}) => {
  if (!payroll && !loading) return null

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-950/75 backdrop-blur-xs">
      <div className="bg-white rounded-3xl max-w-4xl w-full border border-slate-200 shadow-2xl overflow-hidden max-h-[92vh] flex flex-col">
        {/* Header */}
        <div className="px-6 py-4 bg-[#0a192f] text-white flex items-center justify-between shrink-0">
          <div>
            <p className="text-[10px] font-bold uppercase tracking-widest text-amber-400">
              Payroll Calculation &amp; Date-Wise Attendance Snapshot
            </p>
            <h2 className="text-lg font-black mt-0.5">
              {payroll ? `${payroll.guardName} (${payroll.employeeId})` : 'Loading Details...'}
            </h2>
          </div>
          <div className="flex items-center gap-2">
            {payroll && (
              <Button
                type="button"
                variant="primary"
                size="sm"
                onClick={() => onDownloadPdf(payroll)}
                disabled={downloadingPdf}
              >
                {downloadingPdf ? (
                  <Loader2 className="w-3.5 h-3.5 animate-spin" />
                ) : (
                  <FileDown className="w-3.5 h-3.5" />
                )}
                <span>Download PDF Slip</span>
              </Button>
            )}
            <button
              type="button"
              onClick={onClose}
              className="p-1.5 rounded-lg text-slate-300 hover:text-white hover:bg-slate-800 cursor-pointer"
            >
              <X className="w-5 h-5" />
            </button>
          </div>
        </div>

        {/* Body */}
        <div className="p-6 overflow-y-auto space-y-6">
          {loading ? (
            <div className="py-16 flex flex-col items-center justify-center gap-3">
              <Loader2 className="w-8 h-8 text-amber-500 animate-spin" />
              <p className="text-xs font-bold uppercase tracking-wider text-slate-500">
                Loading Date-Wise Breakdown...
              </p>
            </div>
          ) : payroll ? (
            <>
              {/* Snapshot Info & Incomplete Flag */}
              {payroll.incompleteAttendance && (
                <div className="p-4 rounded-2xl bg-amber-50 border border-amber-300 text-amber-950 text-xs flex items-start gap-2.5">
                  <AlertTriangle className="w-4 h-4 text-amber-600 shrink-0 mt-0.5" />
                  <div>
                    <p className="font-black">Incomplete Attendance Flagged for Review</p>
                    <p className="mt-0.5">
                      {payroll.missingAttendanceDays} expected date(s) do not have recorded attendance entries. Missing days are NOT treated as Absent and receive no pay unless covered by policy.
                    </p>
                  </div>
                </div>
              )}

              {/* Employee & Calculation Grid */}
              <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                <div className="p-4 rounded-2xl bg-slate-50 border border-slate-200 space-y-2 text-xs">
                  <h3 className="font-black uppercase tracking-wider text-slate-700 text-[11px] pb-1.5 border-b border-slate-200">
                    Employee &amp; Status Snapshot
                  </h3>
                  <div className="grid grid-cols-2 gap-y-1.5">
                    <span className="text-slate-500">Salary Period:</span>
                    <span className="font-bold text-slate-900">{payroll.monthName}</span>

                    <span className="text-slate-500">Deployment Site:</span>
                    <span className="font-semibold text-slate-800">{payroll.deploymentSite}</span>

                    <span className="text-slate-500">Supervisor:</span>
                    <span className="font-semibold text-slate-800">{payroll.supervisorName || 'Unassigned'}</span>

                    <span className="text-slate-500">Joining Date:</span>
                    <span className="font-semibold text-slate-800">{formatDisplayDate(payroll.joiningDate)}</span>

                    <span className="text-slate-500">Payroll Status:</span>
                    <span className="font-black text-slate-900">{payroll.status}</span>

                    <span className="text-slate-500">Calculated At:</span>
                    <span className="text-slate-700">{formatIstDateTime(payroll.calculatedAt)}</span>
                  </div>
                </div>

                <div className="p-4 rounded-2xl bg-slate-50 border border-slate-200 space-y-2 text-xs">
                  <h3 className="font-black uppercase tracking-wider text-slate-700 text-[11px] pb-1.5 border-b border-slate-200">
                    Formula &amp; Earnings Breakdown
                  </h3>
                  <div className="grid grid-cols-2 gap-y-1.5">
                    <span className="text-slate-500">Monthly Salary:</span>
                    <span className="font-bold text-slate-900 text-right">{formatInr(payroll.monthlySalary)}</span>

                    <span className="text-slate-500">Per Day (÷ {payroll.salaryDivisor}):</span>
                    <span className="font-semibold text-slate-800 text-right">{formatInr(payroll.perDaySalary)}</span>

                    <span className="text-slate-500">Payable Attendance Days:</span>
                    <span className="font-bold text-slate-900 text-right">
                      {formatDaysCount(payroll.payableAttendanceDays)} day(s)
                    </span>

                    <span className="text-slate-500">Working Salary:</span>
                    <span className="font-bold text-slate-900 text-right">{formatInr(payroll.workingSalary)}</span>

                    <span className="text-slate-500">
                      OT ({payroll.totalOt} × {formatDaysCount(payroll.overtimeDayMultiplier)}x):
                    </span>
                    <span className="font-bold text-amber-700 text-right">{formatInr(payroll.otAmount)}</span>

                    <span className="text-slate-500 font-bold pt-1 border-t border-slate-200">
                      Total Payable Days ({formatDaysCount(payroll.totalPayableDays)}):
                    </span>
                    <span className="font-black text-emerald-700 text-sm text-right pt-1 border-t border-slate-200">
                      {formatInr(payroll.totalEarnedSalary)}
                    </span>
                  </div>
                </div>
              </div>

              {/* Payment & Approval Record */}
              {(payroll.approvedAt || payroll.paidAt) && (
                <div className="p-4 rounded-2xl bg-emerald-50/70 border border-emerald-200 text-xs grid grid-cols-1 sm:grid-cols-3 gap-3">
                  <div>
                    <p className="text-[10px] font-bold uppercase text-emerald-800">Approval Audit</p>
                    <p className="font-bold text-slate-900 mt-0.5">
                      {payroll.approvedByAdminName || 'Admin'}
                    </p>
                    <p className="text-slate-600">{formatIstDateTime(payroll.approvedAt)}</p>
                    {payroll.reviewNotes && <p className="text-slate-600 italic mt-1">"{payroll.reviewNotes}"</p>}
                  </div>
                  {payroll.paidAt ? (
                    <>
                      <div>
                        <p className="text-[10px] font-bold uppercase text-emerald-800">Payment Record</p>
                        <p className="font-bold text-slate-900 mt-0.5">{payroll.paymentMethod}</p>
                        <p className="text-slate-700">Paid on {formatDisplayDate(payroll.paymentDate)}</p>
                      </div>
                      <div>
                        <p className="text-[10px] font-bold uppercase text-emerald-800">Reference Number</p>
                        <p className="font-mono font-bold text-slate-900 mt-0.5">
                          {payroll.paymentReferenceNumber}
                        </p>
                        {payroll.paymentNotes && <p className="text-slate-600 mt-0.5">{payroll.paymentNotes}</p>}
                      </div>
                    </>
                  ) : (
                    <div className="sm:col-span-2 flex items-center gap-2 text-amber-800 font-semibold">
                      <CheckCircle2 className="w-4 h-4 shrink-0" />
                      <span>Approved snapshot locked. Awaiting payment recording.</span>
                    </div>
                  )}
                </div>
              )}

              {/* Policy Applied */}
              <div className="text-[11px] text-slate-500 flex flex-wrap items-center gap-3 px-1">
                <span>Policy Snapshot:</span>
                <span className="px-2 py-0.5 rounded bg-slate-100 font-semibold">
                  Divisor: {payroll.salaryDivisor}
                </span>
                <span className="px-2 py-0.5 rounded bg-slate-100 font-semibold">
                  Leave Factor: {payroll.leavePayFactor}
                </span>
                <span className="px-2 py-0.5 rounded bg-slate-100 font-semibold">
                  Half-Day Factor: {payroll.halfDayPayFactor}
                </span>
                <span className="px-2 py-0.5 rounded bg-slate-100 font-semibold">
                  OT Multiplier: {payroll.overtimeDayMultiplier}x
                </span>
                {payroll.paidHolidayDays > 0 && (
                  <span className="px-2 py-0.5 rounded bg-slate-100 font-semibold">
                    Paid Holidays: {payroll.paidHolidayDays}
                  </span>
                )}
              </div>

              {/* Date-wise Attendance Breakdown Table */}
              <div className="border border-slate-200 rounded-2xl overflow-hidden">
                <div className="px-4 py-3 bg-slate-50 border-b border-slate-200 flex items-center justify-between">
                  <h4 className="text-xs font-black uppercase tracking-wider text-slate-700 flex items-center gap-1.5">
                    <Calendar className="w-3.5 h-3.5 text-amber-600" />
                    <span>Date-Wise Attendance &amp; OT Snapshot</span>
                  </h4>
                  <span className="text-[11px] text-slate-500">
                    Present: {payroll.presentDays} • Absent: {payroll.absentDays} • Leave: {payroll.leaveDays} • Half Day: {payroll.halfDayCount} • OT: {payroll.totalOt}
                  </span>
                </div>
                <div className="overflow-x-auto max-h-80">
                  <table className="w-full text-left border-collapse text-xs">
                    <thead className="sticky top-0 bg-slate-100 text-[10px] font-black uppercase tracking-wider text-slate-600 border-b border-slate-200">
                      <tr>
                        <th className="py-2.5 px-4">Date</th>
                        <th className="py-2.5 px-3">Day</th>
                        <th className="py-2.5 px-4">Status</th>
                        <th className="py-2.5 px-3 text-center">OT</th>
                        <th className="py-2.5 px-4">Remarks</th>
                        <th className="py-2.5 px-4">Supervisor</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-100">
                      {(payroll.dailyBreakdown || []).map((day) => {
                        const attCfg = ATTENDANCE_STATUS_CONFIG[day.status]
                        const extraCfg = BREAKDOWN_EXTRA_STATUS[day.status]
                        const label = attCfg?.label || extraCfg?.label || day.status
                        const badgeCls = attCfg?.badgeClass || extraCfg?.cls || 'bg-slate-100 text-slate-700'
                        return (
                          <tr key={day.date} className="hover:bg-slate-50/70">
                            <td className="py-2 px-4 font-semibold text-slate-800 whitespace-nowrap">
                              {formatDisplayDate(day.date)}
                            </td>
                            <td className="py-2 px-3 text-slate-500">{day.dayOfWeek}</td>
                            <td className="py-2 px-4">
                              <span className={`inline-flex px-2 py-0.5 rounded-full text-[10px] font-bold border ${badgeCls}`}>
                                {label}
                              </span>
                            </td>
                            <td className="py-2 px-3 text-center">
                              {day.overtimeCount === 1 ? (
                                <span className="inline-flex px-2 py-0.5 rounded-full text-[10px] font-black bg-amber-50 text-amber-800 border border-amber-200">
                                  1 (Full OT)
                                </span>
                              ) : (
                                <span className="text-slate-400">0</span>
                              )}
                            </td>
                            <td className="py-2 px-4 text-slate-600 max-w-[200px] truncate">
                              {day.remarks || '—'}
                            </td>
                            <td className="py-2 px-4 text-slate-600">
                              <span className="inline-flex items-center gap-1">
                                {day.supervisorName || '—'}
                                {day.locked && day.status !== 'BEFORE_JOINING' && day.status !== 'FUTURE' && (
                                  <Lock className="w-3 h-3 text-slate-400" />
                                )}
                              </span>
                            </td>
                          </tr>
                        )
                      })}
                    </tbody>
                  </table>
                </div>
              </div>
            </>
          ) : null}
        </div>
      </div>
    </div>
  )
}

export default PayrollDetailsModal
