export const CATEGORIES = [
  'GROCERIES', 'RESTAURANTS', 'TRANSPORT', 'HOUSING', 'HEALTH',
  'LEISURE', 'EDUCATION', 'SHOPPING', 'OTHER',
] as const

export type Category = (typeof CATEGORIES)[number]

export type DraftIssue =
  | 'AMOUNT_MISSING'
  | 'AMOUNT_NOT_IN_TRANSCRIPT'
  | 'AMOUNT_UNUSUALLY_HIGH'
  | 'DATE_REPLACED_BY_TODAY'
  | 'CATEGORY_UNKNOWN'

export interface ExpenseFields {
  amount: number | null
  description: string
  category: Category
  /** yyyy-MM-dd */
  spentOn: string
}

export interface Expense extends ExpenseFields {
  id: string
  amount: number
}

export interface ServerDraft extends ExpenseFields {
  issues: DraftIssue[]
}

export interface DraftResponse {
  transcript: string
  engine: 'AI' | 'RULES'
  highlights: { start: number; end: number }[]
  drafts: ServerDraft[]
}

export interface Summary {
  /** yyyy-MM */
  month: string
  total: number
  previousTotal: number
  categories: { category: Category; total: number }[]
}
