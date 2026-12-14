import { useEffect, useState } from 'react'
import {
  Alert, Box, Chip, CircularProgress, Divider, Pagination, Paper, Stack, Typography,
} from '@mui/material'
import { useSearchParams } from 'react-router-dom'
import { ordersApi } from '../api/endpoints'
import { DELIVERY_TYPE, deliveryDetailOf } from '../api/contracts'
import { formatDate, formatPrice } from '../utils/format'

export default function OrderHistoryPage() {
  const [searchParams] = useSearchParams()
  const justCreated = searchParams.get('created')

  const [page, setPage] = useState(0)
  const [data, setData] = useState(null)
  const [status, setStatus] = useState('loading')
  const [error, setError] = useState(null)

  useEffect(() => {
    setStatus('loading')
    ordersApi.history({ page, size: 10 })
      .then((result) => { setData(result); setStatus('succeeded') })
      .catch((requestError) => { setError(requestError.message); setStatus('failed') })
  }, [page])

  return (
    <Box>
      <Typography variant="h1" gutterBottom>Mis pedidos</Typography>

      {justCreated && (
        <Alert severity="success" sx={{ mb: 2 }}>
          Pedido #{justCreated} creado correctamente.
        </Alert>
      )}

      {status === 'loading' && (
        <Box sx={{ display: 'flex', justifyContent: 'center', py: 6 }}>
          <CircularProgress aria-label="Cargando pedidos" />
        </Box>
      )}

      {status === 'failed' && <Alert severity="error">{error}</Alert>}

      {status === 'succeeded' && data.content.length === 0 && (
        <Alert severity="info">Todavía no has hecho ningún pedido.</Alert>
      )}

      {status === 'succeeded' && data.content.map((order) => {
        // El dato propio del canal se lee por contrato, sin condicionales aqui.
        const delivery = deliveryDetailOf(order)

        return (
          <Paper key={order.id} variant="outlined" sx={{ p: 3, mb: 2 }}>
            <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1}
                   justifyContent="space-between" alignItems={{ sm: 'center' }}>
              <Box>
                <Typography variant="h2" sx={{ fontSize: '1.1rem' }}>
                  Pedido #{order.id}
                </Typography>
                <Typography variant="caption" color="text.secondary">
                  {formatDate(order.createdAt)}
                </Typography>
              </Box>
              <Chip
                label={delivery.label}
                color={order.deliveryType === DELIVERY_TYPE.SHIPPED ? 'primary' : 'secondary'}
                size="small"
              />
            </Stack>

            <Typography variant="body2" sx={{ mt: 1 }}>
              <strong>{delivery.label}:</strong> {delivery.value}
            </Typography>
            {order.trackingNumber && (
              <Typography variant="body2">Seguimiento: {order.trackingNumber}</Typography>
            )}

            <Divider sx={{ my: 2 }} />

            {order.items.map((item) => (
              <Box key={item.productId}
                   sx={{ display: 'flex', justifyContent: 'space-between', mb: 0.5 }}>
                <Typography variant="body2">
                  {item.productName} × {item.quantity}
                </Typography>
                <Typography variant="body2">{formatPrice(item.subtotal)}</Typography>
              </Box>
            ))}

            <Divider sx={{ my: 2 }} />

            <Stack spacing={0.5}>
              <Box sx={{ display: 'flex', justifyContent: 'space-between' }}>
                <Typography variant="body2" color="text.secondary">Subtotal</Typography>
                <Typography variant="body2">{formatPrice(order.itemsSubtotal)}</Typography>
              </Box>
              {order.shippingCost != null && (
                <Box sx={{ display: 'flex', justifyContent: 'space-between' }}>
                  <Typography variant="body2" color="text.secondary">Envío</Typography>
                  <Typography variant="body2">{formatPrice(order.shippingCost)}</Typography>
                </Box>
              )}
              <Box sx={{ display: 'flex', justifyContent: 'space-between' }}>
                <Typography variant="subtitle1"><strong>Total</strong></Typography>
                <Typography variant="subtitle1" color="primary">
                  <strong>{formatPrice(order.total)}</strong>
                </Typography>
              </Box>
            </Stack>
          </Paper>
        )
      })}

      {status === 'succeeded' && data.totalPages > 1 && (
        <Box sx={{ display: 'flex', justifyContent: 'center', mt: 3 }}>
          <Pagination count={data.totalPages} page={data.page + 1}
                      onChange={(_, value) => setPage(value - 1)} color="primary" />
        </Box>
      )}
    </Box>
  )
}
