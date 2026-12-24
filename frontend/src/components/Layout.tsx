import { Link, NavLink, Outlet, useLocation } from 'react-router'
import {
  ArrowLeftRight, Banknote, BarChart3, Bike, Boxes, Building2, CalendarCheck, ChevronRight, ClipboardList,
  FileSpreadsheet, Home, Receipt, LayoutGrid, LogOut, Settings, ShoppingCart, UserRound, Users, Wallet,
} from 'lucide-react'
import { Suspense, useEffect, useState, type ReactNode } from 'react'
import { useQuery } from '@tanstack/react-query'
import { useAuth, type Visao } from '@/auth/AuthContext'
import { api } from '@/api/client'
import type { ResumoGestor } from '@/api/types'
import { useConfirm } from './confirm'
import { Avatar, Sheet, Spinner, cx } from './ui'

type Contador = 'jornadas' | 'vales' | 'estoque' | 'faturamento'

interface NavItem {
  to: string
  label: string
  icon: ReactNode
  /** Fica na barra inferior do celular; o resto vai para "Mais". */
  barra?: boolean
  contador?: Contador
  grupo?: string
}

const ic = 'size-5'

export const NAV: Record<Visao, NavItem[]> = {
  MOTOBOY: [
    { to: '/', label: 'Hoje', icon: <Bike className={ic} />, barra: true },
    { to: '/motoboy/ganhos', label: 'Ganhos', icon: <BarChart3 className={ic} />, barra: true },
    { to: '/motoboy/vales', label: 'Vales', icon: <Wallet className={ic} />, barra: true },
    { to: '/conta', label: 'Conta', icon: <UserRound className={ic} />, barra: true },
  ],
  GESTOR: [
    { to: '/', label: 'Início', icon: <Home className={ic} />, barra: true, grupo: 'Operação' },
    { to: '/gestor/jornadas', label: 'Turnos', icon: <CalendarCheck className={ic} />, barra: true, contador: 'jornadas', grupo: 'Operação' },
    { to: '/gestor/vales', label: 'Vales', icon: <Wallet className={ic} />, barra: true, contador: 'vales', grupo: 'Operação' },
    { to: '/gestor/faturamento', label: 'Faturamento', icon: <Receipt className={ic} />, contador: 'faturamento', grupo: 'Operação' },
    { to: '/gestor/folha', label: 'Folha semanal', icon: <ClipboardList className={ic} />, grupo: 'Operação' },
    { to: '/gestor/estoque', label: 'Estoque', icon: <Boxes className={ic} />, barra: true, grupo: 'Estoque' },
    { to: '/gestor/estoque/compras', label: 'Lista de compras', icon: <ShoppingCart className={ic} />, contador: 'estoque', grupo: 'Estoque' },
    { to: '/gestor/equipe', label: 'Equipe', icon: <Users className={ic} />, grupo: 'Configurações' },
    { to: '/gestor/valores', label: 'Valores dos turnos', icon: <Settings className={ic} />, grupo: 'Configurações' },
  ],
  DONO: [
    { to: '/', label: 'Dashboard', icon: <BarChart3 className={ic} />, barra: true, grupo: 'Financeiro' },
    { to: '/dono/financeiro', label: 'Lançamentos', icon: <Banknote className={ic} />, barra: true, grupo: 'Financeiro' },
    { to: '/gestor/faturamento', label: 'Faturamento', icon: <Receipt className={ic} />, grupo: 'Financeiro' },
    { to: '/dono/relatorios', label: 'Relatórios', icon: <FileSpreadsheet className={ic} />, barra: true, grupo: 'Financeiro' },
    { to: '/gestor/equipe', label: 'Equipe', icon: <Users className={ic} />, grupo: 'Configurações' },
    { to: '/gestor/valores', label: 'Valores dos turnos', icon: <Settings className={ic} />, grupo: 'Configurações' },
  ],
  SUPER_ADMIN: [
    { to: '/', label: 'Empresas', icon: <Building2 className={ic} />, barra: true },
    { to: '/conta', label: 'Conta', icon: <UserRound className={ic} />, barra: true },
  ],
}

