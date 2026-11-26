import { useEffect, useRef, useState, type FormEvent } from 'react'
import type { ConversaAssistente } from '../../hooks/useAssistente'
import type { HorarioLivreResponse } from '../../types/disponibilidade'
import { rotuloHorarioLivre, SUGESTOES_ASSISTENTE } from '../../utils/assistente'
import { descreverErro } from '../../utils/erros'
import { Botao } from '../comum/Botao'
import { Dialogo } from '../comum/Dialogo'
import { MensagemErro } from '../comum/Estados'
import estilos from './PainelAssistente.module.css'

interface Props {
  conversa: ConversaAssistente
  /** false quando a conta só tem calendários de leitura: os horários aparecem sem botão de criar. */
  podeCriar: boolean
  aoEscolherHorario: (horario: HorarioLivreResponse) => void
  aoFechar: () => void
}

export function PainelAssistente({ conversa, podeCriar, aoEscolherHorario, aoFechar }: Props) {
  const [texto, setTexto] = useState('')
  const fimDaLista = useRef<HTMLDivElement>(null)
  const { mensagens, pendente, erro } = conversa

  useEffect(() => {
    fimDaLista.current?.scrollIntoView({ block: 'end' })
  }, [mensagens.length, pendente])

  function enviar(mensagem: string) {
    conversa.enviar(mensagem)
    setTexto('')
  }

  function aoEnviar(evento: FormEvent) {
    evento.preventDefault()
    enviar(texto)
  }

  return (
    <Dialogo titulo="Assistente de horários" largura="larga" aoFechar={aoFechar}>
      <div className={estilos.painel}>
        <div className={estilos.mensagens} role="log" aria-live="polite" aria-label="Conversa com o assistente">
          {mensagens.length === 0 && (
            <div className={estilos.vazio}>
              <p>
                Pergunte em linguagem natural quando você está livre. O assistente consulta os eventos de todos os
                seus calendários.
              </p>
              <div className={estilos.sugestoes}>
                {SUGESTOES_ASSISTENTE.map((sugestao) => (
                  <Botao key={sugestao} className={estilos.sugestao} onClick={() => enviar(sugestao)} disabled={pendente}>
                    {sugestao}
                  </Botao>
                ))}
              </div>
            </div>
          )}

          {mensagens.map((mensagem) => (
            <div key={mensagem.id} className={`${estilos.mensagem} ${estilos[mensagem.autor]}`}>
              <p className={estilos.autor}>{mensagem.autor === 'voce' ? 'Você' : 'Assistente'}</p>
              <p className={estilos.texto}>{mensagem.texto}</p>
              {mensagem.horarios.length > 0 && (
                <div className={estilos.horarios}>
                  <p className={estilos.rotuloHorarios}>
                    {podeCriar ? 'Criar evento a partir de um horário livre:' : 'Horários livres encontrados:'}
                  </p>
                  <ul>
                    {mensagem.horarios.map((horario) => (
                      <li key={`${horario.data}-${horario.inicio}`}>
                        {podeCriar ? (
                          <Botao variante="texto" onClick={() => aoEscolherHorario(horario)}>
                            {rotuloHorarioLivre(horario)}
                          </Botao>
                        ) : (
                          rotuloHorarioLivre(horario)
                        )}
                      </li>
                    ))}
                  </ul>
                </div>
              )}
            </div>
          ))}

          {pendente && (
            <p role="status" className={estilos.pensando}>
              Consultando sua agenda…
            </p>
          )}
          {erro && !pendente && (
            <MensagemErro
              erro={descreverErro('O assistente não conseguiu responder.', erro, {
                503: 'A IA pode não estar configurada no servidor ou estar sem cota. Tente novamente em alguns minutos.',
              })}
            />
          )}
          <div ref={fimDaLista} />
        </div>

        <form className={estilos.formulario} onSubmit={aoEnviar}>
          <label htmlFor="pergunta-assistente" className={estilos.oculto}>
            Pergunta para o assistente
          </label>
          <input
            id="pergunta-assistente"
            type="text"
            data-autofocus
            maxLength={500}
            autoComplete="off"
            placeholder="Ex.: quando estou livre quinta de manhã?"
            value={texto}
            onChange={(e) => setTexto(e.target.value)}
          />
          <Botao type="submit" variante="primario" disabled={pendente || texto.trim() === ''}>
            Enviar
          </Botao>
        </form>
        {mensagens.length > 0 && (
          <div>
            <Botao variante="texto" onClick={conversa.recomecar} disabled={pendente}>
              Nova conversa
            </Botao>
          </div>
        )}
      </div>
    </Dialogo>
  )
}
