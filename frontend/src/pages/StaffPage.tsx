import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import {
  ApiError,
  friendlyMessage,
  makeAuth,
  staffCourses,
  staffGetApplication,
  staffList,
  staffOpenDocument,
  staffReview,
} from '../api'
import type { ApplicationSummary, ApplicationView, DocStatus, DocumentView } from '../api'

interface Session {
  auth: string
  email: string
}

// Kept in memory only, so it is lost on a full page reload and never written to storage.
let remembered: Session | null = null

const LABELS: Record<DocStatus, string> = {
  PENDING: 'Waiting for check',
  VERIFIED: 'Verified',
  REJECTED: 'Rejected',
}

function sizeText(bytes: number): string {
  return `${Math.max(1, Math.round(bytes / 1024))} KB`
}

export default function StaffPage() {
  const [session, setSession] = useState<Session | null>(remembered)

  function signedIn(s: Session) {
    remembered = s
    setSession(s)
  }

  function signOut() {
    remembered = null
    setSession(null)
  }

  if (!session) {
    return <LoginForm onSignedIn={signedIn} />
  }
  return <Workspace session={session} onSignOut={signOut} />
}

function LoginForm({ onSignedIn }: { onSignedIn: (s: Session) => void }) {
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  async function onSubmit(e: FormEvent) {
    e.preventDefault()
    if (!email.trim() || !password) {
      setError('Enter your email and password.')
      return
    }
    setBusy(true)
    setError('')
    const auth = makeAuth(email.trim(), password)
    try {
      await staffList(auth)
      onSignedIn({ auth, email: email.trim() })
    } catch (err) {
      setError(err instanceof ApiError && err.status === 401 ? 'Wrong email or password.' : friendlyMessage(err))
    } finally {
      setBusy(false)
    }
  }

  return (
    <form className="card" onSubmit={onSubmit}>
      <h1>Staff sign in</h1>
      <label htmlFor="staffEmail">Email</label>
      <input id="staffEmail" type="email" autoComplete="username" value={email}
             onChange={(e) => setEmail(e.target.value)} />
      <label htmlFor="staffPassword">Password</label>
      <input id="staffPassword" type="password" autoComplete="current-password" value={password}
             onChange={(e) => setPassword(e.target.value)} />
      {error && <div className="alert error">{error}</div>}
      <div className="actions">
        <button type="submit" disabled={busy}>{busy ? 'Signing in...' : 'Sign in'}</button>
      </div>
    </form>
  )
}

function Workspace({ session, onSignOut }: { session: Session; onSignOut: () => void }) {
  const [apps, setApps] = useState<ApplicationSummary[]>([])
  const [courseNames, setCourseNames] = useState<Record<string, string>>({})
  const [selected, setSelected] = useState<ApplicationSummary | null>(null)
  const [error, setError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    let cancelled = false
    Promise.all([staffList(session.auth), staffCourses(session.auth)])
      .then(([list, courses]) => {
        if (cancelled) return
        setApps(list)
        setCourseNames(Object.fromEntries(courses.map((c) => [c.id, c.name])))
        setError('')
      })
      .catch((err) => {
        if (!cancelled) setError(friendlyMessage(err))
      })
    return () => {
      cancelled = true
    }
  }, [session.auth, reloadKey])

  return (
    <>
      <div className="card">
        <strong>Signed in as {session.email}</strong>
        <div className="actions">
          <button type="button" className="secondary" onClick={() => setReloadKey((k) => k + 1)}>Refresh</button>
          <button type="button" className="secondary" onClick={onSignOut}>Sign out</button>
        </div>
      </div>

      {error && <div className="alert error">{error}</div>}

      {selected ? (
        <ReviewPanel
          key={selected.id}
          session={session}
          summary={selected}
          courseName={courseNames[selected.courseId] ?? 'Course'}
          onBack={() => setSelected(null)}
        />
      ) : (
        <div className="card">
          <h1>Applications</h1>
          {apps.length === 0 && !error && <p>No applications yet.</p>}
          {apps.map((a) => (
            <div className="list-item" key={a.id}>
              <div>
                <div className="doc-name">{a.fullName}</div>
                <div className="doc-meta">
                  {courseNames[a.courseId] ?? 'Course'} &middot; {new Date(a.createdAt).toLocaleDateString()}
                </div>
              </div>
              <button type="button" onClick={() => setSelected(a)}>Open</button>
            </div>
          ))}
        </div>
      )}
    </>
  )
}

