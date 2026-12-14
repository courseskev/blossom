import {
  Alert, Box, Button, IconButton, Paper, Stack, Table, TableBody, TableCell,
  TableHead, TableRow, TextField, Typography,
} from '@mui/material'
import DeleteIcon from '@mui/icons-material/Delete'
import { useDispatch, useSelector } from 'react-redux'
import { Link as RouterLink, useNavigate } from 'react-router-dom'
import { clearCart, removeItem, selectCartItems, selectCartSubtotal, setQuantity } from '../store/cartSlice'
import { selectIsAuthenticated } from '../store/authSlice'
import { formatPrice } from '../utils/format'

export default function CartPage() {
  const dispatch = useDispatch()
  const navigate = useNavigate()
  const items = useSelector(selectCartItems)
  const subtotal = useSelector(selectCartSubtotal)
  const isAuthenticated = useSelector(selectIsAuthenticated)

  if (items.length === 0) {
    return (
      <Box>
        <Typography variant="h1" gutterBottom>Carrito</Typography>
        <Alert severity="info" sx={{ mb: 2 }}>Tu carrito está vacío.</Alert>
        <Button component={RouterLink} to="/" variant="contained">Ver catálogo</Button>
      </Box>
    )
  }

  return (
    <Box>
      <Typography variant="h1" gutterBottom>Carrito</Typography>

      <Paper variant="outlined" sx={{ overflowX: 'auto' }}>
        <Table>
          <TableHead>
            <TableRow>
              <TableCell>Producto</TableCell>
              <TableCell align="right">Precio</TableCell>
              <TableCell align="center">Cantidad</TableCell>
              <TableCell align="right">Subtotal</TableCell>
              <TableCell />
            </TableRow>
          </TableHead>
          <TableBody>
            {items.map((item) => (
              <TableRow key={item.productId}>
                <TableCell>{item.name}</TableCell>
                <TableCell align="right">{formatPrice(item.price)}</TableCell>
                <TableCell align="center">
                  <TextField type="number" size="small" value={item.quantity}
                             onChange={(event) => dispatch(setQuantity({
                               productId: item.productId, quantity: Number(event.target.value),
                             }))}
                             slotProps={{ htmlInput: {
                               min: 0, max: item.stock, 'aria-label': `Cantidad de ${item.name}`,
                             } }}
                             sx={{ width: 90 }} />
                </TableCell>
                <TableCell align="right">{formatPrice(item.price * item.quantity)}</TableCell>
                <TableCell align="right">
                  <IconButton aria-label={`Quitar ${item.name}`}
                              onClick={() => dispatch(removeItem(item.productId))}>
                    <DeleteIcon />
                  </IconButton>
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </Paper>

      <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2}
             justifyContent="space-between" alignItems={{ sm: 'center' }} sx={{ mt: 3 }}>
        <Button onClick={() => dispatch(clearCart())} color="inherit">Vaciar carrito</Button>
        <Box sx={{ textAlign: { sm: 'right' } }}>
          <Typography variant="h6">Subtotal: {formatPrice(subtotal)}</Typography>
          <Typography variant="caption" color="text.secondary">
            El coste de envío se calcula en el siguiente paso.
          </Typography>
          <Box sx={{ mt: 1 }}>
            <Button variant="contained" size="large"
                    onClick={() => navigate(isAuthenticated ? '/checkout' : '/login',
                                            { state: { from: '/checkout' } })}>
              {isAuthenticated ? 'Continuar' : 'Entrar para comprar'}
            </Button>
          </Box>
        </Box>
      </Stack>
    </Box>
  )
}
