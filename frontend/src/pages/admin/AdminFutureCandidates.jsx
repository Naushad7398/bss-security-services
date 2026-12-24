import React, { useState, useEffect, useCallback } from 'react'
import {
  PhoneCall,
  Search,
  RefreshCw,
  AlertCircle,
  CheckCircle2,
  Loader2,
  Calendar,
  Briefcase,
  UserX,
  Shield,
  X,
  MessageSquare,
} from 'lucide-react'
import Button from '../../components/common/Button'
import { adminApplicationsApi } from '../../services/api'
import { formatIstDateTime } from '../../utils/attendance'

export const AdminFutureCandidates = () => {
  const [candidates, setCandidates] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [successMessage, setSuccessMessage] = useState('')
  const [searchQuery, setSearchQuery] = useState('')

  // Contact notes modal
  const [contactTarget, setContactTarget] = useState(null)
  const [contactNotes, setContactNotes] = useState('')
  const [savingContact, setSavingContact] = useState(false)

  // Consent withdrawal confirmation
  const [withdrawTarget, setWithdrawTarget] = useState(null)
  const [withdrawing, setWithdrawing] = useState(false)
  const [cleaningRetention, setCleaningRetention] = useState(false)

  const fetchCandidates = useCallback(async () => {
    setLoading(true)
    setError('')
    try {
      const data = await adminApplicationsApi.getFutureCandidates(searchQuery.trim() || undefined)
      setCandidates(Array.isArray(data) ? data : [])
    } catch (err) {
      setError(err.message || 'Failed to load future contact candidates.')
    } finally {
      setLoading(false)
    }
  }, [searchQuery])

  useEffect(() => {
    fetchCandidates()
  }, [fetchCandidates])

  useEffect(() => {
    if (!successMessage) return
    const t = setTimeout(() => setSuccessMessage(''), 4500)
    return () => clearTimeout(t)
  }, [successMessage])

  const handleLogContact = async (e) => {
    e.preventDefault()
    if (!contactTarget) return
    setSavingContact(true)
    setError('')
    try {
      const updated = await adminApplicationsApi.markFutureCandidateContacted(
        contactTarget.applicationId,
        contactNotes
      )
      setCandidates((prev) =>
        prev.map((c) => (c.applicationId === updated.applicationId ? updated : c))
      )
      setSuccessMessage(`Contact log updated for ${updated.candidateName}.`)
      setContactTarget(null)
      setContactNotes('')
    } catch (err) {
      setError(err.message || 'Failed to record contact action.')
    } finally {
      setSavingContact(false)
    }
  }

  const handleWithdrawConsent = async () => {
    if (!withdrawTarget) return
    setWithdrawing(true)
    setError('')
    try {
      await adminApplicationsApi.withdrawFutureCandidateConsent(withdrawTarget.applicationId)
      setCandidates((prev) =>
        prev.filter((c) => c.applicationId !== withdrawTarget.applicationId)
      )
      setSuccessMessage(
        `Consent withdrawn for ${withdrawTarget.candidateName} and retained photograph purged.`
      )
      setWithdrawTarget(null)
    } catch (err) {
      setError(err.message || 'Failed to withdraw consent.')
    } finally {
      setWithdrawing(false)
    }
  }

  const handleRetentionCleanup = async () => {
    setCleaningRetention(true)
    setError('')
    try {
      const result = await adminApplicationsApi.runRetentionCleanup()
      setSuccessMessage(
        `Retention cleanup completed (${result?.cleanedApplications || 0} expired records purged).`
      )
      fetchCandidates()
    } catch (err) {
      setError(err.message || 'Failed to execute retention cleanup.')
    } finally {
      setCleaningRetention(false)
    }
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 pb-4 border-b border-slate-200">
        <div>
          <h1 className="text-2xl font-black text-slate-900 tracking-tight">
            Future Contact Candidates
          </h1>
          <p className="text-xs sm:text-sm text-slate-500 mt-1">
            Rejected applicants who opted in to future vacancy outreach. Identity documents and photographs are omitted for data minimization.
          </p>
        </div>
        <div className="flex flex-wrap items-center gap-2">
          <Button variant="outline" size="sm" onClick={handleRetentionCleanup} disabled={cleaningRetention}>
            {cleaningRetention ? <Loader2 className="w-3.5 h-3.5 animate-spin" /> : <Shield className="w-3.5 h-3.5" />}
            <span>Purge Expired Retention</span>
          </Button>
          <Button variant="outline" size="sm" onClick={fetchCandidates} disabled={loading}>
            <RefreshCw className={`w-3.5 h-3.5 ${loading ? 'animate-spin' : ''}`} />
            <span>Refresh</span>
          </Button>
        </div>
      </div>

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

      <div className="bg-white rounded-2xl border border-slate-200 p-4 shadow-sm flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div className="relative flex-1 max-w-md">
          <Search className="w-4 h-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            placeholder="Search candidate name, mobile, position, reason..."
            className="w-full pl-10 pr-4 py-2 rounded-xl bg-slate-50 border border-slate-200 text-xs sm:text-sm focus:border-amber-500 focus:outline-none"
          />
        </div>
        <div className="text-xs font-bold text-slate-500">
          Consented Candidates: <span className="text-slate-900 font-black">{candidates.length}</span>
        </div>
      </div>

      {loading ? (
        <div className="py-16 flex flex-col items-center justify-center gap-3 bg-white rounded-3xl border border-slate-200">
          <Loader2 className="w-8 h-8 text-amber-500 animate-spin" />
          <p className="text-xs font-bold uppercase tracking-wider text-slate-500">
            Loading Consented Candidates...
          </p>
        </div>
      ) : candidates.length === 0 ? (
        <div className="py-16 text-center bg-white rounded-3xl border border-slate-200 text-xs text-slate-500">
          No rejected candidates with active future recruitment consent match your search.
        </div>
      ) : (
        <div className="bg-white rounded-3xl border border-slate-200 shadow-sm overflow-hidden">
          <div className="hidden lg:block overflow-x-auto">
            <table className="w-full text-left border-collapse text-xs">
              <thead>
                <tr className="bg-slate-50 border-b border-slate-200 text-[11px] font-black uppercase tracking-wider text-slate-500">
                  <th className="py-3.5 px-5">Candidate Name</th>
                  <th className="py-3.5 px-5">Mobile Number</th>
                  <th className="py-3.5 px-5">Previously Applied Position</th>
                  <th className="py-3.5 px-5">Application Date</th>
                  <th className="py-3.5 px-5">Rejection Reason</th>
                  <th className="py-3.5 px-5 text-right">Contact Action</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {candidates.map((cand) => (
                  <tr key={cand.applicationId} className="hover:bg-slate-50/70">
                    <td className="py-4 px-5">
                      <p className="font-bold text-slate-900 text-sm">{cand.candidateName}</p>
                      <p className="text-[11px] text-slate-500">
                        Retention until {cand.retentionExpiresAt ? formatIstDateTime(cand.retentionExpiresAt) : 'Policy limit'}
                      </p>
                    </td>
                    <td className="py-4 px-5 font-semibold text-slate-800">{cand.phone}</td>
                    <td className="py-4 px-5">
                      <p className="font-bold text-slate-900">{cand.previouslyAppliedPosition}</p>
                      <p className="text-[11px] text-slate-500">{cand.department}</p>
                    </td>
                    <td className="py-4 px-5 text-slate-600">{formatIstDateTime(cand.applicationDate)}</td>
                    <td className="py-4 px-5 text-slate-700 max-w-xs">
                      <p className="line-clamp-2">{cand.rejectionReason || '—'}</p>
                      {cand.futureContactedAt && (
                        <p className="text-[10px] text-emerald-700 font-semibold mt-1">
                          Contacted: {formatIstDateTime(cand.futureContactedAt)}
                          {cand.futureContactNotes ? ` (${cand.futureContactNotes})` : ''}
                        </p>
                      )}
                    </td>
                    <td className="py-4 px-5 text-right whitespace-nowrap">
                      <div className="inline-flex items-center gap-1.5">
                        <a
                          href={`tel:${cand.phone}`}
                          className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg bg-[#0a192f] text-amber-400 hover:bg-slate-800 font-bold"
                        >
                          <PhoneCall className="w-3.5 h-3.5" />
                          <span>Call</span>
                        </a>
                        <button
                          type="button"
                          onClick={() => {
                            setContactTarget(cand)
                            setContactNotes(cand.futureContactNotes || '')
                          }}
                          className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg border border-amber-300 bg-amber-50 text-amber-900 hover:bg-amber-100 font-bold cursor-pointer"
                        >
                          <MessageSquare className="w-3.5 h-3.5" />
                          <span>Log Outreach</span>
                        </button>
                        <button
                          type="button"
                          onClick={() => setWithdrawTarget(cand)}
                          className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg border border-rose-200 text-rose-700 hover:bg-rose-50 font-bold cursor-pointer"
                        >
                          <UserX className="w-3.5 h-3.5" />
                          <span>Withdraw</span>
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          <div className="lg:hidden divide-y divide-slate-200">
            {candidates.map((cand) => (
              <div key={cand.applicationId} className="p-4 space-y-2.5 text-xs">
                <div className="flex items-start justify-between gap-2">
                  <div>
                    <p className="font-bold text-slate-900 text-sm">{cand.candidateName}</p>
                    <p className="text-slate-600 font-semibold">{cand.phone}</p>
                  </div>
                  <span className="font-mono text-[11px] text-slate-400">#APP-{cand.applicationId}</span>
                </div>
                <p className="flex items-center gap-1.5 text-slate-700 font-medium">
                  <Briefcase className="w-3.5 h-3.5 text-amber-600" />
                  {cand.previouslyAppliedPosition}
                </p>
                <p className="flex items-center gap-1.5 text-slate-500">
                  <Calendar className="w-3.5 h-3.5 text-slate-400" />
                  Applied: {formatIstDateTime(cand.applicationDate)}
                </p>
                <p className="text-slate-600">
                  <strong>Rejection Reason:</strong> {cand.rejectionReason || '—'}
                </p>
                <div className="flex flex-wrap gap-2 pt-1">
                  <a
                    href={`tel:${cand.phone}`}
                    className="inline-flex items-center gap-1 px-3 py-1.5 rounded-lg bg-[#0a192f] text-amber-400 font-bold"
                  >
                    <PhoneCall className="w-3.5 h-3.5" />
                    Call
                  </a>
                  <button
                    type="button"
                    onClick={() => {
                      setContactTarget(cand)
                      setContactNotes(cand.futureContactNotes || '')
                    }}
                    className="px-3 py-1.5 rounded-lg border border-amber-300 bg-amber-50 text-amber-900 font-bold"
                  >
                    Log Outreach
                  </button>
                  <button
                    type="button"
                    onClick={() => setWithdrawTarget(cand)}
                    className="px-3 py-1.5 rounded-lg border border-rose-200 text-rose-700 font-bold"
                  >
                    Withdraw Consent
                  </button>
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* Contact Note Modal */}
      {contactTarget && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-950/75 backdrop-blur-xs">
          <div className="bg-white rounded-3xl max-w-md w-full border border-slate-200 shadow-2xl overflow-hidden">
            <div className="px-6 py-4 bg-[#0a192f] text-white flex items-center justify-between">
              <h3 className="text-base font-black">Log Future Vacancy Outreach</h3>
              <button type="button" onClick={() => setContactTarget(null)} className="text-slate-400 hover:text-white">
                <X className="w-5 h-5" />
              </button>
            </div>
            <form onSubmit={handleLogContact} className="p-6 space-y-4">
              <div className="text-xs">
                <p className="font-bold text-slate-900">{contactTarget.candidateName}</p>
                <p className="text-slate-600">{contactTarget.phone} • {contactTarget.previouslyAppliedPosition}</p>
              </div>
              <div>
                <label className="block text-xs font-bold text-slate-700 uppercase mb-1">
                  Outreach Notes
                </label>
                <textarea
                  rows={3}
                  value={contactNotes}
                  onChange={(e) => setContactNotes(e.target.value)}
                  placeholder="e.g., Called regarding Sector 62 Night Shift Guard opening..."
                  className="w-full px-3.5 py-2.5 rounded-xl bg-slate-50 border border-slate-300 text-xs sm:text-sm focus:border-amber-500 focus:outline-none"
                />
              </div>
              <div className="flex justify-end gap-3">
                <Button type="button" variant="ghost" size="sm" onClick={() => setContactTarget(null)}>
                  Cancel
                </Button>
                <Button type="submit" variant="primary" size="sm" disabled={savingContact}>
                  {savingContact && <Loader2 className="w-4 h-4 animate-spin" />}
                  <span>Save Outreach Log</span>
                </Button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Withdraw Consent Modal */}
      {withdrawTarget && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-950/75 backdrop-blur-xs">
          <div className="bg-white rounded-3xl max-w-md w-full p-6 border border-slate-200 shadow-2xl space-y-4">
            <h3 className="text-lg font-black text-slate-900">Withdraw Future Recruitment Consent?</h3>
            <p className="text-xs sm:text-sm text-slate-600 leading-relaxed">
              This will remove <strong>{withdrawTarget.candidateName}</strong> from Future Contact Candidates and immediately purge their stored candidate photograph.
            </p>
            <div className="flex justify-end gap-3">
              <Button type="button" variant="ghost" size="sm" onClick={() => setWithdrawTarget(null)}>
                Cancel
              </Button>
              <Button type="button" variant="secondary" size="sm" onClick={handleWithdrawConsent} disabled={withdrawing}>
                {withdrawing && <Loader2 className="w-4 h-4 animate-spin" />}
                <span>Confirm Withdrawal</span>
              </Button>
            </div>
          </div>
        </div>
      )}
    </div>
  )
}

export default AdminFutureCandidates
