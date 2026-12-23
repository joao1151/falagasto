import { expect, it, vi } from 'vitest'
import type { ApiClient } from '../api/client'
import { useDrafts } from '../composables/useDrafts'
import type { DraftResponse, Expense } from '../types'

const answer: DraftResponse = {
  transcript: 'gastei 40 no mercado e 25 no uber',
  engine: 'AI',
  highlights: [],
  drafts: [
    { amount: 40, description: 'Mercado', category: 'GROCERIES', spentOn: '2026-12-22', issues: [] },
    { amount: null, description: 'Uber', category: 'TRANSPORT', spentOn: '2026-12-22', issues: ['AMOUNT_MISSING'] },
  ],
}

function setup(create = vi.fn(async (expense: Expense) => expense)) {
  const onSaved = vi.fn()
  const client = { draftFromText: vi.fn(async () => answer), create } as unknown as ApiClient
  return { create, onSaved, ...useDrafts(client, onSaved) }
}

it('never saves without being asked to', async () => {
  const { fromText, drafts, create } = setup()
  await fromText('gastei 40')

  expect(drafts.value).toHaveLength(2)
  expect(create).not.toHaveBeenCalled()
})

it('saves what the person corrected, not what was suggested', async () => {
  const { fromText, drafts, save, create, onSaved } = setup()
  await fromText('gastei 40')
  await save(drafts.value[0]!.id, { amount: 45, description: 'Feira', category: 'GROCERIES', spentOn: '2026-12-21' })

  expect(create).toHaveBeenCalledWith(expect.objectContaining({ amount: 45, description: 'Feira' }))
  expect(onSaved).toHaveBeenCalledOnce()
  expect(drafts.value).toHaveLength(1)
})

it('does not save a draft without an amount', async () => {
  const { fromText, drafts, save, create } = setup()
  await fromText('gastei 40')
  await save(drafts.value[1]!.id, drafts.value[1]!)

  expect(create).not.toHaveBeenCalled()
})

it('keeps the draft and its id when saving fails, so a retry cannot duplicate it', async () => {
  const create = vi.fn().mockRejectedValueOnce(new Error('Sem conexão')).mockImplementation(async (e: Expense) => e)
  const { fromText, drafts, save } = setup(create)
  await fromText('gastei 40')
  const draft = drafts.value[0]!
  await save(draft.id, draft)
  expect(drafts.value[0]!.error).toBe('Sem conexão')

  await save(draft.id, draft)
  expect(create.mock.calls[0]![0].id).toBe(create.mock.calls[1]![0].id)
})
