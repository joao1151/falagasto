import { ref } from 'vue'
import type { ApiClient } from '../api/client'
import type { Expense, Summary } from '../types'
import { isoDate, shiftMonth } from '../utils/format'

export function useExpenses(client: ApiClient) {
  const month = ref(isoDate(new Date()).slice(0, 7))
  const expenses = ref<Expense[]>([])
  const summary = ref<Summary | null>(null)
  const error = ref<string | null>(null)
  let latest = 0

  async function load() {
    const call = ++latest
    try {
      const [list, totals] = await Promise.all([client.expenses(month.value), client.summary(month.value)])
      if (call !== latest) return // a newer month was asked for meanwhile
      expenses.value = list
      summary.value = totals
      error.value = null
    } catch (e) {
      if (call === latest) error.value = (e as Error).message
    }
  }

  async function go(by: number) {
    month.value = shiftMonth(month.value, by)
    await load()
  }

  /** Shows the month the expense belongs to, so something saved is always something seen. */
  async function show(expense: Expense) {
    month.value = expense.spentOn.slice(0, 7)
    await load()
  }

  async function change(action: () => Promise<unknown>): Promise<boolean> {
    try {
      await action()
    } catch (e) {
      error.value = (e as Error).message
      return false
    }
    await load()
    return true
  }

  return {
    month,
    expenses,
    summary,
    error,
    load,
    go,
    show,
    update: (expense: Expense) => change(() => client.update(expense)),
    remove: (id: string) => change(() => client.remove(id)),
  }
}
