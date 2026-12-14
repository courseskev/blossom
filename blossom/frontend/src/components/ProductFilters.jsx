import { Button, Grid, MenuItem, Paper, TextField } from '@mui/material'

export default function ProductFilters({ values, categories, onChange, onReset }) {
  const handle = (field) => (event) => onChange({ ...values, [field]: event.target.value })

  return (
    <Paper variant="outlined" sx={{ p: 2, mb: 3 }}>
      <Grid container spacing={2} alignItems="center">
        <Grid size={{ xs: 12, sm: 6, md: 4 }}>
          <TextField label="Buscar por nombre" value={values.name}
                     onChange={handle('name')} fullWidth size="small" />
        </Grid>
        <Grid size={{ xs: 12, sm: 6, md: 3 }}>
          <TextField label="Categoría" value={values.category} onChange={handle('category')}
                     select fullWidth size="small">
            <MenuItem value="">Todas</MenuItem>
            {categories.map((category) => (
              <MenuItem key={category} value={category}>{category}</MenuItem>
            ))}
          </TextField>
        </Grid>
        <Grid size={{ xs: 6, sm: 3, md: 2 }}>
          <TextField label="Precio mín." type="number" value={values.minPrice}
                     onChange={handle('minPrice')} fullWidth size="small"
                     slotProps={{ htmlInput: { min: 0, step: '0.01' } }} />
        </Grid>
        <Grid size={{ xs: 6, sm: 3, md: 2 }}>
          <TextField label="Precio máx." type="number" value={values.maxPrice}
                     onChange={handle('maxPrice')} fullWidth size="small"
                     slotProps={{ htmlInput: { min: 0, step: '0.01' } }} />
        </Grid>
        <Grid size={{ xs: 12, md: 1 }}>
          <Button onClick={onReset} fullWidth size="small">Limpiar</Button>
        </Grid>
      </Grid>
    </Paper>
  )
}
