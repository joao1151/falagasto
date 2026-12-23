import { expect, it } from 'vitest'
import { segments } from '../utils/highlight'

it('marks the prices and keeps the sentence intact', () => {
  const text = 'gastei 40 no mercado e 25 no uber'
  const parts = segments(text, [{ start: 7, end: 9 }, { start: 23, end: 25 }])

  expect(parts.filter((p) => p.marked).map((p) => p.text)).toEqual(['40', '25'])
  expect(parts.map((p) => p.text).join('')).toBe(text)
})

it('ignores positions that do not fit the sentence', () => {
  expect(segments('oi', [{ start: 0, end: 9 }])).toEqual([{ text: 'oi', marked: false }])
})
