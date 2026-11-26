import type { HorarioLivreResponse } from './disponibilidade'

/** ia/dto/request/AssistenteRequest */
export interface AssistenteRequest {
  mensagem: string
  /** true para o servidor esquecer a conversa anterior antes de responder. */
  novaConversa: boolean
}

/** ia/dto/response/AssistenteResponse */
export interface AssistenteResponse {
  resposta: string
  /** Horários livres encontrados nesta pergunta (no máximo 10). */
  horarios: HorarioLivreResponse[]
}
