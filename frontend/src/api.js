// Thin fetch wrapper: adds the JWT, parses errors into { message, fields, status }.
const TOKEN_KEY = 'bdc.session'

export function loadSession() {
  try { return JSON.parse(localStorage.getItem(TOKEN_KEY)) } catch { return null }
}
export function saveSession(s) {
  try { s ? localStorage.setItem(TOKEN_KEY, JSON.stringify(s)) : localStorage.removeItem(TOKEN_KEY) } catch { /* ignore */ }
}

let onUnauthorized = () => {}
export const setUnauthorizedHandler = (fn) => { onUnauthorized = fn }

export async function api(path, { method = 'GET', body } = {}) {
  const session = loadSession()
  const headers = {}
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  if (session?.token) headers.Authorization = `Bearer ${session.token}`

  let res
  try {
    res = await fetch(`/api${path}`, { method, headers, body: body !== undefined ? JSON.stringify(body) : undefined })
  } catch {
    throw { message: 'Cannot reach the server. Is the backend running?', status: 0 }
  }
  const data = res.status === 204 ? null : await res.json().catch(() => null)
  if (!res.ok) {
    // 401 on a protected call = token expired / account blocked → force logout (not for the login call itself)
    if (res.status === 401 && session && path !== '/auth/login') onUnauthorized()
    const fallback = res.status >= 500
      ? `Server error (${res.status}). Check that the backend is running on port 8081 and read its console.`
      : `Request refused (${res.status}).`
    throw { message: data?.message || fallback, fields: data?.fields || {}, status: res.status }
  }
  return data
}

/** Download a file (e.g. CSV) from a protected endpoint: fetch with the JWT, then save the blob. */
export async function download(path, fallbackName) {
  const session = loadSession()
  let res
  try {
    res = await fetch(`/api${path}`, { headers: session?.token ? { Authorization: `Bearer ${session.token}` } : {} })
  } catch {
    throw { message: 'Cannot reach the server. Is the backend running?', status: 0 }
  }
  if (!res.ok) {
    const data = await res.json().catch(() => null)
    throw { message: data?.message || `Download failed (${res.status}).`, status: res.status }
  }
  const match = /filename="?([^";]+)"?/i.exec(res.headers.get('Content-Disposition') || '')
  const url = URL.createObjectURL(await res.blob())
  const a = document.createElement('a')
  a.href = url; a.download = match ? match[1] : fallbackName
  document.body.appendChild(a); a.click(); a.remove()
  URL.revokeObjectURL(url)
}
