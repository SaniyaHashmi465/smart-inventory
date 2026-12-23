import { StrictMode, useEffect, useState } from 'react'
import { createRoot } from 'react-dom/client'
import { restore, signIn, signOut } from './api'
import './style.css'

function App() {
  const [session, setSession] = useState()
  const [mode, setMode] = useState('login')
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
    <main>
      <h1>Stockroom</h1>
      <p>Signed in as {session.name} ({session.role.toLowerCase()}).</p>
      {error && <p role="alert">{error}</p>}
      <button onClick={leave}>Sign out</button>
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