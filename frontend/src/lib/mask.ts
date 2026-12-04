/**
 * Máscaras de entrada no padrão brasileiro. Cada máscara recebe o texto digitado e devolve o texto
 * formatado; as funções parse* convertem de volta para o valor que vai para a API.
 */

const milhar = (inteiro: string) => inteiro.replace(/\B(?=(\d{3})+(?!\d))/g, '.')
const soDigitos = (s: string) => s.replace(/\D/g, '')

/* ---------- Moeda (digitação estilo maquininha: 1 → 0,01 · 12 → 0,12 · 1234 → 12,34) ---------- */

/** Até R$ 99.999.999,99 (limite do backend). */
const MAX_CENTAVOS = 9_999_999_999

export function centavosDeTexto(texto: string): number | null {
  const d = soDigitos(texto).replace(/^0+(?=\d)/, '')
  if (d === '') return null
  return Math.min(Number(d), MAX_CENTAVOS)
}

/** 1234.5 → "1.234,50" (sem o "R$"). */
export function formatarMoeda(valor: number | null | undefined): string {
  if (valor == null || Number.isNaN(valor)) return ''
  const centavos = Math.round(valor * 100)
  const inteiro = Math.floor(Math.abs(centavos) / 100).toString()
  const frac = (Math.abs(centavos) % 100).toString().padStart(2, '0')
  return `${centavos < 0 ? '-' : ''}${milhar(inteiro)},${frac}`
}

/** Texto digitado → valor em reais (ou null se vazio). */
export function parseMoeda(texto: string): number | null {
  const c = centavosDeTexto(texto)
  return c == null ? null : c / 100
}

/* ---------- Quantidade decimal (kg, L, un): vírgula como separador, até N casas ---------- */

/**
 * Sem separador de milhar de propósito: assim ponto e vírgula significam sempre "decimal"
 * (o teclado numérico do iOS mostra vírgula; o de alguns Android, ponto).
 */
export function mascararDecimal(texto: string, casas = 3): string {
  const [inteiroBruto, ...resto] = texto.replace(/\./g, ',').split(',')
  const inteiro = soDigitos(inteiroBruto).replace(/^0+(?=\d)/, '').slice(0, 9)
  if (resto.length === 0 || casas === 0) return inteiro
  const frac = soDigitos(resto.join('')).slice(0, casas)
  return `${inteiro === '' ? '0' : inteiro},${frac}`
}

export function parseDecimal(texto: string): number | null {
  const t = texto.trim()
  if (t === '') return null
  const n = Number(t.replace(',', '.'))
  return Number.isFinite(n) ? n : null
}

/** 11.5 → "11,5" (para preencher o campo a partir da API). */
export function formatarDecimal(valor: number | null | undefined, casas = 3): string {
  if (valor == null) return ''
  return valor.toLocaleString('pt-BR', { maximumFractionDigits: casas, useGrouping: false })
}

/* ---------- Inteiro ---------- */

export function mascararInteiro(texto: string, max = 99_999): string {
  const d = soDigitos(texto).replace(/^0+(?=\d)/, '')
  if (d === '') return ''
  return String(Math.min(Number(d), max))
}

/* ---------- Telefone: (11) 98888-7777 ou (11) 3333-4444 ---------- */

export function mascararTelefone(texto: string): string {
  const d = soDigitos(texto).slice(0, 11)
  if (d.length === 0) return ''
  if (d.length <= 2) return `(${d}`
  const ddd = d.slice(0, 2)
  const num = d.slice(2)
  if (num.length <= 4) return `(${ddd}) ${num}`
  const corte = num.length === 9 ? 5 : 4
  return `(${ddd}) ${num.slice(0, corte)}-${num.slice(corte)}`
}

export const telefoneValido = (texto: string) => {
  const d = soDigitos(texto)
  return d.length === 0 || d.length === 10 || d.length === 11
}

/** Link do WhatsApp com DDI do Brasil. */
export const linkWhatsApp = (telefone: string) => `https://wa.me/55${soDigitos(telefone)}`

export { soDigitos }
