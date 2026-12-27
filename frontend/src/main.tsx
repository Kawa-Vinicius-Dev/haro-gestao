import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { BrowserRouter } from 'react-router'
import { AuthProvider } from '@/auth/AuthContext'
import { ToastProvider } from '@/components/toast'
import { ConfirmProvider } from '@/components/confirm'
import { deveRecarregar } from '@/lib/recarregar'
import { App } from './App'
import './index.css'

const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      staleTime: 30_000,
      refetchOnWindowFocus: true,
      // Não insiste em erro do cliente (4xx): só tenta de novo em falha de rede ou do servidor.
      retry: (falhas, erro) => {
        const status = (erro as { status?: number }).status ?? 0
        return falhas < 2 && (status === 0 || status >= 500)
      },
    },
  },
})

window.addEventListener('vite:preloadError', (e) => {
  if (deveRecarregar(sessionStorage)) {
    e.preventDefault()
    window.location.reload()
  }
})

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <QueryClientProvider client={queryClient}>
      <ToastProvider>
        <BrowserRouter>
          <ConfirmProvider>
            <AuthProvider>
              <App />
            </AuthProvider>
          </ConfirmProvider>
        </BrowserRouter>
      </ToastProvider>
    </QueryClientProvider>
  </StrictMode>,
)
