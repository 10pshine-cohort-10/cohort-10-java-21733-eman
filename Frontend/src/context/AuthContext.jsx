import { useCallback, useMemo, useState } from 'react'
import * as authApi from '../api/authApi'
import { clearToken, getToken, setToken } from '../api/session'
import { AuthContext } from './useAuth'

export function AuthProvider({ children }) {
  const [token, setTokenState] = useState(getToken)

  const authenticate = useCallback(async (request, payload) => {
    const { data } = await request(payload)
    setToken(data.token)
    setTokenState(data.token)
  }, [])

  const login = useCallback((credentials) => authenticate(authApi.login, credentials), [authenticate])
  const register = useCallback((details) => authenticate(authApi.register, details), [authenticate])

  const logout = useCallback(() => {
    clearToken()
    setTokenState(null)
  }, [])

  const value = useMemo(
    () => ({ isAuthenticated: Boolean(token), login, register, logout }),
    [token, login, register, logout],
  )

  return <AuthContext value={value}>{children}</AuthContext>
}
