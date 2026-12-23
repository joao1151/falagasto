import { mount } from '@vue/test-utils'
import { expect, it } from 'vitest'
import ExpenseForm from '../components/ExpenseForm.vue'
import type { DraftIssue } from '../types'

const mountForm = (amount: number | null, issues: DraftIssue[]) =>
  mount(ExpenseForm, {
    props: {
      expense: { amount, description: 'Uber', category: 'TRANSPORT', spentOn: '2026-12-21' },
      issues,
      cancelLabel: 'Descartar',
    },
  })

it('cannot be saved until a missing amount is typed', async () => {
  const form = mountForm(null, ['AMOUNT_MISSING'])
  const save = form.get('button[type=submit]')
  expect(save.attributes('disabled')).toBeDefined()

  await form.get('input[inputmode=decimal]').setValue('25,90')
  expect(save.attributes('disabled')).toBeUndefined()
  await form.trigger('submit')
  expect(form.emitted('save')![0]).toEqual([expect.objectContaining({ amount: 25.9, description: 'Uber' })])
})

it('drops the warning once the suspicious amount is corrected', async () => {
  const form = mountForm(200, ['AMOUNT_NOT_IN_TRANSCRIPT'])
  expect(form.text()).toContain('não aparece na sua frase')

  await form.get('input[inputmode=decimal]').setValue('20')
  expect(form.text()).not.toContain('não aparece na sua frase')
})
