import { beforeEach, describe, expect, it, vi } from 'vitest'
import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { renderWithProviders } from '../test/renderWithProviders'
import LoginPage from './LoginPage'
import { authApi } from '../api/endpoints'

vi.mock('../api/endpoints', () => ({
  authApi: { login: vi.fn(), register: vi.fn(), me: vi.fn() },
}))

describe('LoginPage', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    localStorage.clear()
  })

  it('no envía el formulario con campos vacíos', async () => {
    const user = userEvent.setup()
    renderWithProviders(<LoginPage />)

    await user.click(screen.getByRole('button', { name: /^entrar$/i }))

    expect(await screen.findByText(/el email es obligatorio/i)).toBeInTheDocument()
    expect(screen.getByText(/la contraseña es obligatoria/i)).toBeInTheDocument()
    expect(authApi.login).not.toHaveBeenCalled()
  })

  it('valida el formato del email', async () => {
    const user = userEvent.setup()
    renderWithProviders(<LoginPage />)

    await user.type(screen.getByLabelText(/email/i), 'no-es-email')
    await user.type(screen.getByLabelText(/contraseña/i), 'micontrasena')
    await user.click(screen.getByRole('button', { name: /^entrar$/i }))

    expect(await screen.findByText(/formato válido/i)).toBeInTheDocument()
    expect(authApi.login).not.toHaveBeenCalled()
  })

  it('envía las credenciales y guarda el token', async () => {
    const user = userEvent.setup()
    authApi.login.mockResolvedValue({
      accessToken: 'tok', tokenType: 'Bearer', expiresInSeconds: 28800,
      user: { id: 1, email: 'a@b.test', fullName: 'A', roles: ['ROLE_USER'] },
    })
    const { store } = renderWithProviders(<LoginPage />)

    await user.type(screen.getByLabelText(/email/i), 'a@b.test')
    await user.type(screen.getByLabelText(/contraseña/i), 'micontrasena')
    await user.click(screen.getByRole('button', { name: /^entrar$/i }))

    await vi.waitFor(() => expect(store.getState().auth.token).toBe('tok'))
    expect(authApi.login).toHaveBeenCalledWith({ email: 'a@b.test', password: 'micontrasena' })
    expect(localStorage.getItem('blossom.token')).toBe('tok')
  })

  it('muestra el error de credenciales que devuelve el backend', async () => {
    const user = userEvent.setup()
    authApi.login.mockRejectedValue({ status: 401, message: 'Credenciales invalidas', fieldErrors: {} })
    renderWithProviders(<LoginPage />)

    await user.type(screen.getByLabelText(/email/i), 'a@b.test')
    await user.type(screen.getByLabelText(/contraseña/i), 'micontrasena')
    await user.click(screen.getByRole('button', { name: /^entrar$/i }))

    expect(await screen.findByText(/credenciales invalidas/i)).toBeInTheDocument()
  })
})
