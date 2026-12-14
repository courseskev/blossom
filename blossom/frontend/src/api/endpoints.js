import { client } from './client'
import { buildOrderPayload } from './contracts'

export const authApi = {
  register: (data) => client.post('/api/auth/register', data).then((r) => r.data),
  login: (data) => client.post('/api/auth/login', data).then((r) => r.data),
  me: () => client.get('/api/auth/me').then((r) => r.data),
}

export const productsApi = {
  search: (params) => client.get('/api/products', { params }).then((r) => r.data),
  byId: (id) => client.get(`/api/products/${id}`).then((r) => r.data),
  categories: () => client.get('/api/products/categories').then((r) => r.data),
}

export const ordersApi = {
  /** El payload lo arma contracts.js, no quien llama. */
  create: (type, data) =>
    client.post('/api/orders', buildOrderPayload(type, data)).then((r) => r.data),
  history: (params) => client.get('/api/orders', { params }).then((r) => r.data),
  byId: (id) => client.get(`/api/orders/${id}`).then((r) => r.data),
}