const ROTULO_VISAO: Record<Visao, string> = { MOTOBOY: 'Motoboy', GESTOR: 'Gerente', DONO: 'Dono', SUPER_ADMIN: 'Super admin' }
const fimExato = (to: string) => to === '/' || to === '/gestor/estoque'

/** Pendências do gestor para os contadores do menu (aproveita o mesmo cache da tela inicial). */
function useContadores(ativo: boolean): Record<Contador, number> {
  const q = useQuery({
    queryKey: ['resumo-gestor'],
    queryFn: () => api.get<ResumoGestor>('/financeiro/resumo-gestor'),
    enabled: ativo,
    refetchInterval: ativo ? 60_000 : false,
  })
  return {
    jornadas: q.data?.jornadasPendentes ?? 0,
    vales: q.data?.valesPendentes ?? 0,
    estoque: q.data?.itensAbaixoDoMinimo ?? 0,
    // Ontem ficou sem faturamento: aparece como pendência até o gerente lançar.
    faturamento: q.data && !q.data.faturamentoOntemLancado ? 1 : 0,
  }
}

function Contagem({ n, className }: { n: number; className?: string }) {
  if (n <= 0) return null
  return (
    <span className={cx('inline-flex min-w-5 items-center justify-center rounded-full bg-accent-600 px-1.5 text-[11px] leading-5 font-bold text-white tabular-nums', className)}>
      {n > 99 ? '99+' : n}
    </span>
  )
}

