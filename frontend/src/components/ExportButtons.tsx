import { useState } from 'react'
import { FileSpreadsheet, FileText } from 'lucide-react'
import { api } from '@/api/client'
import { useToast } from './toast'
import { Button } from './ui'

type Query = Record<string, string | number | boolean | undefined | null>

/** Botões PDF/Excel com estado de carregamento por formato (a geração pode levar alguns segundos). */
export function ExportButtons({ path, query }: { path: string; query?: Query }) {
  const toast = useToast()
  const [gerando, setGerando] = useState<'PDF' | 'XLSX' | null>(null)
  async function baixar(formato: 'PDF' | 'XLSX') {
    setGerando(formato)
    try {
      await api.download(path, { ...query, formato })
    } catch (e) {
      toast.erro(e)
    } finally {
      setGerando(null)
    }
  }
  return (
    <>
      <Button variant="secondary" icon={<FileText className="size-4 text-red-600" />} loading={gerando === 'PDF'} onClick={() => baixar('PDF')}>PDF</Button>
      <Button variant="secondary" icon={<FileSpreadsheet className="size-4 text-emerald-600" />} loading={gerando === 'XLSX'} onClick={() => baixar('XLSX')}>Excel</Button>
    </>
  )
}
