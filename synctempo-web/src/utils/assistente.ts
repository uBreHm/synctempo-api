import type { HorarioLivreResponse } from '../types/disponibilidade'
import { deLocalDate, formatarHora } from './datas'

const formatoDia = new Intl.DateTimeFormat('pt-BR', { weekday: 'short', day: '2-digit', month: '2-digit' })

/** "qui., 26/11 · 14:00–18:00" */
export function rotuloHorarioLivre(horario: HorarioLivreResponse): string {
  return `${formatoDia.format(deLocalDate(horario.data))} · ${formatarHora(horario.inicio)}–${formatarHora(horario.fim)}`
}

/** Perguntas de exemplo exibidas quando a conversa está vazia. */
export const SUGESTOES_ASSISTENTE = [
  'Quando estou livre amanhã à tarde por 1 hora?',
  'Tenho 2 horas livres seguidas esta semana?',
  'O que tenho marcado para hoje?',
]
