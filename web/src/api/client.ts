import type { DraftResponse, Expense, Summary } from '../types'

export class ApiError extends Error {
  readonly status: number

  constructor(message: string, status: number) {
    super(message)
    this.status = status
  }
}

/** fetch is injected so tests need no network and no global mocks. */
export function createApiClient(baseUrl: string, wallet: string, fetchFn: typeof fetch = (...args) => fetch(...args)) {
  async function request<T>(path: string, init: RequestInit = {}): Promise<T> {
    let response: Response
    try {
      response = await fetchFn(baseUrl + path, { ...init, headers: { 'X-Wallet-Id': wallet, ...init.headers } })
    } catch {
      throw new ApiError('Sem conexão com o servidor. Confira sua internet e tente de novo.', 0)
    }
    if (!response.ok) {
      const problem = (await response.json().catch(() => null)) as { detail?: string } | null
      throw new ApiError(problem?.detail ?? 'O servidor não respondeu como esperado. Tente de novo.', response.status)
    }
    return (response.status === 204 ? undefined : await response.json()) as T
  }

  const json = (method: string, body: unknown): RequestInit => ({
    method,
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  })

  return {
    capabilities: () => request<{ audio: boolean }>('/api/drafts/capabilities'),
    draftFromText: (text: string) => request<DraftResponse>('/api/drafts/text', json('POST', { text })),
    draftFromAudio: (audio: Blob) => {
      const form = new FormData()
      form.append('audio', audio, 'gasto')
      return request<DraftResponse>('/api/drafts/audio', { method: 'POST', body: form })
    },
    expenses: (month: string) => request<Expense[]>(`/api/expenses?month=${month}`),
    summary: (month: string) => request<Summary>(`/api/expenses/summary?month=${month}`),
    create: (expense: Expense) => request<Expense>('/api/expenses', json('POST', expense)),
    update: (expense: Expense) => request<Expense>(`/api/expenses/${expense.id}`, json('PUT', expense)),
    remove: (id: string) => request<void>(`/api/expenses/${id}`, { method: 'DELETE' }),
  }
}

export type ApiClient = ReturnType<typeof createApiClient>
