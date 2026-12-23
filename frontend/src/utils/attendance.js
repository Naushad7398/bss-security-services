export const ATTENDANCE_STATUS_CONFIG = {
  PRESENT: {
    label: 'Present',
    badgeClass: 'bg-emerald-50 text-emerald-800 border-emerald-200',
    dotClass: 'bg-emerald-500',
  },
  ABSENT: {
    label: 'Absent',
    badgeClass: 'bg-rose-50 text-rose-800 border-rose-200',
    dotClass: 'bg-rose-500',
  },
  LEAVE: {
    label: 'On Leave',
    badgeClass: 'bg-blue-50 text-blue-800 border-blue-200',
    dotClass: 'bg-blue-500',
  },
  HALF_DAY: {
    label: 'Half Day',
    badgeClass: 'bg-amber-50 text-amber-900 border-amber-300',
    dotClass: 'bg-amber-500',
  },
  PENDING: {
    label: 'Pending',
    badgeClass: 'bg-slate-100 text-slate-700 border-slate-300',
    dotClass: 'bg-slate-400',
  },
}

export const ATTENDANCE_STATUS_OPTIONS = ['PRESENT', 'ABSENT', 'LEAVE', 'HALF_DAY']

/**
 * Returns current calendar date (YYYY-MM-DD) in Asia/Kolkata timezone.
 */
export const getTodayIstDateString = () => {
  return new Intl.DateTimeFormat('en-CA', {
    timeZone: 'Asia/Kolkata',
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
  }).format(new Date())
}

export const formatDisplayDate = (dateString) => {
  if (!dateString) return 'N/A'
  try {
    const [y, m, d] = dateString.split('-').map(Number)
    if (!y || !m || !d) return dateString
    return new Date(Date.UTC(y, m - 1, d)).toLocaleDateString('en-IN', {
      timeZone: 'UTC',
      year: 'numeric',
      month: 'short',
      day: 'numeric',
    })
  } catch {
    return dateString
  }
}

export const formatIstDateTime = (isoString) => {
  if (!isoString) return 'N/A'
  try {
    return new Date(isoString).toLocaleString('en-IN', {
      timeZone: 'Asia/Kolkata',
      year: 'numeric',
      month: 'short',
      day: 'numeric',
      hour: '2-digit',
      minute: '2-digit',
    })
  } catch {
    return isoString
  }
}
