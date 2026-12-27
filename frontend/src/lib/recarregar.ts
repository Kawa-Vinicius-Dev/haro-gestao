const CHAVE = 'haro.recarregou-em'
const INTERVALO_MS = 10_000

/**
 * Depois de um deploy, quem está com o app aberto ainda pede os arquivos da versão antiga, que não
 * existem mais. Recarregar busca a versão nova. O intervalo evita ficar recarregando sem parar se
 * o arquivo continuar falhando (sem internet, por exemplo).
 */
export function deveRecarregar(storage: Pick<Storage, 'getItem' | 'setItem'>, agora = Date.now()): boolean {
  try {
    const ultima = Number(storage.getItem(CHAVE) ?? 0)
    if (agora - ultima < INTERVALO_MS) return false
    storage.setItem(CHAVE, String(agora))
    return true
  } catch {
    return false
  }
}
