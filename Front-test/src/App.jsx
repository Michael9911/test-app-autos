import { BrowserRouter } from 'react-router-dom'
import AppRouter from './routes/AppRouter'
import { AuthProvider } from './store/AuthContext'
import { CarProvider } from './store/CarContext'

function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <CarProvider>
          <AppRouter />
        </CarProvider>
      </AuthProvider>
    </BrowserRouter>
  )
}

export default App