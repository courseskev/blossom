import { AppBar, Badge, Box, Button, Container, IconButton, Toolbar, Typography } from '@mui/material'
import ShoppingCartIcon from '@mui/icons-material/ShoppingCart'
import StorefrontIcon from '@mui/icons-material/Storefront'
import { useDispatch, useSelector } from 'react-redux'
import { Link as RouterLink, Outlet, useNavigate } from 'react-router-dom'
import { logout, selectAuth, selectIsAuthenticated } from '../store/authSlice'
import { selectCartCount } from '../store/cartSlice'

export default function Layout() {
  const dispatch = useDispatch()
  const navigate = useNavigate()
  const { user } = useSelector(selectAuth)
  const isAuthenticated = useSelector(selectIsAuthenticated)
  const cartCount = useSelector(selectCartCount)

  const handleLogout = () => {
    dispatch(logout())
    navigate('/')
  }

  return (
    <Box sx={{ minHeight: '100vh', display: 'flex', flexDirection: 'column' }}>
      <AppBar position="sticky" color="inherit" elevation={0}
              sx={{ borderBottom: 1, borderColor: 'divider' }}>
        <Toolbar sx={{ gap: 1 }}>
          <StorefrontIcon color="primary" />
          <Typography variant="h6" component={RouterLink} to="/"
                      sx={{ flexGrow: 1, textDecoration: 'none', color: 'inherit', fontWeight: 700 }}>
            Blossom
          </Typography>

          <IconButton component={RouterLink} to="/cart" aria-label="Carrito">
            <Badge badgeContent={cartCount} color="primary">
              <ShoppingCartIcon />
            </Badge>
          </IconButton>

          {isAuthenticated ? (
            <>
              <Button component={RouterLink} to="/orders" size="small">Mis pedidos</Button>
              <Typography variant="body2" sx={{ display: { xs: 'none', sm: 'block' }, mx: 1 }}>
                {user?.fullName ?? user?.email}
              </Typography>
              <Button onClick={handleLogout} size="small">Salir</Button>
            </>
          ) : (
            <>
              <Button component={RouterLink} to="/login" size="small">Entrar</Button>
              <Button component={RouterLink} to="/register" size="small" variant="contained">
                Crear cuenta
              </Button>
            </>
          )}
        </Toolbar>
      </AppBar>

      <Container maxWidth="lg" sx={{ flexGrow: 1, py: 4 }}>
        <Outlet />
      </Container>
    </Box>
  )
}
