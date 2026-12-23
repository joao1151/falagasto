import { computed, ref } from 'vue'
import type { ApiClient } from '../api/client'
import type { DraftIssue, DraftResponse, Expense, ExpenseFields } from '../types'

export interface Draft extends ExpenseFields {
  /** Chosen here and sent on save, so saving twice by accident creates one expense. */
  id: string
  issues: DraftIssue[]
  saving: boolean
  error: string | null
}

/** From a sentence to reviewed drafts. Only an explicit save ever creates an expense. */
export function useDrafts(client: ApiClient, onSaved: (expense: Expense) => void) {
  const response = ref<DraftResponse | null>(null)
  const drafts = ref<Draft[]>([])
  const pending = ref(false)
  const error = ref<string | null>(null)

  const understoodNothing = computed(() => response.value !== null && response.value.drafts.length === 0)

  async function run(ask: () => Promise<DraftResponse>): Promise<boolean> {
    if (pending.value) return false
    pending.value = true
    error.value = null
    try {
      response.value = await ask()
      drafts.value = response.value.drafts.map((draft) => ({
        ...draft,
        id: crypto.randomUUID(),
        saving: false,
        error: null,
      }))
      return true
    } catch (e) {
      error.value = (e as Error).message
      return false
    } finally {
      pending.value = false
    }
  }

  async function save(id: string, fields: ExpenseFields) {
    const draft = drafts.value.find((d) => d.id === id)
    if (!draft || draft.saving || fields.amount === null) return
    draft.saving = true
    draft.error = null
    try {
      onSaved(await client.create({ id, ...fields, amount: fields.amount }))
      discard(id)
    } catch (e) {
      draft.error = (e as Error).message
    } finally {
      draft.saving = false
    }
  }

  function discard(id: string) {
    drafts.value = drafts.value.filter((d) => d.id !== id)
    if (drafts.value.length === 0) response.value = null
  }

  return {
    response,
    drafts,
    pending,
    error,
    understoodNothing,
    fromText: (text: string) => run(() => client.draftFromText(text)),
    fromAudio: (audio: Blob) => run(() => client.draftFromAudio(audio)),
    save,
    discard,
  }
}
