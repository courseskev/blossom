import { useEffect, useState } from 'react'
import { Alert, Box, Button, Link, Paper, Stack, TextField, Typography } from '@mui/material'
import { useDispatch, useSelector } from 'react-redux'
import { Link as RouterLink, Navigate } from 'react-router-dom'
import { clearErrors, register, selectAuth, selectIsAuthenticated } from '../store/authSlice'

const MIN_PASSWORD = 8

export default function RegisterPage() {
  const dispatch = useDispatch()
  const { status, error, fieldErrors } = useSelector(selectAuth)
  const isAuthenticated = useSelector(selectIsAuthenticated)

  const [form, setForm] = useState({ fullName: '', email: '', password: '' })
  const [touched, setTouched] = useState({})

  useEffect(() => () => { dispatch(clearErrors()) }, [dispatch])

  if (isAuthenticated) {
    return <Navigate to="/" replace />
  }

  // Las mismas reglas que valida el backend, para avisar antes de enviar.
  const localErrors = {
    fullName: !form.fullName.trim() ? 'El nombre es obligatorio' : null,
    email: !form.email.trim()
      ? 'El email es obligatorio'
      : !/^\S+@\S+\.\S+$/.test(form.email) ? 'El email no tiene un formato válido' : null,
    password: !form.password
      ? 'La contraseña es obligatoria'
      : form.password.length < MIN_PASSWORD
        ? `La contraseña debe tener al menos ${MIN_PASSWORD} caracteres`
        : null,
  }
  const isValid = Object.values(localErrors).every((value) => value === null)

  const handleChange = (field) => (event) => setForm({ ...form, [field]: event.target.value })

  const handleSubmit = (event) => {
    event.preventDefault()
    setTouched({ fullName: true, email: true, password: true })
    if (isValid) {
      dispatch(register(form))
    }
  }

  const errorFor = (field) =>
    (touched[field] && localErrors[field]) || fieldErrors[field] || null

  return (
    <Box sx={{ maxWidth: 420, mx: 'auto' }}>
      <Paper sx={{ p: 4 }} variant="outlined">
        <Typography variant="h1" gutterBottom>Crear cuenta</Typography>

        {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}

        <form onSubmit={handleSubmit} noValidate>
          <Stack spacing={2}>
            <TextField
              label="Nombre completo" value={form.fullName}
              onChange={handleChange('fullName')}
              onBlur={() => setTouched({ ...touched, fullName: true })}
              error={Boolean(errorFor('fullName'))} helperText={errorFor('fullName')}
              fullWidth autoFocus
            />
            <TextField
              label="Email" type="email" value={form.email}
              onChange={handleChange('email')}
              onBlur={() => setTouched({ ...touched, email: true })}
              error={Boolean(errorFor('email'))} helperText={errorFor('email')}
              fullWidth
            />
            <TextField
              label="Contraseña" type="password" value={form.password}
              onChange={handleChange('password')}
              onBlur={() => setTouched({ ...touched, password: true })}
              error={Boolean(errorFor('password'))}
              helperText={errorFor('password') ?? `Mínimo ${MIN_PASSWORD} caracteres`}
              fullWidth
            />
            <Button type="submit" variant="contained" size="large"
                    disabled={status === 'loading'}>
              {status === 'loading' ? 'Creando…' : 'Crear cuenta'}
            </Button>
          </Stack>
        </form>

        <Typography variant="body2" sx={{ mt: 3 }}>
          ¿Ya tienes cuenta?{' '}
          <Link component={RouterLink} to="/login">Iniciar sesión</Link>
        </Typography>
      </Paper>
    </Box>
  )
}
