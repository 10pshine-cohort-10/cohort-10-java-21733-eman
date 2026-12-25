import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import * as authApi from '../api/authApi'
import { clearToken, getToken, onTokenChange, setToken } from '../api/session'
import { AuthContext } from './useAuth'

export function AuthProvider({ children }) {
  const [token, setTokenState] = useState(getToken)
  const tokenRef = useRef(token)
  const attemptRef = useRef(0)

  const applyToken = useCallback((next) => {
    tokenRef.current = next
    setTokenState(next)
  }, [])

  // A session change made in another tab also cancels any sign-in still pending in this one.
  useEffect(
    () =>
      onTokenChange((next) => {
        attemptRef.current += 1
        applyToken(next)
      }),
    [applyToken],
  )

  const authenticate = useCallback(
    async (request, payload) => {
      const attempt = ++attemptRef.current
      const { data } = await request(payload)
      if (attempt !== attemptRef.current) {
        throw new Error('A newer sign-in replaced this request. Please try again.')
      }
      setToken(data.token)
      applyToken(data.token)
    },
    [applyToken],
  )

  const login = useCallback((credentials) => authenticate(authApi.login, credentials), [authenticate])
  const register = useCallback((details) => authenticate(authApi.register, details), [authenticate])

  const logout = useCallback(() => {
    attemptRef.current += 1
    // Only remove the credential this tab actually holds, never a newer sign-in.
    if (getToken() === tokenRef.current) clearToken()
    applyToken(null)
  }, [applyToken])

  const value = useMemo(() => ({ token, login, register, logout }), [token, login, register, logout])

  return <AuthContext value={value}>{children}</AuthContext>
}
