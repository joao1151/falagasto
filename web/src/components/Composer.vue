<script setup lang="ts">
import { computed, ref } from 'vue'
import { MAX_SECONDS, useRecorder } from '../composables/useRecorder'

const props = defineProps<{ audioAvailable: boolean; pending: boolean; error: string | null }>()
const emit = defineEmits<{ text: [text: string]; audio: [audio: Blob] }>()

const EXAMPLES = ['Gastei 40 no mercado e 25 no uber', 'Ontem paguei doze e noventa no café', '1.200 de aluguel dia 5']

const text = ref('')
const { supported, recording, seconds, level, error: micError, start, stop, cancel } = useRecorder((audio) => emit('audio', audio))

const canRecord = computed(() => props.audioAvailable && supported)
const message = computed(() => micError.value ?? props.error)

function send(sentence = text.value) {
  text.value = sentence
  if (sentence.trim() && !props.pending) emit('text', sentence.trim())
}

defineExpose({ clear: () => (text.value = '') })
</script>

<template>
  <section aria-labelledby="composer-title">
    <h1 id="composer-title" class="text-4xl leading-[1.05] sm:text-5xl">O que você gastou?</h1>
    <p class="mt-3 max-w-md text-muted">
      {{ canRecord ? 'Fale ou escreva do seu jeito.' : 'Escreva do seu jeito.' }}
      Você confere antes de salvar.
    </p>

    <div class="mt-6 rounded-3xl border border-line bg-surface p-4 sm:p-5">
      <div v-if="recording" class="flex min-h-32 items-center gap-5">
        <button
          type="button"
          class="btn-primary grid size-20 shrink-0 place-items-center rounded-full p-0"
          :style="{ boxShadow: `0 0 0 ${4 + level * 22}px rgb(167 139 250 / 0.25)` }"
          aria-label="Parar e enviar"
          @click="stop"
        >
          <svg viewBox="0 0 24 24" class="size-8" fill="currentColor" aria-hidden="true"><rect x="6" y="6" width="12" height="12" rx="2.5" /></svg>
        </button>
        <div>
          <p class="text-xl font-bold" role="status">Ouvindo…</p>
          <p class="text-muted tabular-nums">{{ seconds }} de {{ MAX_SECONDS }} segundos</p>
          <button type="button" class="btn-quiet -ml-3" @click="cancel">Cancelar</button>
        </div>
      </div>

      <form v-else @submit.prevent="send()">
        <label for="sentence" class="sr-only">Escreva o gasto</label>
        <textarea
          id="sentence"
          v-model="text"
          rows="3"
          maxlength="500"
          placeholder="Gastei 40 no mercado e 25 no uber"
          class="block w-full resize-none bg-transparent text-xl font-semibold outline-none placeholder:font-medium placeholder:text-muted/70"
          @keydown.enter.exact.prevent="send()"
        />
        <div class="mt-3 flex items-center justify-between gap-3">
          <button
            v-if="canRecord"
            type="button"
            class="flex min-h-11 items-center gap-2 rounded-xl border border-violet px-4 font-bold text-violet"
            :disabled="pending"
            @click="start"
          >
            <svg viewBox="0 0 24 24" class="size-5" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" aria-hidden="true">
              <rect x="9" y="3" width="6" height="11" rx="3" /><path d="M5.5 11.5a6.5 6.5 0 0 0 13 0M12 18v3" />
            </svg>
            Falar
          </button>
          <button type="submit" class="btn-primary ml-auto" :disabled="pending || !text.trim()">
            {{ pending ? 'Entendendo…' : 'Conferir gasto' }}
          </button>
        </div>
      </form>
    </div>

    <p v-if="message" role="alert" class="mt-3 font-semibold text-rose">{{ message }}</p>

    <div v-if="!recording" class="mt-4">
      <p class="text-sm text-muted">Teste com um exemplo:</p>
      <ul class="mt-2 flex flex-wrap gap-2">
        <li v-for="example in EXAMPLES" :key="example">
          <button
            type="button"
            class="min-h-10 rounded-xl bg-raised px-3 text-left text-sm font-semibold text-violet"
            :disabled="pending"
            @click="send(example)"
          >
            {{ example }}
          </button>
        </li>
      </ul>
    </div>
  </section>
</template>
