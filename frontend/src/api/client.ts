import type { ApiErrorBody } from './types'

const BASE_URL = (import.meta.env.VITE_API_URL as string | undefined)?.replace(/\/$/, '') ?? ''
const TOKEN_KEY = 'haro.token'

export class ApiError extends Error {
  readonly status: number
  readonly errors: string[]

  constructor(body: ApiErrorBody) {
    super(body.message)
    this.status = body.status
    this.errors = body.errors ?? []
  }
}

export const tokenStorage = {
  get: (): string | null => {
    try {
      return localStorage.getItem(TOKEN_KEY)
    } catch {
      return null
    }
  },
  set: (token: string) => {
    try {
      localStorage.setItem(TOKEN_KEY, token)
    } catch {
      /* navegação privada: segue só em memória */
    }
  },
  clear: () => {
    try {
      localStorage.removeItem(TOKEN_KEY)
    } catch {
      /* ignora */
    }
  },
}

let onUnauthorized: () => void = () => {}
export function setUnauthorizedHandler(handler: () => void) {
  onUnauthorized = handler
}

type Query = Record<string, string | number | boolean | undefined | null>

function url(path: string, query?: Query) {
  const params = new URLSearchParams()
  Object.entries(query ?? {}).forEach(([k, v]) => {
    if (v !== undefined && v !== null && v !== '') params.set(k, String(v))
  })
  const qs = params.toString()
  return `${BASE_URL}/api${path}${qs ? `?${qs}` : ''}`
}

async function request<T>(method: string, path: string, body?: unknown, query?: Query): Promise<T> {
  const headers: Record<string, string> = {}
  const token = tokenStorage.get()
  if (token) headers.Authorization = `Bearer ${token}`
  if (body !== undefined) headers['Content-Type'] = 'application/json'

  let res: Response
  try {
    res = await fetch(url(path, query), {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
    })
  } catch {
    throw new ApiError({ status: 0, message: 'Sem conexão com o servidor. Verifique sua internet.' })
  }

  if (res.status === 401 && token) onUnauthorized()
  if (res.status === 204) return undefined as T
  const data = await res.json().catch(() => null)
  if (!res.ok) {
    throw new ApiError(data ?? { status: res.status, message: 'Erro inesperado. Tente novamente.' })
  }
  return data as T
}

export const api = {
  get: <T>(path: string, query?: Query) => request<T>('GET', path, undefined, query),
  post: <T>(path: string, body?: unknown) => request<T>('POST', path, body),
  put: <T>(path: string, body?: unknown) => request<T>('PUT', path, body),
  patch: <T>(path: string, body?: unknown) => request<T>('PATCH', path, body),
  delete: (path: string) => request<void>('DELETE', path),

  /** Baixa um arquivo (PDF/XLSX) usando o token e dispara o download no navegador. */
  async download(path: string, query?: Query) {
    const token = tokenStorage.get()
    const res = await fetch(url(path, query), { headers: token ? { Authorization: `Bearer ${token}` } : {} })
    if (!res.ok) {
      const data = await res.json().catch(() => null)
      throw new ApiError(data ?? { status: res.status, message: 'Não foi possível gerar o arquivo.' })
    }
    const disposition = res.headers.get('Content-Disposition') ?? ''
    const nome = /filename="?([^";]+)"?/.exec(disposition)?.[1] ?? 'relatorio'
    const blob = await res.blob()
    const href = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = href
    a.download = nome
    document.body.appendChild(a)
    a.click()
    a.remove()
    URL.revokeObjectURL(href)
  },
}
