import { beforeEach, describe, expect, it, vi } from 'vitest'
import { screen } from '@testing-library/react'
import { renderWithProviders } from '../test/renderWithProviders'
import OrderHistoryPage from './OrderHistoryPage'
import { ordersApi } from '../api/endpoints'

vi.mock('../api/endpoints', () => ({
  ordersApi: { history: vi.fn() },
}))

const shipped = {
  id: 1, deliveryType: 'SHIPPED', status: 'CREATED',
  itemsSubtotal: 40, total: 44.99, shippingAddress: 'Calle 1', shippingCost: 4.99,
  trackingNumber: null, pickupLocation: null, createdAt: '2026-12-14T10:00:00Z',
  items: [{ productId: 1, productName: 'Teclado', quantity: 2, unitPrice: 20, subtotal: 40 }],
}

const pickup = {
  id: 2, deliveryType: 'PICKUP', status: 'CREATED',
  itemsSubtotal: 20, total: 20, shippingAddress: null, shippingCost: null,
  trackingNumber: null, pickupLocation: 'Tienda Centro', createdAt: '2026-12-14T11:00:00Z',
  items: [{ productId: 1, productName: 'Teclado', quantity: 1, unitPrice: 20, subtotal: 20 }],
}

const page = (content) => ({
  content, page: 0, size: 10, totalElements: content.length, totalPages: 1,
  first: true, last: true,
})

describe('OrderHistoryPage', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    localStorage.clear()
  })

  it('renderiza correctamente un pedido de cada tipo', async () => {
    ordersApi.history.mockResolvedValue(page([pickup, shipped]))
    renderWithProviders(<OrderHistoryPage />)

    expect(await screen.findByText('Pedido #1')).toBeInTheDocument()
    expect(screen.getByText('Pedido #2')).toBeInTheDocument()

    // Cada uno muestra el dato propio de su canal, leído del contrato.
    expect(screen.getByText('Calle 1')).toBeInTheDocument()
    expect(screen.getByText('Tienda Centro')).toBeInTheDocument()
  })

  it('solo el pedido con envío muestra el coste de envío', async () => {
    ordersApi.history.mockResolvedValue(page([shipped, pickup]))
    renderWithProviders(<OrderHistoryPage />)

    await screen.findByText('Pedido #1')
    // Solo una de las dos tarjetas tiene linea de envio.
    expect(screen.getAllByText(/^Envío$/)).toHaveLength(1)
    expect(screen.getByText('4,99 €')).toBeInTheDocument()
    // El total con envio es 44,99 y el de retiro 20,00 (que ademas es su subtotal).
    expect(screen.getByText('44,99 €')).toBeInTheDocument()
    expect(screen.getAllByText('20,00 €').length).toBeGreaterThan(0)
  })

  it('muestra el aviso cuando no hay pedidos', async () => {
    ordersApi.history.mockResolvedValue(page([]))
    renderWithProviders(<OrderHistoryPage />)

    expect(await screen.findByText(/todavía no has hecho ningún pedido/i)).toBeInTheDocument()
  })

  it('muestra el error si falla la carga', async () => {
    ordersApi.history.mockRejectedValue({ message: 'Se requiere autenticación' })
    renderWithProviders(<OrderHistoryPage />)

    expect(await screen.findByText(/se requiere autenticación/i)).toBeInTheDocument()
  })

  it('confirma el pedido recién creado', async () => {
    ordersApi.history.mockResolvedValue(page([shipped]))
    renderWithProviders(<OrderHistoryPage />, { route: '/orders?created=1' })

    expect(await screen.findByText(/pedido #1 creado correctamente/i)).toBeInTheDocument()
  })
})
