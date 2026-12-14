import axios from 'axios'

export const TOKEN_KEY = 'blossom.token'

export const client = axios.create({
  baseURL: import.meta.env.VITE_API_URL ?? 'http://localhost:8080',
  headers: { 'Content-Type': 'application/json' },
})

/** Adjunta el token guardado a cada peticion, si lo hay. */
client.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY)
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

/**
 * Normaliza los errores a un objeto estable.
 *
 * El backend devuelve siempre la misma forma (status, message, fieldErrors), asi
 * que traducirla aqui evita que cada pantalla tenga que inspeccionar la respuesta
 * de axios.
 *
 * Un 401 limpia la sesion, salvo en los propios endpoints de autenticacion: ahi
 * un 401 significa "credenciales incorrectas", no "tu sesion caduco".
 */
client.interceptors.response.use(
  (response) => response,
  (error) => {
    const { response, config } = error
    const isAuthAttempt = config?.url?.includes('/api/auth/login')
      || config?.url?.includes('/api/auth/register')

    if (response?.status === 401 && !isAuthAttempt) {
      localStorage.removeItem(TOKEN_KEY)
    }

    return Promise.reject({
      status: response?.status ?? 0,
      message: response?.data?.message
        ?? (response ? 'Ha ocurrido un error inesperado' : 'No se pudo conectar con el servidor'),
      fieldErrors: response?.data?.fieldErrors ?? {},
    })
  },
)

export function saveToken(token) {
  localStorage.setItem(TOKEN_KEY, token)
}

export function clearToken() {
  localStorage.removeItem(TOKEN_KEY)
}

export function readToken() {
  return localStorage.getItem(TOKEN_KEY)
}
