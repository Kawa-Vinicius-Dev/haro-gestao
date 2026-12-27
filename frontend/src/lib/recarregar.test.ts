import { deveRecarregar } from './recarregar'

function memoria() {
  const dados = new Map<string, string>()
  return {
    getItem: (k: string) => dados.get(k) ?? null,
    setItem: (k: string, v: string) => void dados.set(k, v),
  }
}

describe('deveRecarregar', () => {
  it('recarrega uma vez e não entra em loop', () => {
    const storage = memoria()
    expect(deveRecarregar(storage, 1_000_000)).toBe(true)
    expect(deveRecarregar(storage, 1_005_000)).toBe(false)
    expect(deveRecarregar(storage, 1_020_000)).toBe(true)
  })

  it('não recarrega se o storage estiver bloqueado', () => {
    const bloqueado = {
      getItem: () => {
        throw new Error('bloqueado')
      },
      setItem: () => {},
    }
    expect(deveRecarregar(bloqueado, 1_000_000)).toBe(false)
  })
})
