import { createContext, useCallback, useContext, useRef, useState, type ReactNode } from 'react'
import { AlertTriangle } from 'lucide-react'
import { Button, Sheet } from './ui'

interface Opcoes {
  titulo: string
  mensagem?: ReactNode
  confirmar?: string
  cancelar?: string
  perigo?: boolean
}

const ConfirmContext = createContext<(o: Opcoes) => Promise<boolean>>(async () => false)

/**
 * Substitui o window.confirm: diálogo no padrão visual do app, acessível e que funciona igual
 * no celular (o confirm nativo some em PWAs instalados em alguns navegadores).
 */
export function ConfirmProvider({ children }: { children: ReactNode }) {
  const [opcoes, setOpcoes] = useState<Opcoes | null>(null)
  const resolver = useRef<(v: boolean) => void>(() => {})

  const confirmar = useCallback((o: Opcoes) => {
    setOpcoes(o)
    return new Promise<boolean>((resolve) => {
      resolver.current = resolve
    })
  }, [])

  const fechar = useCallback((resposta: boolean) => {
    resolver.current(resposta)
    setOpcoes(null)
  }, [])

  return (
    <ConfirmContext.Provider value={confirmar}>
      {children}
      <Sheet
        open={opcoes !== null}
        onClose={() => fechar(false)}
        title={opcoes?.titulo ?? ''}
        footer={
          <>
            <Button variant="secondary" className="flex-1" onClick={() => fechar(false)}>{opcoes?.cancelar ?? 'Cancelar'}</Button>
            <Button variant={opcoes?.perigo ? 'danger' : 'primary'} className="flex-1" onClick={() => fechar(true)} autoFocus>
              {opcoes?.confirmar ?? 'Confirmar'}
            </Button>
          </>
        }
      >
        {opcoes?.mensagem && (
          <div className="flex gap-3 text-sm text-stone-600">
            {opcoes.perigo && <AlertTriangle className="mt-0.5 size-5 shrink-0 text-red-500" />}
            <div>{opcoes.mensagem}</div>
          </div>
        )}
      </Sheet>
    </ConfirmContext.Provider>
  )
}

export const useConfirm = () => useContext(ConfirmContext)
