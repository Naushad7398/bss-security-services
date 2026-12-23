import React, { useState, useEffect, useCallback, useMemo } from 'react'
import { Link } from 'react-router-dom'
import {
  Users,
  Search,
  MapPin,
  Phone,
  Calendar,
  Shield,
  AlertCircle,
  Loader2,
  RefreshCw,
  CalendarCheck,
} from 'lucide-react'
import Button from '../../components/common/Button'
import { supervisorApi } from '../../services/api'
import { formatDisplayDate } from '../../utils/attendance'

export const SupervisorGuards = () => {
  const [guards, setGuards] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const [searchQuery, setSearchQuery] = useState('')
  const [siteFilter, setSiteFilter] = useState('ALL')
  const [activeFilter, setActiveFilter] = useState('ALL')

  const fetchGuards = useCallback(async () => {
    setLoading(true)
    setError('')
    try {
      const data = await supervisorApi.getAssignedGuards()
      setGuards(Array.isArray(data) ? data : [])
    } catch (err) {
      setError(err.message || 'Failed to fetch assigned security guards.')
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    fetchGuards()
  }, [fetchGuards])

  const uniqueSites = useMemo(() => {
    const set = new Set()
    guards.forEach((g) => {
      if (g.deploymentSite) set.add(g.deploymentSite)
    })
    return Array.from(set).sort((a, b) => a.localeCompare(b))
  }, [guards])

  const filteredGuards = useMemo(() => {
    const q = searchQuery.trim().toLowerCase()
    return guards.filter((g) => {
      if (activeFilter === 'ACTIVE' && !g.active) return false
      if (activeFilter === 'INACTIVE' && g.active) return false
      if (siteFilter !== 'ALL' && g.deploymentSite !== siteFilter) return false
      if (q) {
        const matches =
          g.fullName?.toLowerCase().includes(q) ||
          g.employeeId?.toLowerCase().includes(q) ||
          g.phone?.toLowerCase().includes(q) ||
          g.deploymentSite?.toLowerCase().includes(q)
        if (!matches) return false
      }
      return true
    })
  }, [guards, searchQuery, siteFilter, activeFilter])

  const activeCount = guards.filter((g) => g.active).length

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 pb-4 border-b border-slate-200">
        <div>
          <h1 className="text-2xl font-black text-slate-900 tracking-tight">
            Assigned Security Guards
          </h1>
          <p className="text-xs sm:text-sm text-slate-500 mt-1">
            Security personnel assigned directly under your supervision across deployment sites.
          </p>
        </div>
        <div className="flex items-center gap-2">
          <Button variant="outline" size="sm" onClick={fetchGuards} disabled={loading}>
            <RefreshCw className={`w-3.5 h-3.5 ${loading ? 'animate-spin' : ''}`} />
            <span>Refresh</span>
          </Button>
          <Button to="/supervisor/attendance" variant="primary" size="sm">
            <CalendarCheck className="w-4 h-4" />
            <span>Mark Attendance</span>
          </Button>
        </div>
      </div>

      {/* Metrics */}
      <div className="grid grid-cols-2 sm:grid-cols-3 gap-4">
        <div className="bg-white rounded-2xl p-4 sm:p-5 border border-slate-200 shadow-sm">
          <p className="text-[11px] font-bold uppercase tracking-wider text-slate-500">Total Assigned</p>
          <p className="text-2xl font-black text-slate-900 mt-1">{guards.length}</p>
        </div>
        <div className="bg-white rounded-2xl p-4 sm:p-5 border border-slate-200 shadow-sm">
          <p className="text-[11px] font-bold uppercase tracking-wider text-slate-500">Active Duty</p>
          <p className="text-2xl font-black text-emerald-600 mt-1">{activeCount}</p>
        </div>
        <div className="bg-white rounded-2xl p-4 sm:p-5 border border-slate-200 shadow-sm col-span-2 sm:col-span-1">
          <p className="text-[11px] font-bold uppercase tracking-wider text-slate-500">Deployment Sites</p>
          <p className="text-2xl font-black text-amber-600 mt-1">{uniqueSites.length}</p>
        </div>
      </div>

      {/* Filters */}
      <div className="bg-white rounded-2xl border border-slate-200 p-4 shadow-sm grid grid-cols-1 md:grid-cols-3 gap-3">
        <div className="relative">
          <Search className="w-4 h-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            placeholder="Search name, employee ID, phone..."
            className="w-full pl-10 pr-3.5 py-2 rounded-xl bg-slate-50 border border-slate-200 text-xs sm:text-sm focus:border-amber-500 focus:outline-none"
          />
        </div>

        <select
          value={siteFilter}
          onChange={(e) => setSiteFilter(e.target.value)}
          className="w-full px-3.5 py-2 rounded-xl bg-slate-50 border border-slate-200 text-xs sm:text-sm font-medium focus:border-amber-500 focus:outline-none"
        >
          <option value="ALL">All Deployment Sites</option>
          {uniqueSites.map((s) => (
            <option key={s} value={s}>
              {s}
            </option>
          ))}
        </select>

        <div className="flex items-center gap-1.5">
          {['ALL', 'ACTIVE', 'INACTIVE'].map((st) => (
            <button
              key={st}
              type="button"
              onClick={() => setActiveFilter(st)}
              className={`flex-1 py-2 rounded-xl text-xs font-bold transition-colors cursor-pointer ${
                activeFilter === st
                  ? 'bg-[#0a192f] text-amber-400'
                  : 'bg-slate-100 text-slate-600 hover:bg-slate-200'
              }`}
            >
              {st === 'ALL' ? 'All' : st === 'ACTIVE' ? 'Active' : 'Inactive'}
            </button>
          ))}
        </div>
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
            Loading Assigned Guards...
          </p>
        </div>
      ) : filteredGuards.length === 0 ? (
        <div className="py-16 text-center bg-white rounded-3xl border border-slate-200">
          <Shield className="w-10 h-10 text-slate-300 mx-auto mb-3" />
          <h3 className="text-base font-bold text-slate-900">No Assigned Guards Found</h3>
          <p className="text-xs text-slate-500 mt-1">
            Contact an Administrator to assign security guards to your supervision.
          </p>
        </div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
          {filteredGuards.map((guard) => (
            <div
              key={guard.id}
              className="bg-white rounded-2xl border border-slate-200 p-5 shadow-xs hover:border-amber-400 transition-all flex flex-col justify-between gap-4"
            >
              <div className="space-y-2.5">
                <div className="flex items-start justify-between gap-2">
                  <div>
                    <h3 className="font-black text-slate-900 text-base">{guard.fullName}</h3>
                    <span className="inline-block font-mono text-[11px] font-bold px-2 py-0.5 rounded bg-slate-100 text-slate-700 border border-slate-200 mt-1">
                      {guard.employeeId}
                    </span>
                  </div>
                  <span
                    className={`px-2.5 py-0.5 rounded-full text-[11px] font-bold border ${
                      guard.active
                        ? 'bg-emerald-50 text-emerald-800 border-emerald-200'
                        : 'bg-slate-100 text-slate-600 border-slate-300'
                    }`}
                  >
                    {guard.active ? 'Active' : 'Inactive'}
                  </span>
                </div>

                <div className="space-y-1.5 text-xs text-slate-600 pt-1">
                  <p className="flex items-center gap-2">
                    <MapPin className="w-3.5 h-3.5 text-amber-600 shrink-0" />
                    <span className="font-medium text-slate-800">{guard.deploymentSite}</span>
                  </p>
                  <p className="flex items-center gap-2">
                    <Phone className="w-3.5 h-3.5 text-amber-600 shrink-0" />
                    <span>{guard.phone}</span>
                  </p>
                  <p className="flex items-center gap-2">
                    <Calendar className="w-3.5 h-3.5 text-slate-400 shrink-0" />
                    <span>Joined {formatDisplayDate(guard.joiningDate)}</span>
                  </p>
                </div>
              </div>

              <div className="pt-3 border-t border-slate-100 flex items-center justify-between text-xs">
                <Link
                  to="/supervisor/history"
                  className="font-bold text-slate-600 hover:text-amber-700 transition-colors"
                >
                  View Attendance History →
                </Link>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  )
}

export default SupervisorGuards
