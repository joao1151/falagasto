const KEY = 'falagasto.wallet'

/** A random id per browser is what keeps visitors apart, so losing storage means starting a new notebook. */
export function walletId(storage: () => Storage = () => window.localStorage): string {
  try {
    const saved = storage().getItem(KEY)
    if (saved) return saved
    const created = crypto.randomUUID()
    storage().setItem(KEY, created)
    return created
  } catch {
    return crypto.randomUUID() // private mode: works until the tab is closed
  }
}
