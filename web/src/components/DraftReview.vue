<script setup lang="ts">
import { computed } from 'vue'
import type { Draft } from '../composables/useDrafts'
import type { DraftResponse, ExpenseFields } from '../types'
import { segments } from '../utils/highlight'
import ExpenseForm from './ExpenseForm.vue'

const props = defineProps<{ response: DraftResponse; drafts: Draft[]; understoodNothing: boolean }>()
const emit = defineEmits<{ save: [id: string, fields: ExpenseFields]; discard: [id: string] }>()

const sentence = computed(() => segments(props.response.transcript, props.response.highlights))
</script>

<template>
  <section aria-labelledby="review-title" class="rounded-3xl border border-violet/50 bg-surface p-4 sm:p-6">
    <h2 id="review-title" tabindex="-1" class="text-xl outline-none">
      {{ understoodNothing ? 'Não achei um gasto aqui' : 'Confira antes de salvar' }}
    </h2>

    <p v-if="response.transcript" class="mt-2 text-lg font-semibold text-muted">
      “<template v-for="(part, i) in sentence" :key="i"
        ><mark v-if="part.marked" class="rounded-md bg-violet/25 px-1 text-text">{{ part.text }}</mark
        ><template v-else>{{ part.text }}</template></template
      >”
    </p>

    <p v-if="understoodNothing" class="mt-3">Diga o valor e com o que foi, como “30 reais na farmácia”.</p>

    <ul v-else class="mt-4 divide-y divide-line">
      <li v-for="draft in drafts" :key="draft.id" class="py-5 first:pt-0 last:pb-0">
        <ExpenseForm
          :expense="draft"
          :issues="draft.issues"
          :saving="draft.saving"
          :error="draft.error"
          cancel-label="Descartar"
          @save="(fields) => emit('save', draft.id, fields)"
          @cancel="emit('discard', draft.id)"
        />
      </li>
    </ul>
  </section>
</template>
