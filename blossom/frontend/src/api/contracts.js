/**
 * Unica fuente del contrato de entrega en el frontend.
 *
 * Los valores de DELIVERY_TYPE deben coincidir exactamente con el discriminador
 * que espera el backend (campo `deliveryType` en POST /api/orders). Ningun
 * componente escribe "SHIPPED" o "PICKUP" a mano: si el backend cambiara el
 * discriminador, este archivo es el unico sitio que habria que tocar.
 */

export const DELIVERY_TYPE = {
  SHIPPED: 'SHIPPED',
  PICKUP: 'PICKUP',
}

/** Metadatos por tipo: etiqueta, campo propio y como validarlo. */
export const DELIVERY_OPTIONS = [
  {
    value: DELIVERY_TYPE.SHIPPED,
    label: 'Envío a domicilio',
    field: 'shippingAddress',
    fieldLabel: 'Dirección de envío',
    placeholder: 'Calle, número, ciudad',
    maxLength: 300,
    requiredMessage: 'La dirección de envío es obligatoria',
    hasShippingCost: true,
  },
  {
    value: DELIVERY_TYPE.PICKUP,
    label: 'Retiro en tienda',
    field: 'pickupLocation',
    fieldLabel: 'Punto de retiro',
    placeholder: 'Tienda Centro',
    maxLength: 200,
    requiredMessage: 'El punto de retiro es obligatorio',
    hasShippingCost: false,
  },
]

export function deliveryOption(type) {
  const option = DELIVERY_OPTIONS.find((candidate) => candidate.value === type)
  if (!option) {
    throw new Error(`Tipo de entrega desconocido: ${type}`)
  }
  return option
}

/**
 * Valida el campo propio del tipo elegido. Devuelve el mensaje de error, o null
 * si es valido. El formulario no decide que validar segun el tipo: lo pregunta aqui.
 */
export function validateDeliveryField(type, value) {
  const option = deliveryOption(type)
  const trimmed = (value ?? '').trim()

  if (!trimmed) {
    return option.requiredMessage
  }
  if (trimmed.length > option.maxLength) {
    return `No puede superar ${option.maxLength} caracteres`
  }
  return null
}

/**
 * Construye el cuerpo de POST /api/orders.
 *
 * El discriminador y el campo propio del subtipo se derivan del tipo, de modo
 * que el formulario nunca arma el payload por su cuenta.
 */
export function buildOrderPayload(type, { deliveryValue, items }) {
  const option = deliveryOption(type)

  return {
    deliveryType: option.value,
    [option.field]: (deliveryValue ?? '').trim(),
    items: items.map((item) => ({
      productId: item.productId,
      quantity: item.quantity,
    })),
  }
}

/** Lee de una orden del historial el dato propio de su canal de entrega. */
export function deliveryDetailOf(order) {
  const option = deliveryOption(order.deliveryType)
  return { label: option.label, value: order[option.field] }
}
