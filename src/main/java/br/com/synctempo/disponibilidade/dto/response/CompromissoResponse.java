package br.com.synctempo.disponibilidade.dto.response;

import br.com.synctempo.domain.entity.Evento;
import java.time.LocalDate;
import java.time.LocalTime;

/** Resumo de um evento para consultas de agenda; o título vira "Ocupado" quando o evento é privado. */
public record CompromissoResponse(Long eventoId, Long calendarioId, String calendario, String titulo,
        LocalDate data, LocalTime inicio, LocalTime fim, boolean diaInteiro) {
    public static CompromissoResponse from(Evento evento, Long usuarioId) {
        String titulo = evento.detalhesVisiveisPara(usuarioId) ? evento.getTitulo() : "Ocupado";
        return new CompromissoResponse(evento.getId(), evento.getCalendario().getId(),
                evento.getCalendario().getNome(), titulo, evento.getDataEvento(), evento.getHoraInicio(),
                evento.getHoraFim(), evento.isDiaInteiro());
    }
}
