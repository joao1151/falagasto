import type { Category, DraftIssue } from '../types'

export const CATEGORY_LABELS: Record<Category, string> = {
  GROCERIES: 'Mercado',
  RESTAURANTS: 'Comer fora',
  TRANSPORT: 'Transporte',
  HOUSING: 'Moradia',
  HEALTH: 'Saúde',
  LEISURE: 'Lazer',
  EDUCATION: 'Educação',
  SHOPPING: 'Compras',
  OTHER: 'Outros',
}

export const ISSUE_LABELS: Record<DraftIssue, string> = {
  AMOUNT_MISSING: 'Faltou o valor. Digite quanto foi.',
  AMOUNT_NOT_IN_TRANSCRIPT: 'Esse valor não aparece na sua frase. Confira.',
  AMOUNT_UNUSUALLY_HIGH: 'É um valor alto. Confira antes de salvar.',
  DATE_REPLACED_BY_TODAY: 'Não entendi a data, então usei hoje.',
  CATEGORY_UNKNOWN: 'Escolha a categoria.',
}
