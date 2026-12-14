import { useCallback, useEffect, useState } from 'react'
import { Alert, Box, CircularProgress, Grid, Pagination, Typography } from '@mui/material'
import { useDispatch } from 'react-redux'
import { productsApi } from '../api/endpoints'
import { addItem } from '../store/cartSlice'
import ProductCard from '../components/ProductCard'
import ProductFilters from '../components/ProductFilters'

const EMPTY_FILTERS = { name: '', category: '', minPrice: '', maxPrice: '' }
const PAGE_SIZE = 12

export default function ProductListPage() {
  const dispatch = useDispatch()

  const [filters, setFilters] = useState(EMPTY_FILTERS)
  const [categories, setCategories] = useState([])
  const [page, setPage] = useState(0)
  const [data, setData] = useState(null)
  const [status, setStatus] = useState('loading')
  const [error, setError] = useState(null)

  useEffect(() => {
    productsApi.categories().then(setCategories).catch(() => setCategories([]))
  }, [])

  const load = useCallback(async (currentFilters, currentPage) => {
    setStatus('loading')
    setError(null)
    try {
      // Los filtros vacios no se envian: el backend los trataria igual, pero asi
      // la URL de la peticion refleja lo que el usuario realmente filtro.
      const params = { page: currentPage, size: PAGE_SIZE }
      Object.entries(currentFilters).forEach(([key, value]) => {
        if (String(value).trim() !== '') params[key] = value
      })

      setData(await productsApi.search(params))
      setStatus('succeeded')
    } catch (requestError) {
      setError(requestError.message)
      setStatus('failed')
    }
  }, [])

  // Se espera a que el usuario deje de escribir antes de consultar.
  useEffect(() => {
    const timer = setTimeout(() => load(filters, page), 300)
    return () => clearTimeout(timer)
  }, [filters, page, load])

  const handleFilters = (next) => {
    setPage(0)
    setFilters(next)
  }

  return (
    <Box>
      <Typography variant="h1" gutterBottom>Catálogo</Typography>

      <ProductFilters values={filters} categories={categories}
                      onChange={handleFilters} onReset={() => handleFilters(EMPTY_FILTERS)} />

      {status === 'loading' && (
        <Box sx={{ display: 'flex', justifyContent: 'center', py: 6 }}>
          <CircularProgress aria-label="Cargando productos" />
        </Box>
      )}

      {status === 'failed' && <Alert severity="error">{error}</Alert>}

      {status === 'succeeded' && data?.content.length === 0 && (
        <Alert severity="info">No se encontraron productos con esos filtros.</Alert>
      )}

      {status === 'succeeded' && data?.content.length > 0 && (
        <>
          <Grid container spacing={2}>
            {data.content.map((product) => (
              <Grid size={{ xs: 12, sm: 6, md: 4, lg: 3 }} key={product.id}>
                <ProductCard product={product}
                             onAdd={(item) => dispatch(addItem({
                               productId: item.id, name: item.name,
                               price: Number(item.price), stock: item.stock,
                             }))} />
              </Grid>
            ))}
          </Grid>

          {data.totalPages > 1 && (
            <Box sx={{ display: 'flex', justifyContent: 'center', mt: 4 }}>
              <Pagination count={data.totalPages} page={data.page + 1}
                          onChange={(_, value) => setPage(value - 1)} color="primary" />
            </Box>
          )}
        </>
      )}
    </Box>
  )
}