export function Layout() {
  const { usuario, visao, podeTrocarVisao, trocarVisao, sair } = useAuth()
  const confirmar = useConfirm()
  const [maisAberto, setMaisAberto] = useState(false)
  const location = useLocation()
  const contadores = useContadores(visao === 'GESTOR')

  useEffect(() => {
    setMaisAberto(false)
    window.scrollTo(0, 0)
  }, [location.pathname])

  if (!usuario || !visao) return null
  const itens = NAV[visao]
  const naBarra = itens.filter((i) => i.barra)
  const noMais = itens.filter((i) => !i.barra)
  const temMais = visao === 'GESTOR' || visao === 'DONO'
  const outraVisao: Visao = visao === 'DONO' ? 'GESTOR' : 'DONO'
  const pendenciasNoMais = noMais.reduce((s, i) => s + (i.contador ? contadores[i.contador] : 0), 0)

  async function pedirSaida() {
    if (await confirmar({ titulo: 'Sair do Haro Gestão?', confirmar: 'Sair' })) sair()
  }

  const grupos = itens.reduce<Record<string, NavItem[]>>((acc, i) => {
    const g = i.grupo ?? ''
    ;(acc[g] ??= []).push(i)
    return acc
  }, {})

  return (
    <div className="min-h-dvh lg:flex">
      {/* ---------------- Sidebar (desktop) ---------------- */}
      <aside className="no-print sticky top-0 hidden h-dvh w-68 shrink-0 flex-col border-r border-stone-200 bg-white lg:flex">
        <div className="px-5 pt-5 pb-4">
          <Marca empresa={usuario.empresaNome} />
        </div>
        {podeTrocarVisao && (
          <div className="px-4 pb-2">
            <TrocaVisao visao={visao} onTrocar={() => trocarVisao(outraVisao)} />
          </div>
        )}
        <nav className="flex flex-1 flex-col gap-5 overflow-y-auto px-3 py-3" aria-label="Menu principal">
          {Object.entries(grupos).map(([grupo, lista]) => (
            <div key={grupo}>
              {grupo && <p className="mb-1 px-3 text-[11px] font-semibold tracking-wider text-stone-400 uppercase">{grupo}</p>}
              <div className="flex flex-col gap-0.5">
                {lista.filter((i) => i.to !== '/conta').map((i) => (
                  <NavLink key={i.to} to={i.to} end={fimExato(i.to)}
                    className={({ isActive }) => cx(
                      'group flex items-center gap-3 rounded-xl px-3 py-2 text-sm font-medium transition',
                      isActive ? 'bg-brand-50 text-brand-700' : 'text-stone-600 hover:bg-stone-100 hover:text-stone-900',
                    )}>
                    <span className="opacity-90">{i.icon}</span>
                    <span className="flex-1">{i.label}</span>
                    {i.contador && <Contagem n={contadores[i.contador]} />}
                  </NavLink>
                ))}
              </div>
            </div>
          ))}
        </nav>
        <div className="border-t border-stone-100 p-3">
          <Link to="/conta" className="flex items-center gap-3 rounded-xl p-2 hover:bg-stone-100">
            <Avatar nome={usuario.nome} />
            <div className="min-w-0 flex-1 text-sm">
              <p className="truncate font-semibold text-stone-800">{usuario.nome}</p>
              <p className="truncate text-xs text-stone-500">{ROTULO_VISAO[usuario.papel]} · Minha conta</p>
            </div>
          </Link>
          <button onClick={pedirSaida} className="mt-1 flex w-full items-center gap-3 rounded-xl px-3 py-2 text-sm text-stone-600 hover:bg-stone-100">
            <LogOut className="size-4" /> Sair
          </button>
        </div>
      </aside>

      {/* ---------------- Topo (celular) ---------------- */}
      <header className="no-print sticky top-0 z-30 flex items-center justify-between gap-2 border-b border-stone-200/80 bg-white/90 px-4 py-2.5 backdrop-blur-md lg:hidden">
        <Marca empresa={usuario.empresaNome} compacta />
        <div className="flex items-center gap-1.5">
          {podeTrocarVisao && (
            <button onClick={() => trocarVisao(outraVisao)}
              className="flex items-center gap-1.5 rounded-full bg-brand-50 px-3 py-1.5 text-xs font-semibold text-brand-700 ring-1 ring-brand-100"
              aria-label={visao === 'DONO' ? 'Ver como gerente' : 'Voltar para a visão do dono'}>
              <ArrowLeftRight className="size-3.5" />
              {visao === 'DONO' ? 'Gerente' : 'Dono'}
            </button>
          )}
          <Link to="/conta" aria-label="Minha conta" className="rounded-full p-0.5 ring-2 ring-transparent hover:ring-stone-200">
            <Avatar nome={usuario.nome} className="size-8" />
          </Link>
        </div>
      </header>

      <main className="mx-auto w-full max-w-6xl flex-1 px-4 pt-5 pb-28 sm:px-6 lg:px-8 lg:pt-8 lg:pb-12">
        {visao === 'GESTOR' && usuario.papel === 'DONO' && (
          <button onClick={() => trocarVisao('DONO')}
            className="no-print mb-4 flex w-full items-center justify-between gap-2 rounded-xl bg-stone-900 px-4 py-2 text-left text-xs font-medium text-white lg:hidden">
            <span>Você está na visão do gerente</span>
            <span className="font-semibold text-brand-200">Voltar para o dono</span>
          </button>
        )}
        <Suspense fallback={<Spinner />}>
          <Outlet />
        </Suspense>
      </main>

      {/* ---------------- Barra inferior (celular) ---------------- */}
      <nav className="no-print pb-safe fixed inset-x-0 bottom-0 z-30 border-t border-stone-200 bg-white/95 backdrop-blur-md lg:hidden" aria-label="Menu principal">
        <div className="mx-auto flex max-w-lg">
          {naBarra.map((i) => (
            <NavLink key={i.to} to={i.to} end={fimExato(i.to)}
              className={({ isActive }) => cx('relative flex flex-1 flex-col items-center gap-0.5 pt-2 pb-1.5 text-[11px] font-medium transition', isActive ? 'text-brand-600' : 'text-stone-500')}>
              {({ isActive }) => (
                <>
                  <span className={cx('flex h-7 w-12 items-center justify-center rounded-full transition', isActive && 'bg-brand-50')}>{i.icon}</span>
                  {i.label}
                  {i.contador && <Contagem n={contadores[i.contador]} className="absolute top-1 left-1/2 ml-2.5" />}
                </>
              )}
            </NavLink>
          ))}
          {temMais && (
            <button onClick={() => setMaisAberto(true)}
              className={cx('relative flex flex-1 flex-col items-center gap-0.5 pt-2 pb-1.5 text-[11px] font-medium', noMais.some((i) => location.pathname.startsWith(i.to)) ? 'text-brand-600' : 'text-stone-500')}>
              <span className="flex h-7 w-12 items-center justify-center rounded-full"><LayoutGrid className={ic} /></span>
              Mais
              <Contagem n={pendenciasNoMais} className="absolute top-1 left-1/2 ml-2.5" />
            </button>
          )}
        </div>
      </nav>

      <Sheet open={maisAberto} onClose={() => setMaisAberto(false)} title="Mais opções">
        <div className="flex flex-col gap-1">
          {[...noMais, { to: '/conta', label: 'Minha conta', icon: <UserRound className={ic} /> } as NavItem].map((i) => (
            <Link key={i.to} to={i.to} className="flex items-center gap-3 rounded-xl px-2 py-3 text-[15px] font-medium text-stone-800 hover:bg-stone-50 active:bg-stone-100">
              <span className="flex size-10 items-center justify-center rounded-xl bg-stone-100 text-stone-600">{i.icon}</span>
              <span className="flex-1">{i.label}</span>
              {i.contador && <Contagem n={contadores[i.contador]} />}
              <ChevronRight className="size-4 text-stone-400" />
            </Link>
          ))}
          <button onClick={pedirSaida} className="mt-2 flex items-center gap-3 rounded-xl px-2 py-3 text-[15px] font-medium text-red-600 hover:bg-red-50">
            <span className="flex size-10 items-center justify-center rounded-xl bg-red-50"><LogOut className={ic} /></span>
            Sair
          </button>
        </div>
      </Sheet>
    </div>
  )
}

