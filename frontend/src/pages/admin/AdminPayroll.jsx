import React, { useState, useEffect, useCallback, useMemo } from 'react'
import {
  IndianRupee,
  Calculator,
  FileSpreadsheet,
  FileDown,
  Search,
  CheckCircle2,
  AlertCircle,
  AlertTriangle,
  Loader2,
  RefreshCw,
  Eye,
  CreditCard,
  ShieldCheck,
  Users,
  Clock,
  Sliders,
  X,
  RotateCcw,
} from 'lucide-react'
import Button from '../../components/common/Button'
import PayrollDetailsModal from '../../components/admin/PayrollDetailsModal'
import PayrollPolicyModal from '../../components/admin/PayrollPolicyModal'
import SalaryConfigModal from '../../components/admin/SalaryConfigModal'
import {
  adminGuardsApi,
  adminPayrollApi,
  adminSupervisorsApi,
} from '../../services/api'
import { getTodayIstDateString } from '../../utils/attendance'
import { formatDaysCount, formatInr } from '../../utils/currency'

const PAYROLL_STATUS_STYLES = {
  DRAFT: 'bg-amber-50 text-amber-900 border-amber-300',
  APPROVED: 'bg-blue-50 text-blue-900 border-blue-300',
  PAID: 'bg-emerald-50 text-emerald-900 border-emerald-300',
}

const MONTH_NAMES = [
  'January', 'February', 'March', 'April', 'May', 'June',
  'July', 'August', 'September', 'October', 'November', 'December',
]

