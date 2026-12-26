import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import * as authApi from '../api/authApi'
import { clearToken, getToken, onTokenChange, setToken } from '../api/session'
import { AuthContext } from './useAuth'

const LOGIN_SUPERSEDED = 'Another sign-in replaced this one. Please try again.'
const REGISTER_SUPERSEDED =
  'Your account was created, but another sign-in took over this tab. Please log in with your new credentials.'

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
    async (request, payload, supersededMessage) => {
      const attempt = ++attemptRef.current
      const startToken = getToken()
      const { data } = await request(payload)
      // Compare against the shared slot too: another tab may have changed it before our
      // storage notification arrived.
      if (attempt !== attemptRef.current || getToken() !== startToken) {
        throw new Error(supersededMessage)
      }
      setToken(data.token)
      applyToken(data.token)
    },
    [applyToken],
  )

  const login = useCallback(
    (credentials) => authenticate(authApi.login, credentials, LOGIN_SUPERSEDED),
    [authenticate],
  )
  const register = useCallback(
    (details) => authenticate(authApi.register, details, REGISTER_SUPERSEDED),
    [authenticate],
  )

  const logout = useCallback(() => {
    attemptRef.current += 1
    // Only remove the credential this tab actually holds, never a newer sign-in.
    if (getToken() === tokenRef.current) clearToken()
    applyToken(null)
  }, [applyToken])

  const value = useMemo(() => ({ token, login, register, logout }), [token, login, register, logout])

  return <AuthContext value={value}>{children}</AuthContext>
}
