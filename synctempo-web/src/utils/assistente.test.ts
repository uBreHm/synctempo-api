import { describe, expect, it } from 'vitest'
import { rotuloHorarioLivre } from './assistente'

describe('rotuloHorarioLivre', () => {
  it('mostra dia da semana, data e intervalo sem segundos', () => {
    const rotulo = rotuloHorarioLivre({ data: '2026-11-26', inicio: '14:00:00', fim: '18:30:00' })

    expect(rotulo).toMatch(/^qui\.?, 26\/11 · 14:00–18:30$/)
  })
})
