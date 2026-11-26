import { useMutation } from '@tanstack/react-query'
import { useRef, useState } from 'react'
import { conversarComAssistente } from '../api/ia'
import type { HorarioLivreResponse } from '../types/disponibilidade'

export interface MensagemAssistente {
  id: number
  autor: 'voce' | 'assistente'
  texto: string
  horarios: HorarioLivreResponse[]
}

export type ConversaAssistente = ReturnType<typeof useConversaAssistente>

/**
 * Conversa com o assistente de IA. Fica na página (e não no diálogo) para sobreviver
 * quando o diálogo fecha para criar um evento a partir de um horário sugerido.
 */
export function useConversaAssistente() {
  const [mensagens, setMensagens] = useState<MensagemAssistente[]>([])
  const proximoId = useRef(0)
  const envio = useMutation({ mutationFn: conversarComAssistente })

  function adicionar(autor: MensagemAssistente['autor'], texto: string, horarios: HorarioLivreResponse[] = []) {
    const id = proximoId.current++
    setMensagens((atuais) => [...atuais, { id, autor, texto, horarios }])
  }

  function enviar(texto: string) {
    const mensagem = texto.trim()
    if (mensagem === '' || envio.isPending) return
    // Sem histórico na tela (primeira pergunta ou página recarregada), o servidor também esquece.
    const novaConversa = mensagens.length === 0
    adicionar('voce', mensagem)
    envio.mutate(
      { mensagem, novaConversa },
      { onSuccess: (resposta) => adicionar('assistente', resposta.resposta, resposta.horarios) },
    )
  }

  function recomecar() {
    setMensagens([])
    envio.reset()
  }

  return { mensagens, enviar, recomecar, pendente: envio.isPending, erro: envio.error }
}
