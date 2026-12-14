import { createAsyncThunk, createSlice } from '@reduxjs/toolkit'
import { authApi } from '../api/endpoints'
import { clearToken, readToken, saveToken } from '../api/client'

/**
 * El token se guarda en localStorage para que la sesion sobreviva a un refresco
 * de pagina. El estado de Redux se inicializa a partir de el, y `restore`
 * confirma contra el backend que sigue siendo valido.
 */
const initialState = {
  user: null,
  token: readToken(),
  status: 'idle',
  error: null,
  fieldErrors: {},
}

export const login = createAsyncThunk('auth/login', async (credentials, { rejectWithValue }) => {
  try {
    return await authApi.login(credentials)
  } catch (error) {
    return rejectWithValue(error)
  }
})

export const register = createAsyncThunk('auth/register', async (data, { rejectWithValue }) => {
  try {
    return await authApi.register(data)
  } catch (error) {
    return rejectWithValue(error)
  }
})

/** Recupera la sesion de un token guardado; si ya no vale, la limpia. */
export const restore = createAsyncThunk('auth/restore', async (_, { rejectWithValue }) => {
  try {
    return await authApi.me()
  } catch (error) {
    return rejectWithValue(error)
  }
})

const authSlice = createSlice({
  name: 'auth',
  initialState,
  reducers: {
    logout(state) {
      clearToken()
      state.user = null
      state.token = null
      state.status = 'idle'
      state.error = null
      state.fieldErrors = {}
    },
    clearErrors(state) {
      state.error = null
      state.fieldErrors = {}
    },
  },
  extraReducers: (builder) => {
    const pending = (state) => {
      state.status = 'loading'
      state.error = null
      state.fieldErrors = {}
    }

    const authenticated = (state, action) => {
      state.status = 'succeeded'
      state.token = action.payload.accessToken
      state.user = action.payload.user
      saveToken(action.payload.accessToken)
    }

    const failed = (state, action) => {
      state.status = 'failed'
      state.error = action.payload?.message ?? 'No se pudo completar la operación'
      state.fieldErrors = action.payload?.fieldErrors ?? {}
    }

    builder
      .addCase(login.pending, pending)
      .addCase(login.fulfilled, authenticated)
      .addCase(login.rejected, failed)
      .addCase(register.pending, pending)
      .addCase(register.fulfilled, authenticated)
      .addCase(register.rejected, failed)
      .addCase(restore.fulfilled, (state, action) => {
        state.status = 'succeeded'
        state.user = action.payload
      })
      .addCase(restore.rejected, (state) => {
        // El token guardado ya no sirve: se descarta sin molestar al usuario.
        clearToken()
        state.token = null
        state.user = null
        state.status = 'idle'
      })
  },
})

export const { logout, clearErrors } = authSlice.actions
export const selectAuth = (state) => state.auth
export const selectIsAuthenticated = (state) => Boolean(state.auth.token)
export default authSlice.reducer
