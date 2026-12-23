import { describe, expect, it, vi } from 'vitest'
import { createApiClient } from '../api/client'

const reply = (status: number, body?: unknown) =>
  vi.fn<typeof fetch>().mockResolvedValue(new Response(body === undefined ? null : JSON.stringify(body), { status }))

describe('api client', () => {
  it('sends the wallet with every request', async () => {
    const fetchFn = reply(200, [])
    await createApiClient('http://api', 'w1', fetchFn).expenses('2026-12')

    expect(fetchFn).toHaveBeenCalledWith(
      'http://api/api/expenses?month=2026-12',
      expect.objectContaining({ headers: expect.objectContaining({ 'X-Wallet-Id': 'w1' }) }),
    )
  })

  it("shows the server's own explanation", async () => {
    const client = createApiClient('', 'w1', reply(400, { detail: 'Informe o valor.' }))
    await expect(client.draftFromText('x')).rejects.toMatchObject({ message: 'Informe o valor.', status: 400 })
  })

  it('explains a lost connection', async () => {
    const client = createApiClient('', 'w1', vi.fn<typeof fetch>().mockRejectedValue(new TypeError('Failed to fetch')))
    await expect(client.draftFromText('x')).rejects.toThrow('Sem conexão')
  })

  it('accepts an empty reply to a delete', async () => {
    await expect(createApiClient('', 'w1', reply(204)).remove('1')).resolves.toBeUndefined()
  })
})
