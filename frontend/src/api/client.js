const BASE_URL = import.meta.env.VITE_API_URL ?? 'http://localhost:8080/api'
const TOKEN_KEY = 'hospital.token'

export const getToken = () => localStorage.getItem(TOKEN_KEY)
export const setToken = (token) =>
  token ? localStorage.setItem(TOKEN_KEY, token) : localStorage.removeItem(TOKEN_KEY)

/** message is safe to show to the user; fieldErrors maps a form field to its message. */
export class ApiError extends Error {
  constructor(status, message, fieldErrors = {}) {
    super(message)
    this.status = status
    this.fieldErrors = fieldErrors
  }
}

async function request(method, path, body) {
  const token = getToken()
  let response
  try {
    response = await fetch(BASE_URL + path, {
      method,
      headers: {
        ...(body !== undefined && { 'Content-Type': 'application/json' }),
        ...(token && { Authorization: `Bearer ${token}` }),
      },
      body: body === undefined ? undefined : JSON.stringify(body),
    })
  } catch {
    throw new ApiError(0, 'Cannot reach the server. Check that the backend is running.')
  }

  const data = await response.json().catch(() => null)
  if (response.ok) return data

  // The session ended: AuthContext listens for this and shows the login page
  if (response.status === 401 && token) window.dispatchEvent(new Event('session-expired'))
  throw new ApiError(response.status, data?.message || 'Something went wrong. Please try again.', data?.fieldErrors)
}

/** Paths are relative to /api, for example api.get('/patient/doctors'). */
export const api = {
  get: (path) => request('GET', path),
  post: (path, body) => request('POST', path, body),
  put: (path, body) => request('PUT', path, body),
  delete: (path) => request('DELETE', path),
}
