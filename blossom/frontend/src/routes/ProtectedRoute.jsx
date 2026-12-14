import { useSelector } from 'react-redux'
import { Navigate, useLocation } from 'react-router-dom'
import { selectIsAuthenticated } from '../store/authSlice'

/**
 * Envuelve las rutas que exigen sesion. Guarda la ruta pedida en el estado de
 * navegacion para volver a ella despues del login, en lugar de dejar al usuario
 * en la portada.
 */
export default function ProtectedRoute({ children }) {
  const isAuthenticated = useSelector(selectIsAuthenticated)
  const location = useLocation()

  if (!isAuthenticated) {
    return <Navigate to="/login" replace state={{ from: location.pathname }} />
  }
  return children
}
