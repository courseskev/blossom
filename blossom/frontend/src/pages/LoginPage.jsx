import { useEffect, useState } from 'react'
import { Alert, Box, Button, Link, Paper, Stack, TextField, Typography } from '@mui/material'
import { useDispatch, useSelector } from 'react-redux'
import { Link as RouterLink, Navigate, useLocation } from 'react-router-dom'
import { clearErrors, login, selectAuth, selectIsAuthenticated } from '../store/authSlice'

export default function LoginPage() {
  const dispatch = useDispatch()
  const location = useLocation()
  const { status, error, fieldErrors } = useSelector(selectAuth)
  const isAuthenticated = useSelector(selectIsAuthenticated)

  const [form, setForm] = useState({ email: '', password: '' })
  const [touched, setTouched] = useState({})

  useEffect(() => () => { dispatch(clearErrors()) }, [dispatch])

  if (isAuthenticated) {
    return <Navigate to={location.state?.from ?? '/'} replace />
  }

  // Validacion local: evita un viaje al servidor para errores evidentes.
  const localErrors = {
    email: !form.email.trim()
      ? 'El email es obligatorio'
      : !/^\S+@\S+\.\S+$/.test(form.email) ? 'El email no tiene un formato válido' : null,
    password: !form.password ? 'La contraseña es obligatoria' : null,
  }
  const isValid = !localErrors.email && !localErrors.password

  const handleChange = (field) => (event) => {
    setForm({ ...form, [field]: event.target.value })
  }

  const handleSubmit = (event) => {
    event.preventDefault()
    setTouched({ email: true, password: true })
    if (isValid) {
      dispatch(login(form))
    }
  }

  const errorFor = (field) =>
    (touched[field] && localErrors[field]) || fieldErrors[field] || null

  return (
    <Box sx={{ maxWidth: 420, mx: 'auto' }}>
      <Paper sx={{ p: 4 }} variant="outlined">
        <Typography variant="h1" gutterBottom>Iniciar sesión</Typography>

        {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}

        <form onSubmit={handleSubmit} noValidate>
          <Stack spacing={2}>
            <TextField
              label="Email" type="email" value={form.email}
              onChange={handleChange('email')}
              onBlur={() => setTouched({ ...touched, email: true })}
              error={Boolean(errorFor('email'))} helperText={errorFor('email')}
              fullWidth autoFocus
            />
            <TextField
              label="Contraseña" type="password" value={form.password}
              onChange={handleChange('password')}
              onBlur={() => setTouched({ ...touched, password: true })}
              error={Boolean(errorFor('password'))} helperText={errorFor('password')}
              fullWidth
            />
            <Button type="submit" variant="contained" size="large"
                    disabled={status === 'loading'}>
              {status === 'loading' ? 'Entrando…' : 'Entrar'}
            </Button>
          </Stack>
        </form>

        <Typography variant="body2" sx={{ mt: 3 }}>
          ¿No tienes cuenta?{' '}
          <Link component={RouterLink} to="/register">Crear una</Link>
        </Typography>
      </Paper>
    </Box>
  )
}
