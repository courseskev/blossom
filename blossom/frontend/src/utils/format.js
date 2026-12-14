const currency = new Intl.NumberFormat('es-ES', { style: 'currency', currency: 'EUR' })
const dateTime = new Intl.DateTimeFormat('es-ES', { dateStyle: 'medium', timeStyle: 'short' })

export function formatPrice(value) {
  return currency.format(Number(value ?? 0))
}

export function formatDate(value) {
  return value ? dateTime.format(new Date(value)) : ''
}
