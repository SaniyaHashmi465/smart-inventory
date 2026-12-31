import { StrictMode, useEffect, useState } from 'react'
import { createRoot } from 'react-dom/client'
import { restore, signIn, signOut } from './api'
import Products from './Products'
import Records from './Records'
import Stock from './Stock'
import Purchases from './Purchases'
import Sales from './Sales'
import './style.css'

const supplierFields = [
  { name: 'name', label: 'Name', required: true, max: 150 },
  { name: 'email', label: 'Email', type: 'email', max: 150 },
]
const categoryFields = [{ name: 'name', label: 'Name', required: true, max: 100 }]

function App() {
  const [session, setSession] = useState()
  const [mode, setMode] = useState('login')
  const [tab, setTab] = useState('Products')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  useEffect(() => { restore().then(setSession, () => setSession(null)) }, [])

  async function submit(e) {
    e.preventDefault()
    setBusy(true)
    setError('')
    try {
      setSession(await signIn(mode, Object.fromEntries(new FormData(e.target))))
    } catch (err) {
      setError(err.message)
    } finally {
      setBusy(false)
    }
  }

  async function leave() {
    try { await signOut(); setSession(null) } catch (err) { setError(err.message) }
  }

  if (session === undefined) return <main><p>Loading…</p></main>

  if (session) return (
    <main className="wide">
      <h1>Stockroom</h1>
      <p>{session.name} ({session.role.toLowerCase()}) <button onClick={leave}>Sign out</button></p>
      <nav>
        {['Products', 'Suppliers', 'Categories', 'Stock', 'Purchases', 'Sales'].map((t) => (
          <button key={t} aria-current={t === tab} onClick={() => setTab(t)}>{t}</button>
        ))}
      </nav>
      {error && <p role="alert">{error}</p>}
      {tab === 'Products' && <Products role={session.role} />}
      {tab === 'Suppliers' && <Records key={tab} path="suppliers" fields={supplierFields} role={session.role} />}
      {tab === 'Categories' && <Records key={tab} path="categories" fields={categoryFields} role={session.role} />}
      {tab === 'Stock' && <Stock role={session.role} />}
      {tab === 'Purchases' && <Purchases role={session.role} />}
      {tab === 'Sales' && <Sales role={session.role} />}
    </main>
  )

  const login = mode === 'login'
  return (
    <main>
      <h1>Stockroom</h1>
      <form onSubmit={submit} key={mode}>
        {!login && <label>Name<input name="name" required maxLength={100} /></label>}
        <label>Email<input name="email" type="email" required /></label>
        <label>Password<input name="password" type="password" required
          minLength={login ? 1 : 8} maxLength={72} /></label>
        {error && <p role="alert">{error}</p>}
        <button disabled={busy}>{login ? 'Sign in' : 'Create account'}</button>
      </form>
      <button className="link" onClick={() => { setMode(login ? 'register' : 'login'); setError('') }}>
        {login ? 'Create an account' : 'I already have an account'}
      </button>
    </main>
  )
}

createRoot(document.getElementById('root')).render(<StrictMode><App /></StrictMode>)