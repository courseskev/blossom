import { beforeEach, describe, expect, it, vi } from 'vitest'
import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { renderWithProviders } from '../test/renderWithProviders'
import ProductListPage from './ProductListPage'
import { productsApi } from '../api/endpoints'

vi.mock('../api/endpoints', () => ({
  productsApi: { search: vi.fn(), categories: vi.fn() },
}))

const page = (content, extra = {}) => ({
  content, page: 0, size: 12, totalElements: content.length, totalPages: 1,
  first: true, last: true, ...extra,
})

const products = [
  { id: 1, name: 'Clean Code', description: 'd', category: 'books', price: 41.9, stock: 18 },
  { id: 2, name: 'Teclado', description: 'd', category: 'electronics', price: 119.99, stock: 25 },
]

describe('ProductListPage', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    localStorage.clear()
    productsApi.categories.mockResolvedValue(['books', 'electronics'])
  })

  it('muestra el indicador de carga y luego los productos', async () => {
    productsApi.search.mockResolvedValue(page(products))
    renderWithProviders(<ProductListPage />)

    expect(screen.getByLabelText(/cargando productos/i)).toBeInTheDocument()

    expect(await screen.findByText('Clean Code')).toBeInTheDocument()
    expect(screen.getByText('Teclado')).toBeInTheDocument()
  })

  it('muestra un aviso cuando no hay resultados', async () => {
    productsApi.search.mockResolvedValue(page([]))
    renderWithProviders(<ProductListPage />)

    expect(await screen.findByText(/no se encontraron productos/i)).toBeInTheDocument()
  })

  it('muestra el error si la petición falla', async () => {
    productsApi.search.mockRejectedValue({ message: 'No se pudo conectar con el servidor' })
    renderWithProviders(<ProductListPage />)

    expect(await screen.findByText(/no se pudo conectar con el servidor/i)).toBeInTheDocument()
  })

  it('escribir en el filtro de nombre dispara una nueva consulta', async () => {
    const user = userEvent.setup()
    productsApi.search.mockResolvedValue(page(products))
    renderWithProviders(<ProductListPage />)

    await screen.findByText('Clean Code')
    await user.type(screen.getByLabelText(/buscar por nombre/i), 'clean')

    await waitFor(() => {
      expect(productsApi.search).toHaveBeenLastCalledWith(
        expect.objectContaining({ name: 'clean', page: 0, size: 12 }),
      )
    })
  })

  it('no envía los filtros vacíos', async () => {
    productsApi.search.mockResolvedValue(page(products))
    renderWithProviders(<ProductListPage />)

    await waitFor(() => expect(productsApi.search).toHaveBeenCalled())
    expect(productsApi.search).toHaveBeenLastCalledWith({ page: 0, size: 12 })
  })

  it('añadir un producto lo mete en el carrito', async () => {
    const user = userEvent.setup()
    productsApi.search.mockResolvedValue(page(products))
    const { store } = renderWithProviders(<ProductListPage />)

    await screen.findByText('Clean Code')
    await user.click(screen.getAllByRole('button', { name: /^añadir$/i })[0])

    expect(store.getState().cart.items).toEqual([
      { productId: 1, name: 'Clean Code', price: 41.9, stock: 18, quantity: 1 },
    ])
  })
})
