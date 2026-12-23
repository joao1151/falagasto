import { describe, expect, it } from 'vitest'
import { formatDay, formatMoney, formatMonth, parseMoney, shiftMonth } from '../utils/format'

describe('parseMoney', () => {
  it.each([
    ['42,5', 42.5], ['1.250,90', 1250.9], ['R$ 40', 40], ['1.250', 1250], ['12.50', 12.5], ['7,', 7],
  ])('reads %s', (text, value) => expect(parseMoney(text)).toBe(value))

  it.each(['', '0', '-5', 'abc', '1,234', '99999999'])('refuses "%s"', (text) => expect(parseMoney(text)).toBeNull())
})

describe('dates', () => {
  const today = new Date(2026, 0, 1)

  it('names today and yesterday, across a year change', () => {
    expect(formatDay('2026-01-01', today)).toBe('Hoje')
    expect(formatDay('2025-12-31', today)).toBe('Ontem')
    expect(formatDay('2025-12-15', today)).toBe('15 de dez')
  })

  it('moves between months', () => {
    expect(shiftMonth('2026-01', -1)).toBe('2025-12')
    expect(formatMonth('2026-12')).toBe('Dezembro de 2026')
  })
})

it('formats reais', () => expect(formatMoney(1250.9)).toBe('R$ 1.250,90'))
