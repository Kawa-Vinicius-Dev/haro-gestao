import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import { api, setUnauthorizedHandler, tokenStorage } from '@/api/client'
import type { LoginResponse, Papel, Usuario } from '@/api/types'

/** Visão ativa: o dono pode alternar para a visão operacional do gestor. */
export type Visao = 'MOTOBOY' | 'GESTOR' | 'DONO' | 'SUPER_ADMIN'

interface AuthState {
  usuario: Usuario | null
  carregando: boolean
  visao: Visao | null
  podeTrocarVisao: boolean
  trocarVisao: (v: Visao) => void
  entrar: (email: string, senha: string) => Promise<Usuario>
  /** Troca o token atual (ex.: depois de trocar a própria senha, que encerra as outras sessões). */
  renovarSessao: (r: LoginResponse) => void
  sair: () => void
}

const AuthContext = createContext<AuthState | null>(null)
const VISAO_KEY = 'haro.visao'

function visaoInicial(papel: Papel): Visao {
  if (papel === 'DONO') {
    try {
      const salva = localStorage.getItem(VISAO_KEY)
      if (salva === 'GESTOR' || salva === 'DONO') return salva
    } catch {
      /* ignora */
    }
  }
  return papel
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const queryClient = useQueryClient()
  const [usuario, setUsuario] = useState<Usuario | null>(null)
  const [carregando, setCarregando] = useState(() => tokenStorage.get() !== null)
  const [visao, setVisao] = useState<Visao | null>(null)

  const sair = useCallback(() => {
    tokenStorage.clear()
    setUsuario(null)
    setVisao(null)
    queryClient.clear()
  }, [queryClient])

  useEffect(() => {
    setUnauthorizedHandler(sair)
    if (!tokenStorage.get()) return
    api
      .get<Usuario>('/usuarios/me')
      .then((u) => {
        setUsuario(u)
        setVisao(visaoInicial(u.papel))
      })
      .catch(() => sair())
      .finally(() => setCarregando(false))
  }, [sair])

  const entrar = useCallback(async (email: string, senha: string) => {
    const r = await api.post<LoginResponse>('/auth/login', { email, senha })
    tokenStorage.set(r.token)
    setUsuario(r.usuario)
    setVisao(visaoInicial(r.usuario.papel))
    return r.usuario
  }, [])

  const renovarSessao = useCallback((r: LoginResponse) => {
    tokenStorage.set(r.token)
    setUsuario(r.usuario)
  }, [])

  const trocarVisao = useCallback((v: Visao) => {
    setVisao(v)
    try {
      localStorage.setItem(VISAO_KEY, v)
    } catch {
      /* ignora */
    }
  }, [])

  const value = useMemo<AuthState>(
    () => ({
      usuario,
      carregando,
      visao,
      podeTrocarVisao: usuario?.papel === 'DONO',
      trocarVisao,
      entrar,
      renovarSessao,
      sair,
    }),
    [usuario, carregando, visao, trocarVisao, entrar, renovarSessao, sair],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth() {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth precisa estar dentro de AuthProvider')
  return ctx
}
