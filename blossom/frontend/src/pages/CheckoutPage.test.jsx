import { beforeEach, describe, expect, it, vi } from 'vitest'
import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { renderWithProviders } from '../test/renderWithProviders'
import CheckoutPage from './CheckoutPage'
import { ordersApi } from '../api/endpoints'

vi.mock('../api/endpoints', () => ({
  ordersApi: { create: vi.fn() },
}))

const cartState = {
  cart: { items: [{ productId: 1, name: 'Teclado', price: 20, stock: 10, quantity: 2 }] },
  auth: { user: { email: 'a@b.test' }, token: 'token', status: 'idle', error: null, fieldErrors: {} },
}

describe('CheckoutPage', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    localStorage.clear()
  })

  it('cambiar el tipo de entrega cambia el campo pedido', async () => {
    const user = userEvent.setup()
    renderWithProviders(<CheckoutPage />, { preloadedState: cartState })

    // Por defecto, envío a domicilio.
    expect(screen.getByLabelText(/dirección de envío/i)).toBeInTheDocument()
    expect(screen.queryByLabelText(/punto de retiro/i)).not.toBeInTheDocument()

    await user.click(screen.getByRole('radio', { name: /retiro en tienda/i }))

    expect(screen.getByLabelText(/punto de retiro/i)).toBeInTheDocument()
    expect(screen.queryByLabelText(/dirección de envío/i)).not.toBeInTheDocument()
  })

  it('el total refleja el envío solo en entrega a domicilio', async () => {
    const user = userEvent.setup()
    renderWithProviders(<CheckoutPage />, { preloadedState: cartState })

    // 2 x 20 = 40 de subtotal, + 4,99 de envío
    expect(screen.getByTestId('checkout-total')).toHaveTextContent('44,99')

    await user.click(screen.getByRole('radio', { name: /retiro en tienda/i }))
    expect(screen.getByTestId('checkout-total')).toHaveTextContent('40,00')
  })

  it('no envía el pedido si falta el dato del tipo elegido', async () => {
    const user = userEvent.setup()
    renderWithProviders(<CheckoutPage />, { preloadedState: cartState })

    await user.click(screen.getByRole('button', { name: /confirmar pedido/i }))

    expect(await screen.findByText(/la dirección de envío es obligatoria/i)).toBeInTheDocument()
    expect(ordersApi.create).not.toHaveBeenCalled()
  })

  it('valida el campo del otro tipo al cambiar de entrega', async () => {
    const user = userEvent.setup()
    renderWithProviders(<CheckoutPage />, { preloadedState: cartState })

    await user.click(screen.getByRole('radio', { name: /retiro en tienda/i }))
    await user.click(screen.getByRole('button', { name: /confirmar pedido/i }))

    expect(await screen.findByText(/el punto de retiro es obligatorio/i)).toBeInTheDocument()
    expect(ordersApi.create).not.toHaveBeenCalled()
  })

  it('envía el pedido con el tipo y el valor correctos', async () => {
    const user = userEvent.setup()
    ordersApi.create.mockResolvedValue({ id: 7 })
    renderWithProviders(<CheckoutPage />, { preloadedState: cartState })

    await user.type(screen.getByLabelText(/dirección de envío/i), 'Calle 1')
    await user.click(screen.getByRole('button', { name: /confirmar pedido/i }))

    await waitFor(() => {
      expect(ordersApi.create).toHaveBeenCalledWith('SHIPPED', {
        deliveryValue: 'Calle 1',
        items: [{ productId: 1, quantity: 2 }],
      })
    })
  })

  it('muestra el error del backend si el pedido falla', async () => {
    const user = userEvent.setup()
    ordersApi.create.mockRejectedValue({ message: 'Stock insuficiente de Teclado' })
    renderWithProviders(<CheckoutPage />, { preloadedState: cartState })

    await user.type(screen.getByLabelText(/punto de retiro|dirección de envío/i), 'Calle 1')
    await user.click(screen.getByRole('button', { name: /confirmar pedido/i }))

    expect(await screen.findByText(/stock insuficiente de teclado/i)).toBeInTheDocument()
  })
})
