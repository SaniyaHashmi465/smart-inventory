// Access token stays in memory; refresh token is an HttpOnly cookie
let token

async function call(url, method, body) {
  const res = await fetch(url, {
    method,
    headers: {
      'Content-Type': 'application/json',
      ...(token && !url.startsWith('/api/auth') && { Authorization: 'Bearer ' + token }),
    },
    body: body && JSON.stringify(body),
  })
  const data = res.status === 204 ? null : await res.json().catch(() => ({}))
  if (!res.ok) {
    const error = new Error(data?.detail || 'Request failed. Try again.')
    error.status = res.status
    throw error
  }
  return data
}

const keep = (session) => { token = session.accessToken; return session }

let restoring
export const restore = () =>
  (restoring ??= call('/api/auth/refresh', 'POST').then(keep)
    .finally(() => (restoring = undefined)))
export const signIn = (mode, fields) => call('/api/auth/' + mode, 'POST', fields).then(keep)
export const signOut = () => call('/api/auth/logout', 'POST').then(() => { token = undefined })

export async function api(path, method = 'GET', body) {
  try {
    return await call('/api/' + path, method, body)
  } catch (error) {
    if (error.status !== 401) throw error
    await restore() // access token expired: renew once and retry
    return call('/api/' + path, method, body)
  }
}