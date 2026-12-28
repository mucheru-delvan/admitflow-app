import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { friendlyMessage, getApplication, openDocument, uploadDocument } from '../api'
import type { ApplicationView, DocStatus } from '../api'

const MAX_BYTES = 5 * 1024 * 1024
const LABELS: Record<DocStatus, string> = {
  PENDING: 'Waiting for check',
  VERIFIED: 'Verified',
  REJECTED: 'Rejected',
}
// Suggestions only; the BRD does not list required documents.
const SUGGESTIONS = ['Marksheet', 'ID proof', 'Photo']

function sizeText(bytes: number): string {
  return `${Math.max(1, Math.round(bytes / 1024))} KB`
}

export default function StatusPage({ id, code }: { id: string; code: string }) {
  const [app, setApp] = useState<ApplicationView | null>(null)
  const [error, setError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)
  const [docType, setDocType] = useState('')
  const [file, setFile] = useState<File | null>(null)
  const [fileKey, setFileKey] = useState(0)
  const [uploadError, setUploadError] = useState('')
  const [uploadOk, setUploadOk] = useState(false)
  const [busy, setBusy] = useState(false)
  const [copied, setCopied] = useState(false)

  useEffect(() => {
    let cancelled = false
    getApplication(id, code)
      .then((view) => {
        if (!cancelled) {
          setApp(view)
          setError('')
        }
      })
      .catch((err) => {
        if (!cancelled) setError(friendlyMessage(err))
      })
    return () => {
      cancelled = true
    }
  }, [id, code, reloadKey])

  async function onUpload(e: FormEvent) {
    e.preventDefault()
    setUploadOk(false)
    if (!docType.trim()) {
      setUploadError('Say what the document is, for example Marksheet.')
      return
    }
    if (!file) {
      setUploadError('Choose a file first.')
      return
    }
    if (file.size > MAX_BYTES) {
      setUploadError('That file is too big. The limit is 5 MB.')
      return
    }
    setBusy(true)
    setUploadError('')
    try {
      await uploadDocument(id, code, docType.trim(), file)
      setUploadOk(true)
      setFile(null)
      setDocType('')
      setFileKey((k) => k + 1)
      setReloadKey((k) => k + 1)
    } catch (err) {
      setUploadError(friendlyMessage(err))
    } finally {
      setBusy(false)
    }
  }

  async function onView(docId: string) {
    try {
      await openDocument(id, docId, code)
    } catch (err) {
      setUploadError(friendlyMessage(err))
    }
  }

  async function onCopy() {
    try {
      await navigator.clipboard.writeText(window.location.href)
      setCopied(true)
    } catch {
      setCopied(false)
    }
  }

  if (error) {
    return (
      <div className="card">
        <div className="alert error">{error}</div>
        <div className="actions">
          <button type="button" className="secondary" onClick={() => { window.location.hash = '#/check' }}>
            Try again
          </button>
        </div>
      </div>
    )
  }
  if (!app) {
    return <div className="card">Loading...</div>
  }

  return (
    <>
      <div className="card">
        <h1>Your application</h1>
        <p><strong>{app.fullName}</strong></p>
        <p>Application number:<br /><span className="code-box" style={{ fontSize: '0.9rem' }}>{app.id}</span></p>
        <p>Access code:<br /><span className="code-box">{code}</span></p>
        <div className="alert info">
          Keep this page&rsquo;s link, or write down the application number and access code.
          You need them to come back.
        </div>
        <div className="actions">
          <button type="button" className="secondary" onClick={onCopy}>
            {copied ? 'Link copied' : 'Copy link'}
          </button>
          <button type="button" className="secondary" onClick={() => setReloadKey((k) => k + 1)}>
            Refresh
          </button>
        </div>
      </div>

      <div className="card">
        <h2>Your documents</h2>
        {app.documents.length === 0 && <p>No documents yet. Add one below.</p>}
        {app.documents.map((d) => (
          <div className="doc" key={d.id}>
            <div className="doc-name">{d.docType}: {d.fileName}</div>
            <div className="doc-meta">
              {sizeText(d.sizeBytes)} &middot; {new Date(d.uploadedAt).toLocaleString()}
            </div>
            <div style={{ marginTop: 6 }}>
              <span className={`badge ${d.status}`}>{LABELS[d.status]}</span>{' '}
              <button type="button" className="secondary" onClick={() => onView(d.id)}>View</button>
            </div>
            {d.status === 'REJECTED' && d.rejectionReason && (
              <div className="reason">Reason: {d.rejectionReason}</div>
            )}
          </div>
        ))}
      </div>

      <form className="card" onSubmit={onUpload}>
        <h2>Add a document</h2>
        <label htmlFor="docType">What is this document?</label>
        <input id="docType" type="text" list="docTypes" value={docType} maxLength={50}
               onChange={(e) => setDocType(e.target.value)} />
        <datalist id="docTypes">
          {SUGGESTIONS.map((s) => <option key={s} value={s} />)}
        </datalist>

        <label htmlFor="docFile">File (PDF, JPG or PNG, up to 5 MB)</label>
        <input id="docFile" key={fileKey} type="file" accept=".pdf,.jpg,.jpeg,.png,application/pdf,image/jpeg,image/png"
               onChange={(e) => setFile(e.target.files?.[0] ?? null)} />

        {uploadError && <div className="alert error">{uploadError}</div>}
        {uploadOk && <div className="alert ok">Your document was uploaded.</div>}

        <div className="actions">
          <button type="submit" disabled={busy}>{busy ? 'Uploading...' : 'Upload document'}</button>
        </div>
      </form>
    </>
  )
}
