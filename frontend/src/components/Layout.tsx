import { NavLink, Outlet } from 'react-router'
import {
  BarChart3, Banknote, Boxes, Building2, CalendarCheck, ClipboardList, FileSpreadsheet, Home, LogOut,
  Settings, ShoppingCart, Users, Wallet, ArrowLeftRight, Bike,
} from 'lucide-react'
import { Suspense, type ReactNode } from 'react'
import { useAuth, type Visao } from '@/auth/AuthContext'
import { Spinner, cx } from './ui'

interface NavItem {
  to: string
  label: string
  icon: ReactNode
  /** Aparece na barra inferior do celular (máx. 5). */
  mobile?: boolean
}

const ic = 'size-5'

export const NAV: Record<Visao, NavItem[]> = {
  MOTOBOY: [
    { to: '/', label: 'Hoje', icon: <Bike className={ic} />, mobile: true },
    { to: '/motoboy/ganhos', label: 'Ganhos', icon: <BarChart3 className={ic} />, mobile: true },
    { to: '/motoboy/vales', label: 'Vales', icon: <Wallet className={ic} />, mobile: true },
  ],
  GESTOR: [
    { to: '/', label: 'Início', icon: <Home className={ic} />, mobile: true },
    { to: '/gestor/jornadas', label: 'Turnos', icon: <CalendarCheck className={ic} />, mobile: true },
    { to: '/gestor/folha', label: 'Folha', icon: <ClipboardList className={ic} />, mobile: true },
    { to: '/gestor/estoque', label: 'Estoque', icon: <Boxes className={ic} />, mobile: true },
    { to: '/gestor/vales', label: 'Vales', icon: <Wallet className={ic} />, mobile: true },
    { to: '/gestor/estoque/compras', label: 'Lista de compras', icon: <ShoppingCart className={ic} /> },
    { to: '/gestor/equipe', label: 'Equipe', icon: <Users className={ic} /> },
    { to: '/gestor/valores', label: 'Valores', icon: <Settings className={ic} /> },
  ],
  DONO: [
    { to: '/', label: 'Dashboard', icon: <BarChart3 className={ic} />, mobile: true },
    { to: '/dono/financeiro', label: 'Lançamentos', icon: <Banknote className={ic} />, mobile: true },
    { to: '/dono/relatorios', label: 'Relatórios', icon: <FileSpreadsheet className={ic} />, mobile: true },
    { to: '/gestor/equipe', label: 'Equipe', icon: <Users className={ic} />, mobile: true },
    { to: '/gestor/valores', label: 'Valores', icon: <Settings className={ic} />, mobile: true },
  ],
  SUPER_ADMIN: [{ to: '/', label: 'Empresas', icon: <Building2 className={ic} />, mobile: true }],
}

export function Layout() {
  const { usuario, visao, podeTrocarVisao, trocarVisao, sair } = useAuth()
  if (!usuario || !visao) return null
  const itens = NAV[visao]
  const outraVisao: Visao = visao === 'DONO' ? 'GESTOR' : 'DONO'

  const TrocaVisao = podeTrocarVisao && (
    <button
      onClick={() => trocarVisao(outraVisao)}
      className="flex items-center gap-2 rounded-xl px-3 py-2 text-sm font-medium text-brand-700 ring-1 ring-brand-100 hover:bg-brand-50"
    >
      <ArrowLeftRight className="size-4" />
      {visao === 'DONO' ? 'Ver como gerente' : 'Voltar para o dono'}
    </button>
  )

  return (
    <div className="min-h-dvh lg:flex">
      {/* Sidebar (desktop) */}
      <aside className="no-print sticky top-0 hidden h-dvh w-64 shrink-0 flex-col border-r border-stone-200 bg-white px-4 py-5 lg:flex">
        <Marca empresa={usuario.empresaNome} />
        <nav className="mt-6 flex flex-1 flex-col gap-1">
          {itens.map((i) => (
            <NavLink
              key={i.to}
              to={i.to}
              end={i.to === '/' || i.to === '/gestor/estoque'}
              className={({ isActive }) =>
                cx('flex items-center gap-3 rounded-xl px-3 py-2.5 text-sm font-medium', isActive ? 'bg-brand-50 text-brand-700' : 'text-stone-600 hover:bg-stone-100')
              }
            >
              {i.icon}
              {i.label}
            </NavLink>
          ))}
        </nav>
        <div className="flex flex-col gap-2 border-t border-stone-100 pt-4">
          {TrocaVisao}
          <div className="px-1 text-sm">
            <p className="font-medium text-stone-800">{usuario.nome}</p>
            <p className="truncate text-xs text-stone-500">{usuario.email}</p>
          </div>
          <button onClick={sair} className="flex items-center gap-2 rounded-xl px-3 py-2 text-sm text-stone-600 hover:bg-stone-100">
            <LogOut className="size-4" /> Sair
          </button>
        </div>
      </aside>

      {/* Topo (celular) */}
      <header className="no-print sticky top-0 z-30 flex items-center justify-between border-b border-stone-200 bg-white/90 px-4 py-3 backdrop-blur lg:hidden">
        <Marca empresa={usuario.empresaNome} compacta />
        <div className="flex items-center gap-1">
          {podeTrocarVisao && (
            <button onClick={() => trocarVisao(outraVisao)} className="rounded-lg px-2.5 py-1.5 text-xs font-semibold text-brand-700 ring-1 ring-brand-100">
              {visao === 'DONO' ? 'Gerente' : 'Dono'}
            </button>
          )}
          <button onClick={sair} className="rounded-lg p-2 text-stone-500 hover:bg-stone-100" aria-label="Sair">
            <LogOut className="size-5" />
          </button>
        </div>
      </header>

      <main className="mx-auto w-full max-w-6xl flex-1 px-4 pb-28 pt-5 sm:px-6 lg:pb-10 lg:pt-8">
        <Suspense fallback={<Spinner />}>
          <Outlet />
        </Suspense>
      </main>

      {/* Barra inferior (celular) */}
      <nav className="no-print pb-safe fixed inset-x-0 bottom-0 z-30 border-t border-stone-200 bg-white lg:hidden">
        <div className="mx-auto flex max-w-lg">
          {itens.filter((i) => i.mobile).map((i) => (
            <NavLink
              key={i.to}
              to={i.to}
              end={i.to === '/' || i.to === '/gestor/estoque'}
              className={({ isActive }) =>
                cx('flex flex-1 flex-col items-center gap-0.5 py-2 text-[11px] font-medium', isActive ? 'text-brand-600' : 'text-stone-500')
              }
            >
              {i.icon}
              {i.label}
            </NavLink>
          ))}
        </div>
      </nav>
    </div>
  )
}

function Marca({ empresa, compacta }: { empresa: string | null; compacta?: boolean }) {
  return (
    <div className="flex items-center gap-2.5">
      <img src="/favicon.svg" alt="" className={compacta ? 'size-8' : 'size-9'} />
      <div className="leading-tight">
        <p className="font-bold text-stone-900">Haro Gestão</p>
        {empresa && <p className="text-xs text-stone-500">{empresa}</p>}
      </div>
    </div>
  )
}
