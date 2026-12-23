import React, { useEffect, useState } from 'react'
import { User } from 'lucide-react'
import { fetchAuthorizedBlob } from '../../services/api'

/**
 * Renders an authenticated image fetched with JWT Authorization headers
 * so private candidate photographs are never exposed via public URLs.
 */
export const SecurePhoto = ({
  apiPath,
  alt = 'Candidate Photograph',
  className = 'w-12 h-12 rounded-xl object-cover',
  fallbackClassName = 'w-12 h-12 rounded-xl bg-slate-100 border border-slate-200 flex items-center justify-center text-slate-400',
}) => {
  const [objectUrl, setObjectUrl] = useState(null)
  const [failed, setFailed] = useState(false)

  useEffect(() => {
    let cancelled = false
    let localUrl = null

    if (!apiPath) {
      setObjectUrl(null)
      return undefined
    }

    setFailed(false)
    fetchAuthorizedBlob(apiPath)
      .then(({ blob }) => {
        if (cancelled) return
        localUrl = URL.createObjectURL(blob)
        setObjectUrl(localUrl)
      })
      .catch(() => {
        if (!cancelled) {
          setFailed(true)
          setObjectUrl(null)
        }
      })

    return () => {
      cancelled = true
      if (localUrl) {
        URL.revokeObjectURL(localUrl)
      }
    }
  }, [apiPath])

  if (!apiPath || failed || !objectUrl) {
    return (
      <div className={fallbackClassName} aria-label={alt}>
        <User className="w-5 h-5" />
      </div>
    )
  }

  return <img src={objectUrl} alt={alt} className={className} />
}

export default SecurePhoto
