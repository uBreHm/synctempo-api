import type { AssistenteRequest, AssistenteResponse } from '../types/ia'
import { requisitar } from './client'

export function conversarComAssistente(request: AssistenteRequest) {
  return requisitar<AssistenteResponse>('/ia/assistente', { method: 'POST', body: request })
}