function TrocaVisao({ visao, onTrocar }: { visao: Visao; onTrocar: () => void }) {
  return (
    <div className="rounded-xl bg-stone-50 p-1 ring-1 ring-stone-200">
      <div className="grid grid-cols-2 gap-1 text-xs font-semibold" role="radiogroup" aria-label="Visão">
        {(['DONO', 'GESTOR'] as const).map((v) => (
          <button key={v} role="radio" aria-checked={visao === v} onClick={() => visao !== v && onTrocar()}
            className={cx('flex items-center justify-center gap-1.5 rounded-lg py-1.5 transition', visao === v ? 'bg-white text-brand-700 shadow-sm' : 'text-stone-500 hover:text-stone-800')}>
            {v === 'DONO' ? 'Visão do dono' : 'Visão gerente'}
          </button>
        ))}
      </div>
    </div>
  )
}

function Marca({ empresa, compacta }: { empresa: string | null; compacta?: boolean }) {
  return (
    <Link to="/" className="flex min-w-0 items-center gap-2.5">
      <img src="/logo.png" alt="" width={36} height={36} className={compacta ? 'size-8 rounded-lg' : 'size-9 rounded-xl'} />
      <div className="min-w-0 leading-tight">
        <p className="truncate font-bold tracking-tight text-stone-900">{empresa ?? 'Haro Gestão'}</p>
        <p className="text-xs text-stone-500">{empresa ? 'Haro Gestão' : 'Administração'}</p>
      </div>
    </Link>
  )
}
