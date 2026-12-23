<script setup lang="ts">
import { computed, ref } from 'vue'
import type { Expense, ExpenseFields, Summary } from '../types'
import { CATEGORY_COLORS } from '../utils/colors'
import { formatDay, formatMoney, formatMonth, isoDate } from '../utils/format'
import { CATEGORY_LABELS } from '../utils/labels'
import ExpenseForm from './ExpenseForm.vue'

const props = defineProps<{ month: string; summary: Summary | null; expenses: Expense[]; error: string | null }>()
const emit = defineEmits<{ go: [by: number]; update: [expense: Expense]; remove: [id: string] }>()

const editing = ref<string | null>(null)
const isCurrent = computed(() => props.month >= isoDate(new Date()).slice(0, 7))

const comparison = computed(() => {
  if (!props.summary || props.summary.previousTotal === 0) return null
  const difference = props.summary.total - props.summary.previousTotal
  if (difference === 0) return 'Igual ao mês anterior'
  return `${formatMoney(Math.abs(difference))} a ${difference > 0 ? 'mais' : 'menos'} que no mês anterior`
})

function share(total: number): string {
  return `${(total / (props.summary?.total || 1)) * 100}%`
}

function update(expense: Expense, fields: ExpenseFields) {
  if (fields.amount === null) return
  emit('update', { ...expense, ...fields, amount: fields.amount })
  editing.value = null
}
</script>

<template>
  <section aria-labelledby="month-title" class="rounded-3xl border border-line bg-surface p-4 sm:p-6">
    <div class="flex items-center justify-between gap-2">
      <h2 id="month-title" class="text-xl" aria-live="polite">{{ formatMonth(month) }}</h2>
      <div class="flex gap-1">
        <button type="button" class="grid size-11 place-items-center rounded-xl bg-raised text-violet" aria-label="Mês anterior" @click="emit('go', -1)">
          <svg viewBox="0 0 24 24" class="size-5" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="m14.5 6-6 6 6 6" /></svg>
        </button>
        <button type="button" class="grid size-11 place-items-center rounded-xl bg-raised text-violet" aria-label="Próximo mês" :disabled="isCurrent" @click="emit('go', 1)">
          <svg viewBox="0 0 24 24" class="size-5" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="m9.5 6 6 6-6 6" /></svg>
        </button>
      </div>
    </div>

    <p v-if="error" role="alert" class="mt-3 font-semibold text-rose">{{ error }}</p>

    <template v-if="summary && summary.total > 0">
      <p class="mt-3 text-4xl font-extrabold tracking-tight tabular-nums">{{ formatMoney(summary.total) }}</p>
      <p v-if="comparison" class="mt-1 text-muted">{{ comparison }}</p>

      <div class="mt-5 flex h-3 gap-0.5 overflow-hidden rounded-full" aria-hidden="true">
        <span
          v-for="item in summary.categories"
          :key="item.category"
          class="min-w-1 transition-[width] duration-300 motion-reduce:transition-none"
          :style="{ width: share(item.total), background: CATEGORY_COLORS[item.category] }"
        />
      </div>
      <ul class="mt-3 grid gap-x-6 gap-y-1.5 text-sm sm:grid-cols-2">
        <li v-for="item in summary.categories" :key="item.category" class="flex items-center gap-2">
          <span class="size-2.5 rounded-full" :style="{ background: CATEGORY_COLORS[item.category] }" aria-hidden="true" />
          <span>{{ CATEGORY_LABELS[item.category] }}</span>
          <span class="ml-auto font-semibold tabular-nums">{{ formatMoney(item.total) }}</span>
        </li>
      </ul>

      <ul class="mt-6 divide-y divide-line border-t border-line">
        <li v-for="expense in expenses" :key="expense.id" class="py-3">
          <ExpenseForm
            v-if="editing === expense.id"
            :expense="expense"
            cancel-label="Cancelar"
            @save="(fields) => update(expense, fields)"
            @cancel="editing = null"
          />
          <div v-else class="flex items-center gap-3">
            <span class="size-2.5 shrink-0 rounded-full" :style="{ background: CATEGORY_COLORS[expense.category] }" aria-hidden="true" />
            <div class="min-w-0 flex-1">
              <p class="line-clamp-2 font-semibold">{{ expense.description }}</p>
              <p class="text-sm text-muted">{{ formatDay(expense.spentOn) }}, {{ CATEGORY_LABELS[expense.category] }}</p>
            </div>
            <p class="font-bold tabular-nums">{{ formatMoney(expense.amount) }}</p>
            <div class="flex">
              <button type="button" class="grid size-11 place-items-center rounded-xl text-muted hover:text-violet" :aria-label="`Editar ${expense.description}`" @click="editing = expense.id">
                <svg viewBox="0 0 24 24" class="size-5" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4 20h4L19 9l-4-4L4 16v4ZM13 7l4 4" /></svg>
              </button>
              <button type="button" class="grid size-11 place-items-center rounded-xl text-muted hover:text-rose" :aria-label="`Excluir ${expense.description}`" @click="emit('remove', expense.id)">
                <svg viewBox="0 0 24 24" class="size-5" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M5 7h14M10 4h4M7 7l1 13h8l1-13" /></svg>
              </button>
            </div>
          </div>
        </li>
      </ul>
    </template>
    <p v-else-if="summary" class="mt-3 text-muted">Nenhum gasto neste mês. O que você salvar aparece aqui.</p>
    <p v-else-if="!error" class="mt-3 text-muted">Carregando…</p>
  </section>
</template>
