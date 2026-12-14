import { Box, Button, Card, CardActions, CardContent, Chip, Typography } from '@mui/material'
import { Link as RouterLink } from 'react-router-dom'
import { formatPrice } from '../utils/format'

export default function ProductCard({ product, onAdd }) {
  const outOfStock = product.stock <= 0

  return (
    <Card variant="outlined" sx={{ height: '100%', display: 'flex', flexDirection: 'column' }}>
      <CardContent sx={{ flexGrow: 1 }}>
        <Chip label={product.category} size="small" sx={{ mb: 1 }} />
        <Typography variant="h2" sx={{ fontSize: '1.05rem', mb: 0.5 }}>{product.name}</Typography>
        <Typography variant="body2" color="text.secondary"
                    sx={{ display: '-webkit-box', WebkitLineClamp: 2, WebkitBoxOrient: 'vertical',
                          overflow: 'hidden', minHeight: 40 }}>
          {product.description}
        </Typography>
        <Box sx={{ mt: 1.5, display: 'flex', alignItems: 'baseline', gap: 1 }}>
          <Typography variant="h6" color="primary">{formatPrice(product.price)}</Typography>
          <Typography variant="caption" color={outOfStock ? 'error' : 'text.secondary'}>
            {outOfStock ? 'Sin stock' : `${product.stock} disponibles`}
          </Typography>
        </Box>
      </CardContent>
      <CardActions sx={{ px: 2, pb: 2, gap: 1 }}>
        <Button component={RouterLink} to={`/products/${product.id}`} size="small">
          Ver detalle
        </Button>
        <Button onClick={() => onAdd(product)} size="small" variant="contained"
                disabled={outOfStock}>
          Añadir
        </Button>
      </CardActions>
    </Card>
  )
}
