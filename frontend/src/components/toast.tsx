import { createContext, useCallback, useContext, useState, type ReactNode } from 'react'
import { CheckCircle2, XCircle } from 'lucide-react'

type Toast = { id: number; tipo: 'ok' | 'erro'; texto: string }
const ToastContext = createContext<(tipo: Toast['tipo'], texto: string) => void>(() => {})

export function ToastProvider({ children }: { children: ReactNode }) {
  const [toasts, setToasts] = useState<Toast[]>([])
  const mostrar = useCallback((tipo: Toast['tipo'], texto: string) => {
    const id = Date.now() + Math.random()
    setToasts((t) => [...t, { id, tipo, texto }])
    setTimeout(() => setToasts((t) => t.filter((x) => x.id !== id)), tipo === 'erro' ? 6000 : 3500)
  }, [])
  return (
    <ToastContext.Provider value={mostrar}>
      {children}
      <div className="pointer-events-none fixed inset-x-0 top-3 z-[60] flex flex-col items-center gap-2 px-4">
        {toasts.map((t) => (
          <div key={t.id} role={t.tipo === 'erro' ? 'alert' : 'status'} className="animate-toast-in pointer-events-auto flex max-w-md items-center gap-2.5 rounded-2xl bg-stone-900 px-4 py-3 text-sm font-medium text-white shadow-xl ring-1 ring-white/10">
            {t.tipo === 'ok' ? <CheckCircle2 className="size-5 shrink-0 text-emerald-400" /> : <XCircle className="size-5 shrink-0 text-red-400" />}
            {t.texto}
          </div>
        ))}
      </div>
    </ToastContext.Provider>
  )
}

export function useToast() {
  const mostrar = useContext(ToastContext)
  return {
    ok: (texto: string) => mostrar('ok', texto),
    erro: (e: unknown) => mostrar('erro', (e as { message?: string })?.message ?? String(e)),
  }
}