function ReviewPanel({ session, summary, courseName, onBack }: {
  session: Session
  summary: ApplicationSummary
  courseName: string
  onBack: () => void
}) {
  const [app, setApp] = useState<ApplicationView | null>(null)
  const [loadError, setLoadError] = useState('')
  const [notice, setNotice] = useState('')
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    let cancelled = false
    staffGetApplication(session.auth, summary.id)
      .then((view) => {
        if (!cancelled) setApp(view)
      })
      .catch((err) => {
        if (!cancelled) setLoadError(friendlyMessage(err))
      })
    return () => {
      cancelled = true
    }
  }, [session.auth, summary.id, reloadKey])

  async function review(docId: string, decision: 'VERIFIED' | 'REJECTED', reason: string) {
    await staffReview(session.auth, summary.id, docId, decision, reason)
    setNotice('')
    setReloadKey((k) => k + 1)
  }

  async function view(docId: string) {
    try {
      await staffOpenDocument(session.auth, summary.id, docId)
    } catch (err) {
      setNotice(friendlyMessage(err))
    }
  }

  return (
    <>
      <div className="card">
        <button type="button" className="secondary" onClick={onBack}>Back to list</button>
        <h1 style={{ marginTop: 12 }}>{summary.fullName}</h1>
        <div className="doc-meta">{courseName}</div>
      </div>

      {notice && <div className="alert error">{notice}</div>}
      {loadError && <div className="alert error">{loadError}</div>}
      {!app && !loadError && <div className="card">Loading...</div>}

      {app && (
        <div className="card">
          <h2>Documents</h2>
          {app.documents.length === 0 && <p>The applicant has not added any documents yet.</p>}
          {app.documents.map((d) => (
            <DocReview key={d.id} doc={d} onView={() => view(d.id)} onReview={review} />
          ))}
        </div>
      )}
    </>
  )
}

function DocReview({ doc, onView, onReview }: {
  doc: DocumentView
  onView: () => void
  onReview: (docId: string, decision: 'VERIFIED' | 'REJECTED', reason: string) => Promise<void>
}) {
  const [rejecting, setRejecting] = useState(false)
  const [reason, setReason] = useState('')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  async function decide(decision: 'VERIFIED' | 'REJECTED') {
    if (decision === 'REJECTED' && !reason.trim()) {
      setError('Type the reason for rejecting this document.')
      return
    }
    setBusy(true)
    setError('')
    try {
      await onReview(doc.id, decision, reason.trim())
      setRejecting(false)
      setReason('')
    } catch (err) {
      setError(friendlyMessage(err))
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="doc">
      <div className="doc-name">{doc.docType}: {doc.fileName}</div>
      <div className="doc-meta">{sizeText(doc.sizeBytes)} &middot; {new Date(doc.uploadedAt).toLocaleString()}</div>
      <div style={{ marginTop: 6 }}>
        <span className={`badge ${doc.status}`}>{LABELS[doc.status]}</span>{' '}
        <button type="button" className="secondary" onClick={onView}>View</button>
      </div>
      {doc.status === 'REJECTED' && doc.rejectionReason && (
        <div className="reason">Reason: {doc.rejectionReason}</div>
      )}

      {!rejecting && (
        <div className="actions">
          <button type="button" disabled={busy} onClick={() => decide('VERIFIED')}>Verify</button>
          <button type="button" className="danger" disabled={busy} onClick={() => setRejecting(true)}>Reject</button>
        </div>
      )}

      {rejecting && (
        <div>
          <label htmlFor={`reason-${doc.id}`}>Reason for rejecting (the applicant will see this)</label>
          <textarea id={`reason-${doc.id}`} rows={3} maxLength={1000} value={reason}
                    onChange={(e) => setReason(e.target.value)} />
          <div className="actions">
            <button type="button" className="danger" disabled={busy} onClick={() => decide('REJECTED')}>
              Confirm rejection
            </button>
            <button type="button" className="secondary" disabled={busy}
                    onClick={() => { setRejecting(false); setReason(''); setError('') }}>
              Cancel
            </button>
          </div>
        </div>
      )}

      {error && <div className="alert error">{error}</div>}
    </div>
  )
}
