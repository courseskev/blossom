import { createSlice } from '@reduxjs/toolkit'

const STORAGE_KEY = 'blossom.cart'

/**
 * El carrito se guarda en localStorage para que no se pierda al refrescar.
 * La lectura va en try/catch: un valor corrupto no debe impedir que cargue la
 * aplicacion, simplemente se empieza con el carrito vacio.
 */
function loadItems() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY)
    const parsed = raw ? JSON.parse(raw) : []
    return Array.isArray(parsed) ? parsed : []
  } catch {
    return []
  }
}

function persist(items) {
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(items))
  } catch {
    // Sin almacenamiento disponible el carrito sigue funcionando en memoria.
  }
}

const cartSlice = createSlice({
  name: 'cart',
  initialState: { items: loadItems() },
  reducers: {
    /** Si el producto ya esta, suma cantidad en vez de duplicar la linea. */
    addItem(state, action) {
      const { productId, name, price, stock, quantity = 1 } = action.payload
      const existing = state.items.find((item) => item.productId === productId)

      if (existing) {
        existing.quantity = Math.min(existing.quantity + quantity, stock)
      } else {
        state.items.push({ productId, name, price, stock, quantity: Math.min(quantity, stock) })
      }
      persist(state.items)
    },

    setQuantity(state, action) {
      const { productId, quantity } = action.payload
      const item = state.items.find((candidate) => candidate.productId === productId)
      if (!item) return

      if (quantity <= 0) {
        state.items = state.items.filter((candidate) => candidate.productId !== productId)
      } else {
        // No se deja pedir mas de lo que hay: el backend lo rechazaria con 409.
        item.quantity = Math.min(quantity, item.stock)
      }
      persist(state.items)
    },

    removeItem(state, action) {
      state.items = state.items.filter((item) => item.productId !== action.payload)
      persist(state.items)
    },

    clearCart(state) {
      state.items = []
      persist(state.items)
    },
  },
})

export const { addItem, setQuantity, removeItem, clearCart } = cartSlice.actions

export const selectCartItems = (state) => state.cart.items
export const selectCartCount = (state) =>
  state.cart.items.reduce((total, item) => total + item.quantity, 0)
export const selectCartSubtotal = (state) =>
  state.cart.items.reduce((total, item) => total + item.price * item.quantity, 0)

export default cartSlice.reducer
