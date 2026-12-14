import { useEffect, useState } from 'react'
import {
  Alert, Box, Button, Chip, CircularProgress, Paper, Stack, TextField, Typography,
} from '@mui/material'
import { useDispatch } from 'react-redux'
import { Link as RouterLink, useParams } from 'react-router-dom'
import { productsApi } from '../api/endpoints'
import { addItem } from '../store/cartSlice'
import { formatPrice } from '../utils/format'

export default function ProductDetailPage() {
  const { id } = useParams()
  const dispatch = useDispatch()

  const [product, setProduct] = useState(null)
  const [quantity, setQuantity] = useState(1)
  const [status, setStatus] = useState('loading')
  const [error, setError] = useState(null)
  const [added, setAdded] = useState(false)

  useEffect(() => {
    setStatus('loading')
    productsApi.byId(id)
      .then((found) => { setProduct(found); setStatus('succeeded') })
      .catch((requestError) => { setError(requestError.message); setStatus('failed') })
  }, [id])

  if (status === 'loading') {
    return (
      <Box sx={{ display: 'flex', justifyContent: 'center', py: 6 }}>
        <CircularProgress aria-label="Cargando producto" />
      </Box>
    )
  }

  if (status === 'failed') {
    return (
      <Box>
        <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>
        <Button component={RouterLink} to="/">Volver al catálogo</Button>
      </Box>
    )
  }

  const outOfStock = product.stock <= 0

  return (
    <Box sx={{ maxWidth: 680 }}>
      <Button component={RouterLink} to="/" sx={{ mb: 2 }}>← Volver al catálogo</Button>

      <Paper variant="outlined" sx={{ p: 4 }}>
        <Chip label={product.category} size="small" sx={{ mb: 1.5 }} />
        <Typography variant="h1" gutterBottom>{product.name}</Typography>
        <Typography color="text.secondary" paragraph>{product.description}</Typography>

        <Typography variant="h4" color="primary" sx={{ my: 2 }}>
          {formatPrice(product.price)}
        </Typography>

        <Typography variant="body2" color={outOfStock ? 'error' : 'text.secondary'} gutterBottom>
          {outOfStock ? 'Sin stock' : `${product.stock} unidades disponibles`}
        </Typography>

        {added && <Alert severity="success" sx={{ my: 2 }}>Añadido al carrito.</Alert>}

        <Stack direction="row" spacing={2} sx={{ mt: 3 }} alignItems="center">
          <TextField label="Cantidad" type="number" size="small" value={quantity}
                     onChange={(event) => setQuantity(Math.max(1, Number(event.target.value)))}
                     slotProps={{ htmlInput: { min: 1, max: product.stock } }}
                     sx={{ width: 120 }} disabled={outOfStock} />
          <Button variant="contained" size="large" disabled={outOfStock}
                  onClick={() => {
                    dispatch(addItem({
                      productId: product.id, name: product.name,
                      price: Number(product.price), stock: product.stock, quantity,
                    }))
                    setAdded(true)
                  }}>
            Añadir al carrito
          </Button>
        </Stack>
      </Paper>
    </Box>
  )
}
