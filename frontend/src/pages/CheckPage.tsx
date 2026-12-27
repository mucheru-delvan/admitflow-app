import { useState } from 'react'
import type { FormEvent } from 'react'

export default function CheckPage() {
  const [id, setId] = useState('')
  const [code, setCode] = useState('')
  const [error, setError] = useState('')

  function onSubmit(e: FormEvent) {
    e.preventDefault()
    if (!id.trim() || !code.trim()) {
      setError('Enter both the application number and the access code.')
      return
    }
    window.location.hash = `#/status/${encodeURIComponent(id.trim())}/${encodeURIComponent(code.trim())}`
  }

  return (
    <form className="card" onSubmit={onSubmit}>
      <h1>Check your application</h1>
      <label htmlFor="appId">Application number</label>
      <input id="appId" type="text" autoComplete="off" value={id} onChange={(e) => setId(e.target.value)} />
      <label htmlFor="appCode">Access code</label>
      <input id="appCode" type="text" autoComplete="off" value={code} onChange={(e) => setCode(e.target.value)} />
      {error && <div className="alert error">{error}</div>}
      <div className="actions">
        <button type="submit">Show my application</button>
      </div>
    </form>
  )
}
