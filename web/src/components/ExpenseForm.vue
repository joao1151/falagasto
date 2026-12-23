<script setup lang="ts">
import { computed, reactive, useId } from 'vue'
import type { DraftIssue, ExpenseFields } from '../types'
import { CATEGORIES } from '../types'
import { isoDate, moneyInput, parseMoney } from '../utils/format'
import { CATEGORY_LABELS, ISSUE_LABELS } from '../utils/labels'

const props = defineProps<{
  expense: ExpenseFields
  issues?: DraftIssue[]
  saving?: boolean
  error?: string | null
  cancelLabel: string
}>()
const emit = defineEmits<{ save: [fields: ExpenseFields]; cancel: [] }>()

const id = useId()
const form = reactive({
  amount: moneyInput(props.expense.amount),
  description: props.expense.description,
  category: props.expense.category,
  spentOn: props.expense.spentOn,
})

const amount = computed(() => parseMoney(form.amount))
const ready = computed(() => amount.value !== null && form.description.trim() !== '' && form.spentOn !== '')

/** A warning goes away once the person has changed the field it is about. */
const openIssues = computed(() =>
  (props.issues ?? []).filter((issue) => {
    if (issue.startsWith('AMOUNT')) return amount.value === props.expense.amount
    if (issue.startsWith('DATE')) return form.spentOn === props.expense.spentOn
    return form.category === props.expense.category
  }),
)

function submit() {
  if (!ready.value) return
  emit('save', { ...form, description: form.description.trim(), amount: amount.value })
}
</script>

<template>
  <form class="grid grid-cols-1 gap-3" @submit.prevent="submit">
    <ul v-if="openIssues.length" class="grid gap-1 text-sm font-semibold text-amber">
      <li v-for="issue in openIssues" :key="issue">{{ ISSUE_LABELS[issue] }}</li>
    </ul>

    <div class="grid grid-cols-2 gap-3 sm:grid-cols-[minmax(0,2fr)_minmax(0,3fr)]">
      <div>
        <label :for="`${id}-amount`" class="mb-1 block text-sm text-muted">Valor (R$)</label>
        <input
          :id="`${id}-amount`"
          v-model="form.amount"
          inputmode="decimal"
          autocomplete="off"
          placeholder="0,00"
          class="field font-bold tabular-nums"
          :class="{ 'border-amber': openIssues.some((i) => i.startsWith('AMOUNT')) }"
        />
      </div>
      <div>
        <label :for="`${id}-description`" class="mb-1 block text-sm text-muted">Descrição</label>
        <input :id="`${id}-description`" v-model="form.description" maxlength="120" autocomplete="off" class="field" />
      </div>
      <div>
        <label :for="`${id}-date`" class="mb-1 block text-sm text-muted">Data</label>
        <input :id="`${id}-date`" v-model="form.spentOn" type="date" :max="isoDate(new Date())" class="field" />
      </div>
      <div>
        <label :for="`${id}-category`" class="mb-1 block text-sm text-muted">Categoria</label>
        <select :id="`${id}-category`" v-model="form.category" class="field">
          <option v-for="category in CATEGORIES" :key="category" :value="category">
            {{ CATEGORY_LABELS[category] }}
          </option>
        </select>
      </div>
    </div>

    <p v-if="error" role="alert" class="text-sm font-semibold text-rose">{{ error }}</p>

    <div class="flex items-center justify-end gap-2">
      <button type="button" class="btn-quiet" @click="emit('cancel')">{{ cancelLabel }}</button>
      <button type="submit" class="btn-primary" :disabled="!ready || saving">{{ saving ? 'Salvando…' : 'Salvar' }}</button>
    </div>
  </form>
</template>
