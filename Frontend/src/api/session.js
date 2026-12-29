const TOKEN_KEY = 'cms.token'

export const getToken = () => localStorage.getItem(TOKEN_KEY)
export const setToken = (token) => localStorage.setItem(TOKEN_KEY, token)
export const clearToken = () => localStorage.removeItem(TOKEN_KEY)

// Fires when another tab signs in, signs out or replaces the session.
export function onTokenChange(callback) {
  const handleStorage = (event) => {
    if (event.key === null || event.key === TOKEN_KEY) callback(getToken())
  }
  window.addEventListener('storage', handleStorage)
  return () => window.removeEventListener('storage', handleStorage)
}
