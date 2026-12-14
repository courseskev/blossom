import { beforeEach, describe, expect, it } from 'vitest'
import reducer, {
  addItem, clearCart, removeItem, selectCartCount, selectCartSubtotal, setQuantity,
} from './cartSlice'

const product = { productId: 1, name: 'Teclado', price: 20, stock: 5 }

describe('carrito', () => {
  let state

  beforeEach(() => {
    localStorage.clear()
    state = { items: [] }
  })

  it('añade un producto', () => {
    const next = reducer(state, addItem(product))
    expect(next.items).toHaveLength(1)
    expect(next.items[0].quantity).toBe(1)
  })

  it('añadir el mismo producto suma cantidad en vez de duplicar la línea', () => {
    let next = reducer(state, addItem(product))
    next = reducer(next, addItem(product))

    expect(next.items).toHaveLength(1)
    expect(next.items[0].quantity).toBe(2)
  })

  it('nunca supera el stock disponible', () => {
    // El backend rechazaria con 409; se corta antes.
    const next = reducer(state, addItem({ ...product, quantity: 99 }))
    expect(next.items[0].quantity).toBe(5)
  })

  it('cambia la cantidad', () => {
    let next = reducer(state, addItem(product))
    next = reducer(next, setQuantity({ productId: 1, quantity: 3 }))
    expect(next.items[0].quantity).toBe(3)
  })

  it('poner cantidad cero quita la línea', () => {
    let next = reducer(state, addItem(product))
    next = reducer(next, setQuantity({ productId: 1, quantity: 0 }))
    expect(next.items).toHaveLength(0)
  })

  it('quita un producto', () => {
    let next = reducer(state, addItem(product))
    next = reducer(next, removeItem(1))
    expect(next.items).toHaveLength(0)
  })

  it('vacía el carrito', () => {
    let next = reducer(state, addItem(product))
    next = reducer(next, addItem({ ...product, productId: 2, name: 'Ratón' }))
    next = reducer(next, clearCart())
    expect(next.items).toHaveLength(0)
  })

  it('calcula total de unidades y subtotal', () => {
    let next = reducer(state, addItem({ ...product, quantity: 2 }))
    next = reducer(next, addItem({ productId: 2, name: 'Ratón', price: 15, stock: 3 }))

    const root = { cart: next }
    expect(selectCartCount(root)).toBe(3)
    expect(selectCartSubtotal(root)).toBe(55)
  })

  it('persiste en localStorage', () => {
    reducer(state, addItem(product))
    expect(JSON.parse(localStorage.getItem('blossom.cart'))).toHaveLength(1)
  })
})
