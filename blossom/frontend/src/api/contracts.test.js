import { describe, expect, it } from 'vitest'
import {
  DELIVERY_OPTIONS, DELIVERY_TYPE, buildOrderPayload, deliveryDetailOf,
  deliveryOption, validateDeliveryField,
} from './contracts'

describe('contrato de entrega', () => {
  it('declara exactamente los discriminadores que acepta el backend', () => {
    // Si el backend cambiara los valores del @DiscriminatorValue, este test cae.
    expect(Object.values(DELIVERY_TYPE)).toEqual(['SHIPPED', 'PICKUP'])
  })

  it('cada tipo declara su propio campo', () => {
    expect(deliveryOption(DELIVERY_TYPE.SHIPPED).field).toBe('shippingAddress')
    expect(deliveryOption(DELIVERY_TYPE.PICKUP).field).toBe('pickupLocation')
  })

  it('falla ruidosamente ante un tipo desconocido', () => {
    expect(() => deliveryOption('TELEPORT')).toThrow(/desconocido/)
  })

  it('solo el envío a domicilio tiene coste de envío', () => {
    expect(deliveryOption(DELIVERY_TYPE.SHIPPED).hasShippingCost).toBe(true)
    expect(deliveryOption(DELIVERY_TYPE.PICKUP).hasShippingCost).toBe(false)
  })
})

describe('buildOrderPayload', () => {
  const items = [{ productId: 1, quantity: 2, name: 'ignorado', price: 10 }]

  it('arma el cuerpo de una orden con envío', () => {
    expect(buildOrderPayload(DELIVERY_TYPE.SHIPPED, { deliveryValue: 'Calle 1', items }))
      .toEqual({
        deliveryType: 'SHIPPED',
        shippingAddress: 'Calle 1',
        items: [{ productId: 1, quantity: 2 }],
      })
  })

  it('arma el cuerpo de una orden con retiro', () => {
    expect(buildOrderPayload(DELIVERY_TYPE.PICKUP, { deliveryValue: 'Tienda', items }))
      .toEqual({
        deliveryType: 'PICKUP',
        pickupLocation: 'Tienda',
        items: [{ productId: 1, quantity: 2 }],
      })
  })

  it('no envía campos del otro tipo', () => {
    const shipped = buildOrderPayload(DELIVERY_TYPE.SHIPPED, { deliveryValue: 'Calle', items })
    expect(shipped).not.toHaveProperty('pickupLocation')

    const pickup = buildOrderPayload(DELIVERY_TYPE.PICKUP, { deliveryValue: 'Tienda', items })
    expect(pickup).not.toHaveProperty('shippingAddress')
  })

  it('recorta espacios y descarta los campos sobrantes de la línea', () => {
    const payload = buildOrderPayload(DELIVERY_TYPE.SHIPPED, {
      deliveryValue: '  Calle 1  ', items,
    })
    expect(payload.shippingAddress).toBe('Calle 1')
    expect(Object.keys(payload.items[0])).toEqual(['productId', 'quantity'])
  })
})

describe('validateDeliveryField', () => {
  it('exige la dirección en los envíos y el punto en los retiros', () => {
    expect(validateDeliveryField(DELIVERY_TYPE.SHIPPED, '')).toMatch(/dirección/i)
    expect(validateDeliveryField(DELIVERY_TYPE.PICKUP, '   ')).toMatch(/punto de retiro/i)
  })

  it('acepta un valor correcto', () => {
    expect(validateDeliveryField(DELIVERY_TYPE.SHIPPED, 'Calle 1')).toBeNull()
  })

  it('rechaza un valor más largo de lo que admite el backend', () => {
    const option = deliveryOption(DELIVERY_TYPE.PICKUP)
    expect(validateDeliveryField(DELIVERY_TYPE.PICKUP, 'x'.repeat(option.maxLength + 1)))
      .toMatch(/No puede superar/)
  })
})

describe('deliveryDetailOf', () => {
  it('lee el dato propio de cada tipo en el historial', () => {
    expect(deliveryDetailOf({ deliveryType: 'SHIPPED', shippingAddress: 'Calle 1' }))
      .toEqual({ label: 'Envío a domicilio', value: 'Calle 1' })

    expect(deliveryDetailOf({ deliveryType: 'PICKUP', pickupLocation: 'Tienda' }))
      .toEqual({ label: 'Retiro en tienda', value: 'Tienda' })
  })

  it('hay metadatos para todos los tipos declarados', () => {
    expect(DELIVERY_OPTIONS.map((option) => option.value))
      .toEqual(Object.values(DELIVERY_TYPE))
  })
})
