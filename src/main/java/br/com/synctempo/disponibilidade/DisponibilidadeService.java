package br.com.synctempo.disponibilidade;

import br.com.synctempo.disponibilidade.CalculadoraDisponibilidade.Ocupacao;
import br.com.synctempo.disponibilidade.dto.response.CompromissoResponse;
import br.com.synctempo.disponibilidade.dto.response.HorarioLivreResponse;
import br.com.synctempo.domain.entity.Evento;
import br.com.synctempo.domain.repository.EventoRepository;
import br.com.synctempo.domain.repository.MembroCalendarioRepository;
import br.com.synctempo.membro.dto.response.ParticipacaoResponse;
import br.com.synctempo.security.authorization.CalendarioAuthorizationService;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Consulta a agenda da conta autenticada: todos os calendários de que ela participa,
 * ou só os informados (calendários de que ela não participa são ignorados).
 */
@Service
public class DisponibilidadeService {
    /** Fuso usado pela aplicação (ver compose.yaml e spring.jackson.time-zone). */
    public static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
    static final int MAXIMO_DIAS = 31;
    private static final int MAXIMO_CALENDARIOS = 100;

    private final EventoRepository eventos;
    private final MembroCalendarioRepository membros;
    private final CalendarioAuthorizationService autorizacao;
    private final Clock relogio;

    @Autowired
    public DisponibilidadeService(EventoRepository eventos, MembroCalendarioRepository membros,
            CalendarioAuthorizationService autorizacao) {
        this(eventos, membros, autorizacao, Clock.system(FUSO));
    }

    DisponibilidadeService(EventoRepository eventos, MembroCalendarioRepository membros,
            CalendarioAuthorizationService autorizacao, Clock relogio) {
        this.eventos = eventos;
        this.membros = membros;
        this.autorizacao = autorizacao;
        this.relogio = relogio;
    }

    @Transactional(readOnly = true)
    public List<HorarioLivreResponse> horariosLivres(CriteriosDisponibilidade criterios,
            Collection<Long> calendarioIds) {
        validarPeriodo(criterios.inicio(), criterios.fim());
        if (!criterios.fimDia().isAfter(criterios.inicioDia())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "O fim do expediente deve ser depois do inicio");
        }
        if (criterios.duracaoMinutos() < 5 || criterios.duracaoMinutos() > 24 * 60) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Duracao deve ficar entre 5 e 1440 minutos");
        }
        List<Ocupacao> ocupacoes = buscarEventos(criterios.inicio(), criterios.fim(), calendarioIds).stream()
                .map(evento -> new Ocupacao(evento.getDataEvento(), evento.getHoraInicio(), evento.getHoraFim(),
                        evento.isDiaInteiro()))
                .toList();
        return CalculadoraDisponibilidade.calcular(criterios, ocupacoes, agora());
    }

    @Transactional(readOnly = true)
    public List<CompromissoResponse> compromissos(LocalDate inicio, LocalDate fim, Collection<Long> calendarioIds) {
        validarPeriodo(inicio, fim);
        Long usuarioId = autorizacao.usuarioAtualId();
        return buscarEventos(inicio, fim, calendarioIds).stream()
                .map(evento -> CompromissoResponse.from(evento, usuarioId))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ParticipacaoResponse> meusCalendarios() {
        return membros.findAllByUsuario_Id(autorizacao.usuarioAtualId(),
                        PageRequest.of(0, MAXIMO_CALENDARIOS, Sort.by("calendario.nome")))
                .map(ParticipacaoResponse::from)
                .getContent();
    }

    public LocalDateTime agora() {
        return LocalDateTime.now(relogio);
    }

    private List<Evento> buscarEventos(LocalDate inicio, LocalDate fim, Collection<Long> calendarioIds) {
        List<Long> permitidos = membros.findCalendarioIdsDoUsuario(autorizacao.usuarioAtualId());
        List<Long> consultados = calendarioIds == null || calendarioIds.isEmpty()
                ? permitidos
                : permitidos.stream().filter(calendarioIds::contains).toList();
        if (consultados.isEmpty()) return List.of();
        return eventos.findAllByCalendario_IdInAndDataEventoBetween(consultados, inicio, fim,
                Sort.by("dataEvento", "horaInicio"));
    }

    private void validarPeriodo(LocalDate inicio, LocalDate fim) {
        if (inicio == null || fim == null || fim.isBefore(inicio)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Periodo invalido");
        }
        if (ChronoUnit.DAYS.between(inicio, fim) >= MAXIMO_DIAS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Periodo deve ter no maximo " + MAXIMO_DIAS + " dias");
        }
    }
}
