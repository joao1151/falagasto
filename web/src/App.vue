<script setup lang="ts">
import { nextTick, onMounted, ref, useTemplateRef } from 'vue'
import { createApiClient } from './api/client'
import Composer from './components/Composer.vue'
import DraftReview from './components/DraftReview.vue'
import MonthPanel from './components/MonthPanel.vue'
import { useDrafts } from './composables/useDrafts'
import { useExpenses } from './composables/useExpenses'
import { walletId } from './utils/wallet'

const client = createApiClient(import.meta.env.VITE_API_URL ?? 'http://localhost:8080', walletId())
const { month, expenses, summary, error: monthError, load, go, show, update, remove } = useExpenses(client)
const { response, drafts, pending, error, understoodNothing, fromText, fromAudio, save, discard } = useDrafts(client, show)

const audioAvailable = ref(false)
const waking = ref(false)
const composer = useTemplateRef('composer')

async function review(understood: Promise<boolean>) {
  if (!(await understood)) return
  composer.value?.clear()
  await nextTick()
  const title = document.getElementById('review-title')
  title?.focus({ preventScroll: true })
  title?.scrollIntoView({ block: 'center', behavior: matchMedia('(prefers-reduced-motion: reduce)').matches ? 'auto' : 'smooth' })
}

onMounted(async () => {
  // The free server sleeps when idle. Say so instead of looking broken.
  const slow = setTimeout(() => (waking.value = true), 2500)
  await Promise.all([
    load(),
    client.capabilities().then((c) => (audioAvailable.value = c.audio), () => undefined),
  ])
  clearTimeout(slow)
  waking.value = false
})
</script>

<template>
  <div class="glow min-h-dvh">
    <header class="mx-auto flex max-w-6xl items-center gap-2.5 px-4 pt-5 sm:px-6">
      <img src="/icon.svg" alt="" class="size-8" />
      <span class="text-lg font-extrabold tracking-tight">FalaGasto</span>
    </header>

    <main class="mx-auto grid max-w-6xl grid-cols-1 items-start gap-8 px-4 py-10 sm:px-6 lg:grid-cols-[minmax(0,1.1fr)_minmax(0,1fr)] lg:gap-12 lg:py-14">
      <div class="grid min-w-0 grid-cols-1 gap-8">
        <p v-if="waking" role="status" class="rounded-2xl bg-raised px-4 py-3 text-sm">
          O servidor gratuito estava dormindo e está acordando. Leva até um minuto na primeira visita.
        </p>
        <Composer
          ref="composer"
          :audio-available="audioAvailable"
          :pending="pending"
          :error="error"
          @text="(text) => review(fromText(text))"
          @audio="(audio) => review(fromAudio(audio))"
        />
        <DraftReview
          v-if="response"
          :response="response"
          :drafts="drafts"
          :understood-nothing="understoodNothing"
          @save="save"
          @discard="discard"
        />
      </div>
      <MonthPanel :month="month" :summary="summary" :expenses="expenses" :error="monthError" @go="go" @update="update" @remove="remove" />
    </main>
  </div>
</template>
