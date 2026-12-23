const money = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' })

/** "R$ 1.250,90", with a plain space so it can be searched and copied. */
export function formatMoney(value: number): string {
  return money.format(value).replace(/\u00a0/g, ' ')
}

/** Reads what people type in Brazil: "42,5", "1.250,90", "R$ 40". Null when it is not a price. */
export function parseMoney(text: string): number | null {
  const clean = text.replace(/r\$|\s/gi, '')
  if (!/^\d[\d.]*(,\d{0,2})?$/.test(clean)) return null
  // Without a comma, "12.50" is a decimal and "1.250" is a thousand.
  const normal = !clean.includes(',') && /^\d+\.\d{1,2}$/.test(clean) ? clean : clean.replace(/\./g, '').replace(',', '.')
  const value = Number(normal)
  return Number.isFinite(value) && value > 0 && value <= 9_999_999.99 ? value : null
}

export function moneyInput(value: number | null): string {
  return value === null ? '' : value.toLocaleString('pt-BR', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

/** Dates travel as yyyy-MM-dd; building them from parts avoids the UTC shift that shows the day before. */
function localDate(iso: string): Date {
  const [year = 1970, month = 1, day = 1] = iso.split('-').map(Number)
  return new Date(year, month - 1, day)
}

export function isoDate(date: Date): string {
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
}

export function formatDay(iso: string, today = new Date()): string {
  if (iso === isoDate(today)) return 'Hoje'
  if (iso === isoDate(new Date(today.getFullYear(), today.getMonth(), today.getDate() - 1))) return 'Ontem'
  return localDate(iso).toLocaleDateString('pt-BR', { day: 'numeric', month: 'short' }).replace('.', '')
}

export function formatMonth(month: string): string {
  const name = localDate(`${month}-01`).toLocaleDateString('pt-BR', { month: 'long', year: 'numeric' })
  return name.charAt(0).toUpperCase() + name.slice(1)
}

export function shiftMonth(month: string, by: number): string {
  const date = localDate(`${month}-01`)
  return isoDate(new Date(date.getFullYear(), date.getMonth() + by, 1)).slice(0, 7)
}