export const AdminPayroll = () => {
  const istToday = getTodayIstDateString()
  const [selectedYear, setSelectedYear] = useState(Number(istToday.slice(0, 4)))
  const [selectedMonth, setSelectedMonth] = useState(Number(istToday.slice(5, 7)))

  const [employeeNameFilter, setEmployeeNameFilter] = useState('')
  const [employeeIdFilter, setEmployeeIdFilter] = useState('')
  const [supervisorFilter, setSupervisorFilter] = useState('')
  const [siteFilter, setSiteFilter] = useState('')
  const [statusFilter, setStatusFilter] = useState('ALL')

  const [supervisors, setSupervisors] = useState([])
  const [sites, setSites] = useState([])
  const [payrollData, setPayrollData] = useState(null)
  const [loading, setLoading] = useState(true)
  const [generating, setGenerating] = useState(false)
  const [exportingFormat, setExportingFormat] = useState('')
  const [error, setError] = useState('')
  const [successMessage, setSuccessMessage] = useState('')

  // Modals
  const [policyModalOpen, setPolicyModalOpen] = useState(false)
  const [salaryModalOpen, setSalaryModalOpen] = useState(false)
  const [detailPayroll, setDetailPayroll] = useState(null)
  const [detailLoading, setDetailLoading] = useState(false)
  const [downloadingSlipId, setDownloadingSlipId] = useState(null)
  const [recalculatingId, setRecalculatingId] = useState(null)

  // Approve dialog
  const [approveTarget, setApproveTarget] = useState(null)
  const [ackIncomplete, setAckIncomplete] = useState(false)
  const [reviewNotes, setReviewNotes] = useState('')
  const [approving, setApproving] = useState(false)

  // Mark Paid dialog
  const [paidTarget, setPaidTarget] = useState(null)
  const [paymentDate, setPaymentDate] = useState(istToday)
  const [paymentMethod, setPaymentMethod] = useState('BANK_TRANSFER')
  const [paymentReference, setPaymentReference] = useState('')
  const [paymentNotes, setPaymentNotes] = useState('')
  const [markingPaid, setMarkingPaid] = useState(false)

  useEffect(() => {
    const loadMetadata = async () => {
      try {
        const [sups, guards] = await Promise.all([
          adminSupervisorsApi.getAllSupervisors(),
          adminGuardsApi.getAllGuards(),
        ])
        setSupervisors(Array.isArray(sups) ? sups : [])
        const siteSet = new Set()
        if (Array.isArray(guards)) {
          guards.forEach((g) => {
            if (g.deploymentSite) siteSet.add(g.deploymentSite)
          })
        }
        setSites(Array.from(siteSet).sort((a, b) => a.localeCompare(b)))
      } catch {
        // Non-blocking filter metadata load
      }
    }
    loadMetadata()
  }, [])

  const fetchPayroll = useCallback(async () => {
    setLoading(true)
    setError('')
    try {
      const data = await adminPayrollApi.getMonthlyPayroll({
        year: selectedYear,
        month: selectedMonth,
        employeeName: employeeNameFilter.trim() || undefined,
        employeeId: employeeIdFilter.trim() || undefined,
        supervisorId: supervisorFilter || undefined,
        site: siteFilter || undefined,
        status: statusFilter !== 'ALL' ? statusFilter : undefined,
      })
      setPayrollData(data)
    } catch (err) {
      setError(err.message || 'Failed to load monthly payroll data.')
    } finally {
      setLoading(false)
    }
  }, [
    selectedYear,
    selectedMonth,
    employeeNameFilter,
    employeeIdFilter,
    supervisorFilter,
    siteFilter,
    statusFilter,
  ])

  useEffect(() => {
    fetchPayroll()
  }, [fetchPayroll])

  useEffect(() => {
    if (!successMessage) return
    const timer = setTimeout(() => setSuccessMessage(''), 5000)
    return () => clearTimeout(timer)
  }, [successMessage])

  const yearOptions = useMemo(() => {
    const curr = Number(istToday.slice(0, 4))
    return [curr - 2, curr - 1, curr, curr + 1]
  }, [istToday])

  const handleGeneratePayroll = async () => {
    setGenerating(true)
    setError('')
    setSuccessMessage('')
    try {
      const res = await adminPayrollApi.generateMonthlyPayroll({
        year: selectedYear,
        month: selectedMonth,
      })
      setSuccessMessage(res.message || 'Payroll calculated cleanly.')
      await fetchPayroll()
    } catch (err) {
      setError(err.message || 'Failed to calculate monthly payroll.')
    } finally {
      setGenerating(false)
    }
  }

  const handleSavePolicy = async (payload) => {
    await adminPayrollApi.configurePolicy(payload)
    setSuccessMessage('Payroll policy confirmed and saved.')
    await fetchPayroll()
  }

  const handleViewDetails = async (row) => {
    setDetailPayroll(row)
    setDetailLoading(true)
    try {
      const full = await adminPayrollApi.getPayrollDetails(row.id)
      setDetailPayroll(full)
    } catch (err) {
      setError(err.message || 'Failed to load full payroll details.')
    } finally {
      setDetailLoading(false)
    }
  }

  const handleRecalculateDraft = async (row) => {
    setRecalculatingId(row.id)
    setError('')
    try {
      await adminPayrollApi.recalculateDraft(row.id)
      setSuccessMessage(`Recalculated DRAFT payroll for ${row.guardName}.`)
      await fetchPayroll()
    } catch (err) {
      setError(err.message || 'Failed to recalculate draft payroll.')
    } finally {
      setRecalculatingId(null)
    }
  }

  const openApproveDialog = (row) => {
    setApproveTarget(row)
    setAckIncomplete(false)
    setReviewNotes('')
  }

  const handleApproveConfirm = async (e) => {
    e.preventDefault()
    if (!approveTarget) return
    if (approveTarget.incompleteAttendance && !ackIncomplete) {
      setError('Please acknowledge the incomplete attendance review before approving.')
      return
    }
    setApproving(true)
    setError('')
    try {
      await adminPayrollApi.approvePayroll(approveTarget.id, {
        acknowledgeIncompleteAttendance: ackIncomplete,
        reviewNotes: reviewNotes.trim() || null,
      })
      setSuccessMessage(`Approved payroll snapshot for ${approveTarget.guardName} (${approveTarget.monthName}).`)
      setApproveTarget(null)
      await fetchPayroll()
    } catch (err) {
      setError(err.message || 'Failed to approve payroll.')
    } finally {
      setApproving(false)
    }
  }

  const openMarkPaidDialog = (row) => {
    setPaidTarget(row)
    setPaymentDate(istToday)
    setPaymentMethod('BANK_TRANSFER')
    setPaymentReference('')
    setPaymentNotes('')
  }

  const handleMarkPaidSubmit = async (e) => {
    e.preventDefault()
    if (!paidTarget) return
    if (!paymentReference.trim()) {
      setError('Payment reference number is required.')
      return
    }
    setMarkingPaid(true)
    setError('')
    try {
      await adminPayrollApi.markPayrollPaid(paidTarget.id, {
        paymentDate,
        paymentMethod,
        paymentReferenceNumber: paymentReference.trim(),
        paymentNotes: paymentNotes.trim() || null,
      })
      setSuccessMessage(`Recorded payment for ${paidTarget.guardName} (Ref: ${paymentReference.trim()}).`)
      setPaidTarget(null)
      await fetchPayroll()
    } catch (err) {
      setError(err.message || 'Failed to record payroll payment.')
    } finally {
      setMarkingPaid(false)
    }
  }

  const handleDownloadSlip = async (row) => {
    setDownloadingSlipId(row.id)
    setError('')
    try {
      await adminPayrollApi.downloadSalarySlipPdf(
        row.id,
        `salary_slip_${row.employeeId}_${row.payrollYear}_${String(row.payrollMonth).padStart(2, '0')}.pdf`
      )
    } catch (err) {
      setError(err.message || 'Failed to download PDF salary slip.')
    } finally {
      setDownloadingSlipId(null)
    }
  }

  const handleExport = async (format) => {
    setExportingFormat(format)
    setError('')
    try {
      await adminPayrollApi.exportMonthlyPayroll({
        format,
        year: selectedYear,
        month: selectedMonth,
        employeeName: employeeNameFilter.trim() || undefined,
        employeeId: employeeIdFilter.trim() || undefined,
        supervisorId: supervisorFilter || undefined,
        site: siteFilter || undefined,
        status: statusFilter !== 'ALL' ? statusFilter : undefined,
      })
    } catch (err) {
      setError(err.message || `Failed to export ${format.toUpperCase()} payroll report.`)
    } finally {
      setExportingFormat('')
    }
  }

  const summary = payrollData?.summary
  const rows = payrollData?.payrolls || []
  const policyConfigured = payrollData?.policyConfigured

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-4 pb-4 border-b border-slate-200">
        <div>
          <h1 className="text-2xl font-black text-slate-900 tracking-tight">
            Payroll &amp; Overtime Management
          </h1>
          <p className="text-xs sm:text-sm text-slate-500 mt-1">
            Admin-only salary calculation, 30-day divisor OT payroll, approval locking, PDF slips, and monthly exports.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <Button
            type="button"
            variant={policyConfigured ? 'outline' : 'primary'}
            size="sm"
            onClick={() => setPolicyModalOpen(true)}
          >
            <Sliders className="w-3.5 h-3.5" />
            <span>{policyConfigured ? 'Payroll Policy' : 'Configure Policy'}</span>
          </Button>

          <Button
            type="button"
            variant="outline"
            size="sm"
            onClick={() => setSalaryModalOpen(true)}
          >
            <IndianRupee className="w-3.5 h-3.5" />
            <span>Employee Salaries</span>
          </Button>

          <Button
            type="button"
            variant="secondary"
            size="sm"
            onClick={handleGeneratePayroll}
            disabled={generating}
          >
            {generating ? (
              <Loader2 className="w-3.5 h-3.5 animate-spin" />
            ) : (
              <Calculator className="w-3.5 h-3.5" />
            )}
            <span>Calculate / Refresh Drafts</span>
          </Button>

          <Button
            type="button"
            variant="outline"
            size="sm"
            onClick={() => handleExport('xlsx')}
            disabled={exportingFormat === 'xlsx'}
          >
            <FileSpreadsheet className="w-3.5 h-3.5 text-emerald-700" />
            <span>{exportingFormat === 'xlsx' ? 'Exporting...' : 'Excel (.xlsx)'}</span>
          </Button>

          <Button
            type="button"
            variant="outline"
            size="sm"
            onClick={() => handleExport('csv')}
            disabled={exportingFormat === 'csv'}
          >
            <FileDown className="w-3.5 h-3.5 text-blue-700" />
            <span>{exportingFormat === 'csv' ? 'Exporting...' : 'CSV'}</span>
          </Button>

          <Button type="button" variant="outline" size="sm" onClick={fetchPayroll} disabled={loading}>
            <RefreshCw className={`w-3.5 h-3.5 ${loading ? 'animate-spin' : ''}`} />
          </Button>
        </div>
      </div>

      {/* Policy & Data Banners */}
      {payrollData && !policyConfigured && (
        <div className="p-4 rounded-2xl bg-amber-50 border border-amber-300 text-amber-950 text-xs flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div className="flex items-start gap-2.5">
            <ShieldCheck className="w-5 h-5 text-amber-600 shrink-0 mt-0.5" />
            <div>
              <p className="font-black">Payroll Policy Confirmation Required Before Final Approval</p>
              <p className="mt-0.5">
                Review and confirm leave pay factor, half-day factor, paid holidays, and overtime rules before approving any payroll record.
              </p>
            </div>
          </div>
          <Button type="button" variant="primary" size="sm" onClick={() => setPolicyModalOpen(true)}>
            Configure &amp; Confirm Policy
          </Button>
        </div>
      )}

      {payrollData?.guardsWithoutSalary?.length > 0 && (
        <div className="p-4 rounded-2xl bg-slate-100 border border-slate-300 text-slate-800 text-xs flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div className="flex items-start gap-2.5">
            <AlertTriangle className="w-4 h-4 text-amber-600 shrink-0 mt-0.5" />
            <div>
              <p className="font-bold">
                {payrollData.guardsWithoutSalary.length} active guard(s) do not have a monthly salary configured for {payrollData.monthName}:
              </p>
              <p className="text-slate-600 mt-0.5">
                {payrollData.guardsWithoutSalary.slice(0, 6).join(', ')}
                {payrollData.guardsWithoutSalary.length > 6 ? ' ...' : ''}
              </p>
            </div>
          </div>
          <Button type="button" variant="outline" size="sm" onClick={() => setSalaryModalOpen(true)}>
            Set Guard Salaries
          </Button>
        </div>
      )}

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

      {/* 6 Summary Cards */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-6 gap-4">
        <div className="bg-white rounded-2xl p-4 border border-slate-200 shadow-xs">
          <p className="text-[10px] font-bold uppercase tracking-wider text-slate-500 flex items-center justify-between">
            <span>Total Employees</span>
            <Users className="w-3.5 h-3.5 text-slate-400" />
          </p>
          <p className="text-2xl font-black text-slate-900 mt-1">{summary?.totalEmployees ?? 0}</p>
        </div>

        <div className="bg-white rounded-2xl p-4 border border-slate-200 shadow-xs">
          <p className="text-[10px] font-bold uppercase tracking-wider text-slate-500 flex items-center justify-between">
            <span>Total Working Days</span>
            <Clock className="w-3.5 h-3.5 text-blue-500" />
          </p>
          <p className="text-2xl font-black text-slate-900 mt-1">
            {formatDaysCount(summary?.totalWorkingDays ?? 0)}
          </p>
        </div>

        <div className="bg-white rounded-2xl p-4 border border-slate-200 shadow-xs">
          <p className="text-[10px] font-bold uppercase tracking-wider text-slate-500">
            Total Overtime
          </p>
          <p className="text-2xl font-black text-amber-600 mt-1">{summary?.totalOvertime ?? 0}</p>
        </div>

        <div className="bg-white rounded-2xl p-4 border border-slate-200 shadow-xs">
          <p className="text-[10px] font-bold uppercase tracking-wider text-slate-500">
            Total Salary Payable
          </p>
          <p className="text-lg sm:text-xl font-black text-[#0a192f] mt-1">
            {formatInr(summary?.totalSalaryPayable ?? 0)}
          </p>
        </div>

        <div className="bg-white rounded-2xl p-4 border border-slate-200 shadow-xs">
          <p className="text-[10px] font-bold uppercase tracking-wider text-slate-500">
            Total Salary Paid
          </p>
          <p className="text-lg sm:text-xl font-black text-emerald-600 mt-1">
            {formatInr(summary?.totalSalaryPaid ?? 0)}
          </p>
        </div>

        <div className="bg-white rounded-2xl p-4 border border-slate-200 shadow-xs">
          <p className="text-[10px] font-bold uppercase tracking-wider text-slate-500">
            Pending Salary Amount
          </p>
          <p className="text-lg sm:text-xl font-black text-rose-600 mt-1">
            {formatInr(summary?.pendingSalaryAmount ?? 0)}
          </p>
        </div>
      </div>

      {/* Filters */}
      <div className="bg-white rounded-2xl border border-slate-200 p-4 shadow-sm space-y-3">
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-7 gap-3">
          <div>
            <label className="block text-[10px] font-bold uppercase text-slate-500 mb-1">Month</label>
            <select
              value={selectedMonth}
              onChange={(e) => setSelectedMonth(Number(e.target.value))}
              className="w-full px-3 py-2 rounded-xl bg-slate-50 border border-slate-200 text-xs font-semibold"
            >
              {MONTH_NAMES.map((name, idx) => (
                <option key={name} value={idx + 1}>
                  {name}
                </option>
              ))}
            </select>
          </div>

          <div>
            <label className="block text-[10px] font-bold uppercase text-slate-500 mb-1">Year</label>
            <select
              value={selectedYear}
              onChange={(e) => setSelectedYear(Number(e.target.value))}
              className="w-full px-3 py-2 rounded-xl bg-slate-50 border border-slate-200 text-xs font-semibold"
            >
              {yearOptions.map((y) => (
                <option key={y} value={y}>
                  {y}
                </option>
              ))}
            </select>
          </div>

          <div>
            <label className="block text-[10px] font-bold uppercase text-slate-500 mb-1">
              Employee Name
            </label>
            <div className="relative">
              <Search className="w-3.5 h-3.5 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
              <input
                type="text"
                value={employeeNameFilter}
                onChange={(e) => setEmployeeNameFilter(e.target.value)}
                placeholder="Search name..."
                className="w-full pl-8 pr-2.5 py-2 rounded-xl bg-slate-50 border border-slate-200 text-xs"
              />
            </div>
          </div>

          <div>
            <label className="block text-[10px] font-bold uppercase text-slate-500 mb-1">
              Employee ID
            </label>
            <input
              type="text"
              value={employeeIdFilter}
              onChange={(e) => setEmployeeIdFilter(e.target.value)}
              placeholder="e.g. BSS-G-"
              className="w-full px-3 py-2 rounded-xl bg-slate-50 border border-slate-200 text-xs font-mono"
            />
          </div>

          <div>
            <label className="block text-[10px] font-bold uppercase text-slate-500 mb-1">Supervisor</label>
            <select
              value={supervisorFilter}
              onChange={(e) => setSupervisorFilter(e.target.value)}
              className="w-full px-3 py-2 rounded-xl bg-slate-50 border border-slate-200 text-xs"
            >
              <option value="">All Supervisors</option>
              <option value="0">Unassigned</option>
              {supervisors.map((s) => (
                <option key={s.id} value={String(s.id)}>
                  {s.fullName}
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
              className="w-full px-3 py-2 rounded-xl bg-slate-50 border border-slate-200 text-xs"
            >
              <option value="">All Sites</option>
              {sites.map((site) => (
                <option key={site} value={site}>
                  {site}
                </option>
              ))}
            </select>
          </div>

          <div>
            <label className="block text-[10px] font-bold uppercase text-slate-500 mb-1">
              Payment Status
            </label>
            <select
              value={statusFilter}
              onChange={(e) => setStatusFilter(e.target.value)}
              className="w-full px-3 py-2 rounded-xl bg-slate-50 border border-slate-200 text-xs font-semibold"
            >
              <option value="ALL">All Statuses</option>
              <option value="DRAFT">Draft</option>
              <option value="APPROVED">Approved</option>
              <option value="PAID">Paid</option>
            </select>
          </div>
        </div>
      </div>

      {/* Payroll Table */}
      <div className="bg-white rounded-3xl border border-slate-200 shadow-sm overflow-hidden">
        {loading ? (
          <div className="py-16 flex flex-col items-center justify-center gap-3">
            <Loader2 className="w-8 h-8 text-amber-500 animate-spin" />
            <p className="text-xs font-bold uppercase tracking-wider text-slate-500">
              Loading Monthly Payroll Sheet...
            </p>
          </div>
        ) : rows.length === 0 ? (
          <div className="py-16 px-6 text-center space-y-3">
            <IndianRupee className="w-10 h-10 text-slate-300 mx-auto" />
            <h3 className="text-base font-bold text-slate-900">
              No Payroll Records Found for {MONTH_NAMES[selectedMonth - 1]} {selectedYear}
            </h3>
            <p className="text-xs text-slate-500 max-w-md mx-auto">
              Ensure employee monthly salaries are configured and click &quot;Calculate / Refresh Drafts&quot; to generate monthly payroll from attendance and OT entries.
            </p>
            <div className="flex justify-center gap-2 pt-2">
              <Button type="button" variant="outline" size="sm" onClick={() => setSalaryModalOpen(true)}>
                Set Employee Salaries
              </Button>
              <Button type="button" variant="primary" size="sm" onClick={handleGeneratePayroll} disabled={generating}>
                Calculate Payroll
              </Button>
            </div>
          </div>
        ) : (
          <>
          <div className="hidden lg:block overflow-x-auto">
            <table className="w-full text-left border-collapse">
              <thead>
                <tr className="bg-[#0a192f] text-white text-[10px] font-black uppercase tracking-wider whitespace-nowrap">
                  <th className="py-3.5 px-3">Employee ID</th>
                  <th className="py-3.5 px-3">Employee Name</th>
                  <th className="py-3.5 px-3">Deployment Site</th>
                  <th className="py-3.5 px-3">Supervisor Name</th>
                  <th className="py-3.5 px-3 text-right">Monthly Salary</th>
                  <th className="py-3.5 px-3 text-right">Per Day Salary</th>
                  <th className="py-3.5 px-2.5 text-center">Present</th>
                  <th className="py-3.5 px-2.5 text-center">Absent</th>
                  <th className="py-3.5 px-2.5 text-center">Leave</th>
                  <th className="py-3.5 px-2.5 text-center">Total OT</th>
                  <th className="py-3.5 px-3 text-center">Total Payable Days</th>
                  <th className="py-3.5 px-3 text-right">Working Salary</th>
                  <th className="py-3.5 px-3 text-right">OT Amount</th>
                  <th className="py-3.5 px-3 text-right">Total Earned Salary</th>
                  <th className="py-3.5 px-3">Payment Status</th>
                  <th className="py-3.5 px-3 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-200 text-xs">
                {rows.map((p) => {
                  const statusStyle = PAYROLL_STATUS_STYLES[p.status] || PAYROLL_STATUS_STYLES.DRAFT
                  return (
                    <tr key={p.id} className="hover:bg-slate-50/70">
                      <td className="py-3 px-3 font-mono font-bold text-slate-800 whitespace-nowrap">
                        {p.employeeId}
                      </td>
                      <td className="py-3 px-3 font-bold text-slate-900 whitespace-nowrap">
                        {p.guardName}
                      </td>
                      <td className="py-3 px-3 text-slate-700">{p.deploymentSite}</td>
                      <td className="py-3 px-3 text-slate-600">{p.supervisorName || 'Unassigned'}</td>
                      <td className="py-3 px-3 text-right font-semibold text-slate-900 whitespace-nowrap">
                        {formatInr(p.monthlySalary)}
                      </td>
                      <td className="py-3 px-3 text-right text-slate-700 whitespace-nowrap">
                        {formatInr(p.perDaySalary)}
                      </td>
                      <td className="py-3 px-2.5 text-center font-bold text-emerald-700">
                        {p.presentDays}
                        {p.halfDayCount > 0 && (
                          <span className="block text-[10px] text-amber-700">+{p.halfDayCount}H</span>
                        )}
                      </td>
                      <td className="py-3 px-2.5 text-center font-bold text-rose-700">{p.absentDays}</td>
                      <td className="py-3 px-2.5 text-center font-bold text-blue-700">{p.leaveDays}</td>
                      <td className="py-3 px-2.5 text-center font-black text-amber-700">{p.totalOt}</td>
                      <td className="py-3 px-3 text-center font-black text-slate-900">
                        {formatDaysCount(p.totalPayableDays)}
                      </td>
                      <td className="py-3 px-3 text-right font-semibold text-slate-900 whitespace-nowrap">
                        {formatInr(p.workingSalary)}
                      </td>
                      <td className="py-3 px-3 text-right font-semibold text-amber-700 whitespace-nowrap">
                        {formatInr(p.otAmount)}
                      </td>
                      <td className="py-3 px-3 text-right font-black text-[#0a192f] whitespace-nowrap">
                        {formatInr(p.totalEarnedSalary)}
                      </td>
                      <td className="py-3 px-3 whitespace-nowrap">
                        <div className="flex flex-col items-start gap-1">
                          <span className={`inline-flex px-2.5 py-0.5 rounded-full text-[10px] font-black border ${statusStyle}`}>
                            {p.status}
                          </span>
                          {p.incompleteAttendance && (
                            <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded-full text-[9px] font-bold bg-amber-100 text-amber-900 border border-amber-300">
                              <AlertTriangle className="w-2.5 h-2.5" />
                              {p.missingAttendanceDays} Missing
                            </span>
                          )}
                          {p.paymentReferenceNumber && (
                            <span className="text-[10px] font-mono text-slate-500">
                              Ref: {p.paymentReferenceNumber}
                            </span>
                          )}
                        </div>
                      </td>
                      <td className="py-3 px-3 text-right whitespace-nowrap">
                        <div className="inline-flex items-center gap-1">
                          <button
                            type="button"
                            onClick={() => handleViewDetails(p)}
                            title="View Details"
                            className="inline-flex items-center gap-1 px-2 py-1.5 rounded-lg border border-slate-200 hover:bg-slate-100 text-slate-700 font-bold cursor-pointer"
                          >
                            <Eye className="w-3.5 h-3.5" />
                            <span>View Details</span>
                          </button>

                          {p.status === 'DRAFT' && (
                            <>
                              <button
                                type="button"
                                disabled={recalculatingId === p.id}
                                onClick={() => handleRecalculateDraft(p)}
                                title="Recalculate Draft"
                                className="inline-flex items-center gap-1 px-2 py-1.5 rounded-lg border border-slate-200 hover:bg-amber-50 text-slate-700 font-bold cursor-pointer"
                              >
                                <RotateCcw className={`w-3.5 h-3.5 ${recalculatingId === p.id ? 'animate-spin' : ''}`} />
                              </button>
                              <button
                                type="button"
                                onClick={() => openApproveDialog(p)}
                                className="px-2.5 py-1.5 rounded-lg bg-[#0a192f] text-amber-400 hover:bg-slate-800 font-bold cursor-pointer"
                              >
                                Approve
                              </button>
                            </>
                          )}

                          {p.status === 'APPROVED' && (
                            <button
                              type="button"
                              onClick={() => openMarkPaidDialog(p)}
                              className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg bg-emerald-600 text-white hover:bg-emerald-700 font-bold cursor-pointer"
                            >
                              <CreditCard className="w-3.5 h-3.5" />
                              <span>Mark Paid</span>
                            </button>
                          )}

                          <button
                            type="button"
                            disabled={downloadingSlipId === p.id}
                            onClick={() => handleDownloadSlip(p)}
                            title="Download PDF Salary Slip"
                            className="inline-flex items-center gap-1 px-2 py-1.5 rounded-lg border border-slate-200 hover:bg-slate-100 text-slate-700 font-bold cursor-pointer"
                          >
                            <FileDown className="w-3.5 h-3.5 text-rose-600" />
                            <span>Slip</span>
                          </button>
                        </div>
                      </td>
                    </tr>
                  )
                })}
              </tbody>
            </table>
          </div>

          {/* Mobile / Tablet Responsive Cards */}
          <div className="lg:hidden divide-y divide-slate-200">
            {rows.map((p) => {
              const statusStyle = PAYROLL_STATUS_STYLES[p.status] || PAYROLL_STATUS_STYLES.DRAFT
              return (
                <div key={p.id} className="p-4 space-y-3 text-xs">
                  <div className="flex items-start justify-between gap-2">
                    <div>
                      <p className="font-black text-slate-900 text-sm">{p.guardName}</p>
                      <p className="font-mono text-slate-500">{p.employeeId} • {p.deploymentSite}</p>
                      <p className="text-slate-500">Supervisor: {p.supervisorName || 'Unassigned'}</p>
                    </div>
                    <div className="flex flex-col items-end gap-1">
                      <span className={`px-2.5 py-0.5 rounded-full text-[10px] font-black border ${statusStyle}`}>
                        {p.status}
                      </span>
                      {p.incompleteAttendance && (
                        <span className="px-2 py-0.5 rounded-full text-[9px] font-bold bg-amber-100 text-amber-900 border border-amber-300">
                          {p.missingAttendanceDays} Missing
                        </span>
                      )}
                    </div>
                  </div>

                  <div className="grid grid-cols-2 gap-2 p-3 rounded-xl bg-slate-50 border border-slate-200">
                    <div>
                      <p className="text-[10px] text-slate-500 uppercase font-bold">Monthly / Per Day</p>
                      <p className="font-bold text-slate-900">
                        {formatInr(p.monthlySalary)} <span className="text-slate-500">({formatInr(p.perDaySalary)}/d)</span>
                      </p>
                    </div>
                    <div>
                      <p className="text-[10px] text-slate-500 uppercase font-bold">Days &amp; OT</p>
                      <p className="font-bold text-slate-900">
                        P:{p.presentDays} A:{p.absentDays} L:{p.leaveDays} OT:{p.totalOt} ({formatDaysCount(p.totalPayableDays)}d)
                      </p>
                    </div>
                    <div>
                      <p className="text-[10px] text-slate-500 uppercase font-bold">Working + OT</p>
                      <p className="font-semibold text-slate-800">
                        {formatInr(p.workingSalary)} + {formatInr(p.otAmount)}
                      </p>
                    </div>
                    <div>
                      <p className="text-[10px] text-slate-500 uppercase font-bold">Total Earned</p>
                      <p className="font-black text-[#0a192f] text-sm">{formatInr(p.totalEarnedSalary)}</p>
                    </div>
                  </div>

                  <div className="flex flex-wrap gap-2">
                    <button
                      type="button"
                      onClick={() => handleViewDetails(p)}
                      className="flex-1 py-1.5 px-2.5 rounded-lg border border-slate-200 font-bold text-slate-700"
                    >
                      View Details
                    </button>
                    {p.status === 'DRAFT' && (
                      <button
                        type="button"
                        onClick={() => openApproveDialog(p)}
                        className="py-1.5 px-3 rounded-lg bg-[#0a192f] text-amber-400 font-bold"
                      >
                        Approve
                      </button>
                    )}
                    {p.status === 'APPROVED' && (
                      <button
                        type="button"
                        onClick={() => openMarkPaidDialog(p)}
                        className="py-1.5 px-3 rounded-lg bg-emerald-600 text-white font-bold"
                      >
                        Mark Paid
                      </button>
                    )}
                    <button
                      type="button"
                      disabled={downloadingSlipId === p.id}
                      onClick={() => handleDownloadSlip(p)}
                      className="py-1.5 px-2.5 rounded-lg border border-slate-200 font-bold text-slate-700"
                    >
                      PDF Slip
                    </button>
                  </div>
                </div>
              )
            })}
          </div>
          </>
        )}
      </div>

      {/* View Details Modal */}
      <PayrollDetailsModal
        payroll={detailPayroll}
        loading={detailLoading}
        onClose={() => setDetailPayroll(null)}
        onDownloadPdf={handleDownloadSlip}
        downloadingPdf={detailPayroll && downloadingSlipId === detailPayroll.id}
      />

      {/* Policy Modal */}
      <PayrollPolicyModal
        isOpen={policyModalOpen}
        policy={payrollData?.policy}
        onClose={() => setPolicyModalOpen(false)}
        onSaved={handleSavePolicy}
      />

      {/* Guard Salaries Modal */}
      <SalaryConfigModal
        isOpen={salaryModalOpen}
        onClose={() => setSalaryModalOpen(false)}
        onSalaryUpdated={fetchPayroll}
      />

      {/* Approve Confirmation Dialog */}
      {approveTarget && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-950/75 backdrop-blur-xs">
          <div className="bg-white rounded-3xl max-w-md w-full border border-slate-200 shadow-2xl overflow-hidden">
            <div className="px-6 py-4 bg-[#0a192f] text-white flex items-center justify-between">
              <h3 className="text-base font-black">Confirm Payroll Approval</h3>
              <button type="button" onClick={() => setApproveTarget(null)} className="text-slate-300 hover:text-white">
                <X className="w-5 h-5" />
              </button>
            </div>
            <form onSubmit={handleApproveConfirm} className="p-6 space-y-4 text-xs">
              <div className="p-3.5 rounded-xl bg-slate-50 border border-slate-200 space-y-1">
                <p className="font-black text-slate-900 text-sm">
                  {approveTarget.guardName} ({approveTarget.employeeId})
                </p>
                <p className="text-slate-600">{approveTarget.monthName} • {approveTarget.deploymentSite}</p>
                <p className="font-black text-emerald-700 text-base pt-1">
                  Total Earned Salary: {formatInr(approveTarget.totalEarnedSalary)}
                </p>
                <p className="text-slate-500">
                  Once approved, attendance and salary snapshots are permanently locked.
                </p>
              </div>

              {approveTarget.incompleteAttendance && (
                <label className="flex items-start gap-2.5 p-3 rounded-xl bg-amber-50 border border-amber-300 text-amber-950 cursor-pointer">
                  <input
                    type="checkbox"
                    checked={ackIncomplete}
                    onChange={(e) => setAckIncomplete(e.target.checked)}
                    className="mt-0.5 rounded border-amber-400 text-amber-600"
                  />
                  <span>
                    <strong>Incomplete attendance review:</strong> {approveTarget.missingAttendanceDays} expected day(s) have missing attendance records. I confirm I reviewed this payroll prior to approval.
                  </span>
                </label>
              )}

              <div>
                <label className="block font-bold uppercase text-slate-700 mb-1">
                  Approval Review Notes (Optional)
                </label>
                <textarea
                  rows={2}
                  value={reviewNotes}
                  onChange={(e) => setReviewNotes(e.target.value)}
                  maxLength={500}
                  className="w-full px-3 py-2 rounded-xl bg-slate-50 border border-slate-300 text-xs"
                />
              </div>

              <div className="flex justify-end gap-2 pt-2">
                <Button type="button" variant="ghost" size="sm" onClick={() => setApproveTarget(null)}>
                  Cancel
                </Button>
                <Button type="submit" variant="primary" size="sm" disabled={approving}>
                  {approving && <Loader2 className="w-3.5 h-3.5 animate-spin" />}
                  <span>Lock &amp; Approve Salary</span>
                </Button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Mark Paid Record Dialog */}
      {paidTarget && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-950/75 backdrop-blur-xs">
          <div className="bg-white rounded-3xl max-w-md w-full border border-slate-200 shadow-2xl overflow-hidden">
            <div className="px-6 py-4 bg-[#0a192f] text-white flex items-center justify-between">
              <h3 className="text-base font-black">Record Salary Payment</h3>
              <button type="button" onClick={() => setPaidTarget(null)} className="text-slate-300 hover:text-white">
                <X className="w-5 h-5" />
              </button>
            </div>
            <form onSubmit={handleMarkPaidSubmit} className="p-6 space-y-4 text-xs">
              <div className="p-3.5 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-950">
                <p className="font-black text-sm">{paidTarget.guardName} ({paidTarget.employeeId})</p>
                <p className="font-bold text-base mt-1">{formatInr(paidTarget.totalEarnedSalary)}</p>
                <p className="text-[11px] text-emerald-800 mt-1">
                  Record-keeping operation only. No automated bank transfer is initiated.
                </p>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <label className="block font-bold uppercase text-slate-700 mb-1">
                    Payment Date *
                  </label>
                  <input
                    type="date"
                    required
                    value={paymentDate}
                    onChange={(e) => setPaymentDate(e.target.value)}
                    className="w-full px-3 py-2 rounded-xl bg-slate-50 border border-slate-300 text-xs font-semibold"
                  />
                </div>
                <div>
                  <label className="block font-bold uppercase text-slate-700 mb-1">
                    Payment Method *
                  </label>
                  <select
                    value={paymentMethod}
                    onChange={(e) => setPaymentMethod(e.target.value)}
                    className="w-full px-3 py-2 rounded-xl bg-slate-50 border border-slate-300 text-xs font-semibold"
                  >
                    <option value="BANK_TRANSFER">Bank Transfer</option>
                    <option value="NEFT">NEFT</option>
                    <option value="IMPS">IMPS</option>
                    <option value="UPI">UPI</option>
                    <option value="CHEQUE">Cheque</option>
                    <option value="CASH">Cash Voucher</option>
                  </select>
                </div>
              </div>

              <div>
                <label className="block font-bold uppercase text-slate-700 mb-1">
                  Payment Reference Number *
                </label>
                <input
                  type="text"
                  required
                  value={paymentReference}
                  onChange={(e) => setPaymentReference(e.target.value)}
                  placeholder="e.g. UTR-9948271022 / VCH-2026-12"
                  maxLength={120}
                  className="w-full px-3 py-2 rounded-xl bg-slate-50 border border-slate-300 text-xs font-mono"
                />
              </div>

              <div>
                <label className="block font-bold uppercase text-slate-700 mb-1">
                  Payment Notes (Optional)
                </label>
                <input
                  type="text"
                  value={paymentNotes}
                  onChange={(e) => setPaymentNotes(e.target.value)}
                  maxLength={500}
                  className="w-full px-3 py-2 rounded-xl bg-slate-50 border border-slate-300 text-xs"
                />
              </div>

              <div className="flex justify-end gap-2 pt-2">
                <Button type="button" variant="ghost" size="sm" onClick={() => setPaidTarget(null)}>
                  Cancel
                </Button>
                <Button type="submit" variant="primary" size="sm" disabled={markingPaid}>
                  {markingPaid && <Loader2 className="w-3.5 h-3.5 animate-spin" />}
                  <span>Mark as Paid</span>
                </Button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  )
}

export default AdminPayroll
