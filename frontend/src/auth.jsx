import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react'
import { api, loadSession, saveSession, setUnauthorizedHandler } from './api.js'

const AuthContext = createContext(null)
export const useAuth = () => useContext(AuthContext)

export function AuthProvider({ children }) {
  const [session, setSession] = useState(loadSession)

  const logout = useCallback(() => { saveSession(null); setSession(null) }, [])
  useEffect(() => setUnauthorizedHandler(logout), [logout])

  const login = useCallback(async (email, password) => {
    const s = await api('/auth/login', { method: 'POST', body: { email, password } })
    if (s.role === 'DONOR') {
      throw { message: 'Donor accounts use the mobile app. This website is for hospital staff and administrators.' }
    }
    saveSession(s); setSession(s)
    return s
  }, [])

  /** Merge changed fields (e.g. the name after editing the account) into the stored session. */
  const updateSession = useCallback((patch) => {
    setSession((cur) => { const next = { ...cur, ...patch }; saveSession(next); return next })
  }, [])

  const value = useMemo(() => ({ session, user: session, login, logout, updateSession }), [session, login, logout, updateSession])
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export const homeFor = (role) =>
  role === 'ADMIN' ? '/admin/hospitals' : role === 'HOSPITAL_STAFF' ? '/hospital' : '/mobile'
