export interface Segment {
  text: string
  marked: boolean
}

/** Splits the sentence around the prices so they can be marked without ever using raw HTML. */
export function segments(text: string, highlights: { start: number; end: number }[]): Segment[] {
  const result: Segment[] = []
  let at = 0
  for (const { start, end } of [...highlights].sort((a, b) => a.start - b.start)) {
    if (start < at || end > text.length || end <= start) continue
    if (start > at) result.push({ text: text.slice(at, start), marked: false })
    result.push({ text: text.slice(start, end), marked: true })
    at = end
  }
  if (at < text.length) result.push({ text: text.slice(at), marked: false })
  return result
}
