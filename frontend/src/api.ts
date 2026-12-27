export interface Course {
  id: string
  name: string
}

export type DocStatus = 'PENDING' | 'VERIFIED' | 'REJECTED'

export interface DocumentView {
  id: string
  docType: string
  fileName: string
  contentType: string
  sizeBytes: number
  status: DocStatus
  rejectionReason: string | null
  uploadedAt: string
}

export interface ApplicationView {
  id: string
  status: string
  courseId: string
  fullName: string
  createdAt: string
  documents: DocumentView[]
}

export interface SubmitResponse {
  id: string
  accessCode: string
  status: string
}

export interface SubmitPayload {
  institutionCode: string
  courseId: string
  fullName: string
  dateOfBirth: string
  parentMobile: string
  enquirySource?: string
}

export class ApiError extends Error {
  status: number

  constructor(status: number, message: string) {
    super(message)
    this.status = status
  }
}

async function parse<T>(res: Response): Promise<T> {
  if (res.ok) {
    return (await res.json()) as T
  }
  let message = 'ERROR'
  try {
    const body = await res.json()
    if (body && body.error) {
      message = String(body.error)
    }
  } catch {
    // no JSON body
  }
  throw new ApiError(res.status, message)
}

export function friendlyMessage(err: unknown): string {
  if (err instanceof ApiError) {
    if (err.status === 404) return 'We could not find this. Please check the details and try again.'
    if (err.status === 401) return 'Please enter your access code or sign in.'
    if (err.status === 403) return 'You are not allowed to do this.'
    if (err.status === 413) return 'That file is too big. The limit is 5 MB.'
    if (err.status === 400) {
      return err.message === 'VALIDATION_FAILED' ? 'Please check the form and try again.' : err.message
    }
  }
  return 'Something went wrong. Please try again.'
}

export async function getCourses(institutionCode: string): Promise<Course[]> {
  const res = await fetch(`/api/v1/institutions/${encodeURIComponent(institutionCode)}/courses`)
  return parse<Course[]>(res)
}

export async function submitApplication(payload: SubmitPayload): Promise<SubmitResponse> {
  const res = await fetch('/api/v1/applications', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  return parse<SubmitResponse>(res)
}

export async function getApplication(id: string, accessCode: string): Promise<ApplicationView> {
  const res = await fetch(`/api/v1/applications/${encodeURIComponent(id)}`, {
    headers: { 'X-Access-Code': accessCode },
  })
  return parse<ApplicationView>(res)
}

export async function uploadDocument(
  id: string,
  accessCode: string,
  docType: string,
  file: File,
): Promise<DocumentView> {
  const form = new FormData()
  form.append('docType', docType)
  form.append('file', file)
  const res = await fetch(`/api/v1/applications/${encodeURIComponent(id)}/documents`, {
    method: 'POST',
    headers: { 'X-Access-Code': accessCode },
    body: form,
  })
  return parse<DocumentView>(res)
}

/** Opens a document in a new tab. The access code travels in a header, so a plain link cannot be used. */
export async function openDocument(id: string, docId: string, accessCode: string): Promise<void> {
  const tab = window.open('', '_blank')
  const res = await fetch(
    `/api/v1/applications/${encodeURIComponent(id)}/documents/${encodeURIComponent(docId)}/content`,
    { headers: { 'X-Access-Code': accessCode } },
  )
  if (!res.ok) {
    tab?.close()
    throw new ApiError(res.status, 'ERROR')
  }
  const url = URL.createObjectURL(await res.blob())
  if (tab) {
    tab.location.href = url
  }
}

// ---------------------------------------------------------------- staff calls
// HTTP Basic is a stopgap until the fixed POST /api/v1/auth/login exists.

export interface ApplicationSummary {
  id: string
  fullName: string
  courseId: string
  status: string
  createdAt: string
}

export function makeAuth(email: string, password: string): string {
  const bytes = new TextEncoder().encode(`${email}:${password}`)
  let binary = ''
  bytes.forEach((b) => {
    binary += String.fromCharCode(b)
  })
  return btoa(binary)
}

function staffHeaders(auth: string): Record<string, string> {
  // X-Requested-With stops the browser from opening its own password pop-up on a 401.
  return { Authorization: `Basic ${auth}`, 'X-Requested-With': 'XMLHttpRequest' }
}

export async function staffList(auth: string): Promise<ApplicationSummary[]> {
  const res = await fetch('/api/v1/applications', { headers: staffHeaders(auth) })
  return parse<ApplicationSummary[]>(res)
}

export async function staffCourses(auth: string): Promise<Course[]> {
  const res = await fetch('/api/courses', { headers: staffHeaders(auth) })
  return parse<Course[]>(res)
}

export async function staffGetApplication(auth: string, id: string): Promise<ApplicationView> {
  const res = await fetch(`/api/v1/applications/${encodeURIComponent(id)}`, { headers: staffHeaders(auth) })
  return parse<ApplicationView>(res)
}

export async function staffReview(
  auth: string,
  id: string,
  docId: string,
  decision: 'VERIFIED' | 'REJECTED',
  reason: string,
): Promise<DocumentView> {
  const res = await fetch(
    `/api/v1/applications/${encodeURIComponent(id)}/documents/${encodeURIComponent(docId)}/verify`,
    {
      method: 'POST',
      headers: { ...staffHeaders(auth), 'Content-Type': 'application/json' },
      body: JSON.stringify({ decision, reason: decision === 'REJECTED' ? reason : undefined }),
    },
  )
  return parse<DocumentView>(res)
}

export async function staffOpenDocument(auth: string, id: string, docId: string): Promise<void> {
  const tab = window.open('', '_blank')
  const res = await fetch(
    `/api/v1/applications/${encodeURIComponent(id)}/documents/${encodeURIComponent(docId)}/content`,
    { headers: staffHeaders(auth) },
  )
  if (!res.ok) {
    tab?.close()
    throw new ApiError(res.status, 'ERROR')
  }
  const url = URL.createObjectURL(await res.blob())
  if (tab) {
    tab.location.href = url
  }
}
