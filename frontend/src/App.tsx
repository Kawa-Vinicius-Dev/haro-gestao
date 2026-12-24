import { Navigate, Route, Routes } from 'react-router'
import { useAuth, type Visao } from '@/auth/AuthContext'
import { Layout } from '@/components/Layout'
import { Spinner } from '@/components/ui'
import { LoginPage } from '@/pages/LoginPage'
import { HojePage } from '@/pages/motoboy/HojePage'
import { GanhosPage } from '@/pages/motoboy/GanhosPage'
import { MeusValesPage } from '@/pages/motoboy/MeusValesPage'
import { InicioGestorPage } from '@/pages/gestor/InicioGestorPage'
import { JornadasPage } from '@/pages/gestor/JornadasPage'
import { FolhaPage } from '@/pages/gestor/FolhaPage'
import { FaturamentoPage } from '@/pages/gestor/FaturamentoPage'
import { ValesPage } from '@/pages/gestor/ValesPage'
import { EstoquePage } from '@/pages/gestor/EstoquePage'
import { ContagemPage } from '@/pages/gestor/ContagemPage'
import { ContagemDetalhePage } from '@/pages/gestor/ContagemDetalhePage'
import { ListaComprasPage } from '@/pages/gestor/ListaComprasPage'
import { EquipePage } from '@/pages/gestor/EquipePage'
import { ValoresPage } from '@/pages/gestor/ValoresPage'
import { ContaPage } from '@/pages/conta/ContaPage'
import { lazy, type ReactNode } from 'react'
const EmpresasPage = lazy(() => import('@/pages/admin/EmpresasPage').then((m) => ({ default: m.EmpresasPage })))
const RelatoriosPage = lazy(() => import('@/pages/dono/RelatoriosPage').then((m) => ({ default: m.RelatoriosPage })))
const LancamentosPage = lazy(() => import('@/pages/dono/LancamentosPage').then((m) => ({ default: m.LancamentosPage })))
const DashboardPage = lazy(() => import('@/pages/dono/DashboardPage').then((m) => ({ default: m.DashboardPage })))

const HOME: Record<Visao, ReactNode> = {
  MOTOBOY: <HojePage />,
  GESTOR: <InicioGestorPage />,
  DONO: <DashboardPage />,
  SUPER_ADMIN: <EmpresasPage />,
}

/** Libera a rota só para as visões indicadas (o dono na visão de gerente conta como GESTOR). */
function Somente({ visoes, children }: { visoes: Visao[]; children: ReactNode }) {
  const { visao, usuario } = useAuth()
  const permitido = visoes.includes(visao!) || (usuario?.papel === 'DONO' && visoes.includes('GESTOR'))
  return permitido ? children : <Navigate to="/" replace />
}

export function App() {
  const { usuario, visao, carregando } = useAuth()
  if (carregando) {
    return (
      <div className="flex min-h-dvh flex-col items-center justify-center gap-4">
        <img src="/logo.png" alt="" width={56} height={56} className="size-14 animate-pulse rounded-2xl" />
        <Spinner label="Abrindo…" />
      </div>
    )
  }
  if (!usuario || !visao) {
    return (
      <Routes>
        <Route path="*" element={<LoginPage />} />
      </Routes>
    )
  }

  const gestor: Visao[] = ['GESTOR']
  return (
    <Routes>
      <Route element={<Layout />}>
        <Route index element={HOME[visao]} />
        <Route path="motoboy/ganhos" element={<Somente visoes={['MOTOBOY']}><GanhosPage /></Somente>} />
        <Route path="motoboy/vales" element={<Somente visoes={['MOTOBOY']}><MeusValesPage /></Somente>} />

        <Route path="gestor/jornadas" element={<Somente visoes={gestor}><JornadasPage /></Somente>} />
        <Route path="gestor/faturamento" element={<Somente visoes={['GESTOR', 'DONO']}><FaturamentoPage /></Somente>} />
        <Route path="gestor/folha" element={<Somente visoes={gestor}><FolhaPage /></Somente>} />
        <Route path="gestor/vales" element={<Somente visoes={gestor}><ValesPage /></Somente>} />
        <Route path="gestor/estoque" element={<Somente visoes={gestor}><EstoquePage /></Somente>} />
        <Route path="gestor/estoque/contagem/:tipo" element={<Somente visoes={gestor}><ContagemPage /></Somente>} />
        <Route path="gestor/estoque/contagens/:id" element={<Somente visoes={gestor}><ContagemDetalhePage /></Somente>} />
        <Route path="gestor/estoque/compras" element={<Somente visoes={gestor}><ListaComprasPage /></Somente>} />
        <Route path="gestor/equipe" element={<Somente visoes={gestor}><EquipePage /></Somente>} />
        <Route path="gestor/valores" element={<Somente visoes={gestor}><ValoresPage /></Somente>} />

        <Route path="conta" element={<ContaPage />} />

        <Route path="dono/financeiro" element={<Somente visoes={['DONO']}><LancamentosPage /></Somente>} />
        <Route path="dono/relatorios" element={<Somente visoes={['DONO']}><RelatoriosPage /></Somente>} />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Route>
    </Routes>
  )
}
