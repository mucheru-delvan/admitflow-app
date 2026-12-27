import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { friendlyMessage, getCourses, submitApplication } from '../api'
import type { Course } from '../api'

// A suggestion list only; the BRD does not define the sources.
const SOURCES = ['Walk-in', 'Phone call', 'Website', 'Friend or relative', 'Other']
const MOBILE = /^\+?[0-9]{10,15}$/

export default function ApplyPage({ institutionCode }: { institutionCode: string }) {
  const [courses, setCourses] = useState<Course[]>([])
  const [loadError, setLoadError] = useState('')
  const [fullName, setFullName] = useState('')
  const [dateOfBirth, setDateOfBirth] = useState('')
  const [parentMobile, setParentMobile] = useState('')
  const [courseId, setCourseId] = useState('')
  const [enquirySource, setEnquirySource] = useState('')
  const [errors, setErrors] = useState<Record<string, string>>({})
  const [formError, setFormError] = useState('')
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    let cancelled = false
    getCourses(institutionCode)
      .then((list) => {
        if (!cancelled) setCourses(list)
      })
      .catch(() => {
        if (!cancelled) setLoadError('We could not load the courses. Please try again later.')
      })
    return () => {
      cancelled = true
    }
  }, [institutionCode])

  async function onSubmit(e: FormEvent) {
    e.preventDefault()
    const found: Record<string, string> = {}
    const today = new Date().toISOString().slice(0, 10)
    const mobile = parentMobile.replace(/[\s-]/g, '')

    if (!fullName.trim()) found.fullName = 'Enter the student\u2019s full name.'
    if (!dateOfBirth) found.dateOfBirth = 'Enter the date of birth.'
    else if (dateOfBirth >= today) found.dateOfBirth = 'The date of birth must be in the past.'
    if (!MOBILE.test(mobile)) found.parentMobile = 'Enter a mobile number with 10 to 15 digits.'
    if (!courseId) found.courseId = 'Choose a course.'

    setErrors(found)
    setFormError('')
    if (Object.keys(found).length > 0) return

    setBusy(true)
    try {
      const res = await submitApplication({
        institutionCode,
        courseId,
        fullName: fullName.trim(),
        dateOfBirth,
        parentMobile: mobile,
        enquirySource: enquirySource || undefined,
      })
      window.location.hash = `#/status/${encodeURIComponent(res.id)}/${encodeURIComponent(res.accessCode)}`
    } catch (err) {
      setFormError(friendlyMessage(err))
    } finally {
      setBusy(false)
    }
  }

  return (
    <form className="card" onSubmit={onSubmit} noValidate>
      <h1>Apply for admission</h1>
      <p>Fill in the student&rsquo;s details. You can add documents on the next page.</p>

      {loadError && <div className="alert error">{loadError}</div>}

      <label htmlFor="fullName">Student&rsquo;s full name</label>
      <input id="fullName" type="text" autoComplete="off" value={fullName}
             onChange={(e) => setFullName(e.target.value)} />
      {errors.fullName && <div className="field-error">{errors.fullName}</div>}

      <label htmlFor="dob">Date of birth</label>
      <input id="dob" type="date" value={dateOfBirth} onChange={(e) => setDateOfBirth(e.target.value)} />
      {errors.dateOfBirth && <div className="field-error">{errors.dateOfBirth}</div>}

      <label htmlFor="mobile">Parent&rsquo;s mobile number</label>
      <input id="mobile" type="tel" inputMode="tel" autoComplete="tel" value={parentMobile}
             onChange={(e) => setParentMobile(e.target.value)} />
      {errors.parentMobile && <div className="field-error">{errors.parentMobile}</div>}

      <label htmlFor="course">Course</label>
      <select id="course" value={courseId} onChange={(e) => setCourseId(e.target.value)}>
        <option value="">Choose a course</option>
        {courses.map((c) => (
          <option key={c.id} value={c.id}>{c.name}</option>
        ))}
      </select>
      {errors.courseId && <div className="field-error">{errors.courseId}</div>}

      <label htmlFor="source">How did you hear about us? (optional)</label>
      <select id="source" value={enquirySource} onChange={(e) => setEnquirySource(e.target.value)}>
        <option value="">Choose one</option>
        {SOURCES.map((s) => (
          <option key={s} value={s}>{s}</option>
        ))}
      </select>

      {formError && <div className="alert error">{formError}</div>}

      <div className="actions">
        <button type="submit" disabled={busy}>{busy ? 'Sending...' : 'Submit application'}</button>
        <button type="button" className="secondary" onClick={() => { window.location.hash = '#/check' }}>
          Already applied?
        </button>
      </div>
    </form>
  )
}
