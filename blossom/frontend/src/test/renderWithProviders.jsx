import { configureStore } from '@reduxjs/toolkit'
import { ThemeProvider } from '@mui/material'
import { Provider } from 'react-redux'
import { MemoryRouter } from 'react-router-dom'
import { render } from '@testing-library/react'
import authReducer from '../store/authSlice'
import cartReducer from '../store/cartSlice'
import { theme } from '../theme'

/** Monta un componente con store, router y tema, como en la aplicacion real. */
export function renderWithProviders(ui, { preloadedState = {}, route = '/' } = {}) {
  const store = configureStore({
    reducer: { auth: authReducer, cart: cartReducer },
    preloadedState,
  })

  const result = render(
    <Provider store={store}>
      <ThemeProvider theme={theme}>
        <MemoryRouter initialEntries={[route]}>{ui}</MemoryRouter>
      </ThemeProvider>
    </Provider>,
  )

  return { ...result, store }
}
