import { onScopeDispose, ref } from 'vue'

export const MAX_SECONDS = 30

/** Safari records MP4, the others WebM. The API accepts both. */
const PREFERRED = ['audio/webm;codecs=opus', 'audio/mp4', 'audio/ogg;codecs=opus']

/** Records one short clip. The audio is handed over and forgotten: nothing is stored. */
export function useRecorder(onClip: (audio: Blob) => void) {
  const recording = ref(false)
  const seconds = ref(0)
  /** 0 to 1: shows that the microphone is really hearing something. */
  const level = ref(0)
  const error = ref<string | null>(null)
  const supported = typeof MediaRecorder !== 'undefined' && !!navigator.mediaDevices?.getUserMedia

  let recorder: MediaRecorder | null = null
  let cleanup: (() => void) | null = null
  let keep = true
  let starting = false

  async function start() {
    if (recording.value || starting) return
    starting = true
    error.value = null
    let stream: MediaStream
    try {
      stream = await navigator.mediaDevices.getUserMedia({ audio: true })
    } catch (e) {
      error.value =
        (e as DOMException).name === 'NotAllowedError'
          ? 'O microfone está bloqueado. Libere nas permissões do navegador ou escreva o gasto.'
          : 'Não encontrei um microfone. Escreva o gasto.'
      return
    } finally {
      starting = false
    }

    const chunks: Blob[] = []
    keep = true
    const mimeType = PREFERRED.find((type) => MediaRecorder.isTypeSupported(type))
    recorder = new MediaRecorder(stream, { mimeType, audioBitsPerSecond: 32_000 })
    recorder.ondataavailable = (event) => chunks.push(event.data)
    recorder.onstop = () => {
      cleanup?.()
      const audio = new Blob(chunks, { type: recorder?.mimeType || mimeType })
      if (keep && audio.size > 0) onClip(audio)
    }
    recorder.start()
    recording.value = true

    const startedAt = performance.now()
    const context = new AudioContext()
    const analyser = context.createAnalyser()
    analyser.fftSize = 512
    context.createMediaStreamSource(stream).connect(analyser)
    const samples = new Uint8Array(analyser.fftSize)

    const timer = setInterval(() => {
      seconds.value = Math.floor((performance.now() - startedAt) / 1000)
      analyser.getByteTimeDomainData(samples)
      const peak = samples.reduce((max, sample) => Math.max(max, Math.abs(sample - 128)), 0)
      level.value = Math.min(1, peak / 64)
      if (seconds.value >= MAX_SECONDS) stop()
    }, 80)

    cleanup = () => {
      clearInterval(timer)
      stream.getTracks().forEach((track) => track.stop()) // turns the browser's red dot off
      void context.close()
      recording.value = false
      seconds.value = 0
      level.value = 0
      cleanup = null
    }
  }

  function stop() {
    if (recorder?.state === 'recording') recorder.stop()
  }

  function cancel() {
    keep = false
    stop()
  }

  onScopeDispose(cancel)

  return { supported, recording, seconds, level, error, start, stop, cancel }
}
