import './App.css'
import { useHash } from './useHash'
import ApplyPage from './pages/ApplyPage'
import CheckPage from './pages/CheckPage'
import StaffPage from './pages/StaffPage'
import StatusPage from './pages/StatusPage'

const DEFAULT_INSTITUTION: string = import.meta.env.VITE_INSTITUTION_CODE ?? 'ASCENT'

export default function App() {
  const hash = useHash()
  const parts = hash
    .replace(/^#\/?/, '')
    .split('/')
    .filter(Boolean)
    .map((p) => decodeURIComponent(p))

  let page
  if (parts[0] === 'status' && parts.length >= 3) {
    page = <StatusPage key={parts[1]} id={parts[1]} code={parts[2]} />
  } else if (parts[0] === 'check') {
    page = <CheckPage />
  } else if (parts[0] === 'staff') {
    page = <StaffPage />
  } else {
    const code = parts[0] === 'apply' && parts[1] ? parts[1] : DEFAULT_INSTITUTION
    page = <ApplyPage institutionCode={code} />
  }

  return (
    <>
      <header className="app-header">
        <a href="#/">AdmitFlow</a>
        <a className="header-link" href="#/staff">Staff</a>
      </header>
      <main className="app-main">{page}</main>
    </>
  )
}
