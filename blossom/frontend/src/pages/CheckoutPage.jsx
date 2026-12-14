import { useState } from 'react'
import {
  Alert, Box, Button, Divider, FormControlLabel, Paper, Radio, RadioGroup,
  Stack, TextField, Typography,
} from '@mui/material'
import { useDispatch, useSelector } from 'react-redux'
import { Link as RouterLink, useNavigate } from 'react-router-dom'
import {
  DELIVERY_OPTIONS, DELIVERY_TYPE, deliveryOption, validateDeliveryField,
} from '../api/contracts'
import { ordersApi } from '../api/endpoints'
import { clearCart, selectCartItems, selectCartSubtotal } from '../store/cartSlice'
import { formatPrice } from '../utils/format'

/**
 * El coste de envio real lo calcula el backend; aqui solo se muestra una
 * estimacion para que el usuario vea el efecto de elegir envio a domicilio.
 */
const ESTIMATED_SHIPPING = 4.99

export default function CheckoutPage() {
  const dispatch = useDispatch()
  const navigate = useNavigate()
  const items = useSelector(selectCartItems)
  const subtotal = useSelector(selectCartSubtotal)

  const [deliveryType, setDeliveryType] = useState(DELIVERY_TYPE.SHIPPED)
  const [deliveryValue, setDeliveryValue] = useState('')
  const [touched, setTouched] = useState(false)
  const [status, setStatus] = useState('idle')
  const [error, setError] = useState(null)

  if (items.length === 0 && status !== 'succeeded') {
    return (
      <Box>
        <Typography variant="h1" gutterBottom>Finalizar compra</Typography>
        <Alert severity="info" sx={{ mb: 2 }}>No hay nada que comprar.</Alert>
        <Button component={RouterLink} to="/" variant="contained">Ver catálogo</Button>
      </Box>
    )
  }

  // Los campos y su validacion los decide el contrato, no este formulario.
  const option = deliveryOption(deliveryType)
  const fieldError = validateDeliveryField(deliveryType, deliveryValue)
  const total = subtotal + (option.hasShippingCost ? ESTIMATED_SHIPPING : 0)

  const handleTypeChange = (event) => {
    setDeliveryType(event.target.value)
    setDeliveryValue('')
    setTouched(false)
  }

  const handleSubmit = async (event) => {
    event.preventDefault()
    setTouched(true)
    if (fieldError) return

    setStatus('loading')
    setError(null)
    try {
      const order = await ordersApi.create(deliveryType, {
        deliveryValue,
        items: items.map((item) => ({ productId: item.productId, quantity: item.quantity })),
      })
      dispatch(clearCart())
      setStatus('succeeded')
      navigate(`/orders?created=${order.id}`)
    } catch (requestError) {
      setError(requestError.message)
      setStatus('failed')
    }
  }

  return (
    <Box sx={{ maxWidth: 640 }}>
      <Typography variant="h1" gutterBottom>Finalizar compra</Typography>

      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}

      <Paper variant="outlined" sx={{ p: 3 }}>
        <form onSubmit={handleSubmit} noValidate>
          <Typography variant="h2" gutterBottom>Entrega</Typography>

          <RadioGroup value={deliveryType} onChange={handleTypeChange}>
            {DELIVERY_OPTIONS.map((candidate) => (
              <FormControlLabel key={candidate.value} value={candidate.value}
                                control={<Radio />} label={candidate.label} />
            ))}
          </RadioGroup>

          <TextField
            label={option.fieldLabel}
            placeholder={option.placeholder}
            value={deliveryValue}
            onChange={(event) => setDeliveryValue(event.target.value)}
            onBlur={() => setTouched(true)}
            error={touched && Boolean(fieldError)}
            helperText={touched ? fieldError : ' '}
            fullWidth sx={{ mt: 2 }}
          />

          <Divider sx={{ my: 3 }} />

          <Typography variant="h2" gutterBottom>Resumen</Typography>
          <Stack spacing={0.5}>
            {items.map((item) => (
              <Box key={item.productId} sx={{ display: 'flex', justifyContent: 'space-between' }}>
                <Typography variant="body2">{item.name} × {item.quantity}</Typography>
                <Typography variant="body2">{formatPrice(item.price * item.quantity)}</Typography>
              </Box>
            ))}
            <Divider sx={{ my: 1 }} />
            <Box sx={{ display: 'flex', justifyContent: 'space-between' }}>
              <Typography variant="body2">Subtotal</Typography>
              <Typography variant="body2">{formatPrice(subtotal)}</Typography>
            </Box>
            <Box sx={{ display: 'flex', justifyContent: 'space-between' }}>
              <Typography variant="body2">Envío</Typography>
              <Typography variant="body2">
                {option.hasShippingCost ? formatPrice(ESTIMATED_SHIPPING) : 'Gratis'}
              </Typography>
            </Box>
            <Box sx={{ display: 'flex', justifyContent: 'space-between', mt: 1 }}>
              <Typography variant="h6">Total</Typography>
              <Typography variant="h6" color="primary" data-testid="checkout-total">
                {formatPrice(total)}
              </Typography>
            </Box>
          </Stack>

          <Button type="submit" variant="contained" size="large" fullWidth sx={{ mt: 3 }}
                  disabled={status === 'loading'}>
            {status === 'loading' ? 'Confirmando…' : 'Confirmar pedido'}
          </Button>
        </form>
      </Paper>
    </Box>
  )
}
