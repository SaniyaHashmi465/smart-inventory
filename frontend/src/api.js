// Access token stays in memory; refresh token is an HttpOnly cookie
async function post(path, body) {
  const res = await fetch('/api/auth/' + path, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: body && JSON.stringify(body),
  })
  if (res.status === 204) return null
  const data = await res.json().catch(() => ({}))
  if (!res.ok) throw new Error(data.detail || 'Cannot reach the server. Try again.')
  return data
}

let restoring
export const restore = () =>
  (restoring ??= post('refresh').finally(() => (restoring = undefined)))
export const signIn = (mode, fields) => post(mode, fields)
export const signOut = () => post('logout')