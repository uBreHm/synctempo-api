package br.com.synctempo.disponibilidade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.synctempo.disponibilidade.dto.response.CompromissoResponse;
import br.com.synctempo.disponibilidade.dto.response.HorarioLivreResponse;
import br.com.synctempo.domain.entity.Calendario;
import br.com.synctempo.domain.entity.Evento;
import br.com.synctempo.domain.entity.Usuario;
import br.com.synctempo.domain.enums.Visibilidade;
import br.com.synctempo.domain.repository.EventoRepository;
import br.com.synctempo.domain.repository.MembroCalendarioRepository;
import br.com.synctempo.security.authorization.CalendarioAuthorizationService;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class DisponibilidadeServiceTest {
    private static final Long USUARIO = 7L;
    private static final LocalDate QUINTA = LocalDate.of(2026, 11, 26);

    private final EventoRepository eventos = mock(EventoRepository.class);
    private final MembroCalendarioRepository membros = mock(MembroCalendarioRepository.class);
    private final CalendarioAuthorizationService autorizacao = mock(CalendarioAuthorizationService.class);
    private final Clock relogio = Clock.fixed(QUINTA.minusDays(1).atTime(10, 0)
            .atZone(DisponibilidadeService.FUSO).toInstant(), DisponibilidadeService.FUSO);
    private final DisponibilidadeService service =
            new DisponibilidadeService(eventos, membros, autorizacao, relogio);

    @BeforeEach
    void setUp() {
        when(autorizacao.usuarioAtualId()).thenReturn(USUARIO);
        when(membros.findCalendarioIdsDoUsuario(USUARIO)).thenReturn(List.of(1L, 2L));
    }

    @Test
    void onlyQueriesCalendarsTheUserBelongsTo() {
        service.compromissos(QUINTA, QUINTA, List.of(2L, 99L));

        verify(eventos).findAllByCalendario_IdInAndDataEventoBetween(eq(List.of(2L)), eq(QUINTA), eq(QUINTA),
                any(Sort.class));
    }

    @Test
    void foreignCalendarsAloneReturnNothingWithoutQuerying() {
        assertTrue(service.compromissos(QUINTA, QUINTA, List.of(99L)).isEmpty());

        verify(eventos, never()).findAllByCalendario_IdInAndDataEventoBetween(anyCollection(), any(), any(), any());
    }

    @Test
    void masksPrivateEventsCreatedByOthers() {
        Calendario calendario = calendario(1L, "Equipe");
        Evento alheio = evento(calendario, usuario(8L), "Consulta médica", Visibilidade.SOMENTE_OCUPADO);
        Evento proprio = evento(calendario, usuario(USUARIO), "Dentista", Visibilidade.SOMENTE_OCUPADO);
        when(eventos.findAllByCalendario_IdInAndDataEventoBetween(anyCollection(), any(), any(), any()))
                .thenReturn(List.of(alheio, proprio));

        List<String> titulos = service.compromissos(QUINTA, QUINTA, null).stream()
                .map(CompromissoResponse::titulo).toList();

        assertEquals(List.of("Ocupado", "Dentista"), titulos);
    }

    @Test
    void freeSlotsSubtractEventsFromAllCalendars() {
        Evento reuniao = evento(calendario(1L, "Equipe"), usuario(8L), "Reunião", Visibilidade.DETALHADA);
        when(eventos.findAllByCalendario_IdInAndDataEventoBetween(eq(List.of(1L, 2L)), eq(QUINTA), eq(QUINTA),
                any(Sort.class))).thenReturn(List.of(reuniao));
        var criterios = new CriteriosDisponibilidade(QUINTA, QUINTA, LocalTime.of(8, 0), LocalTime.of(18, 0),
                60, false);

        assertEquals(List.of(
                new HorarioLivreResponse(QUINTA, LocalTime.of(8, 0), LocalTime.of(10, 0)),
                new HorarioLivreResponse(QUINTA, LocalTime.of(11, 0), LocalTime.of(18, 0))),
                service.horariosLivres(criterios, null));
    }

    @Test
    void rejectsInvalidPeriodsAndCriteria() {
        assertBadRequest(() -> service.compromissos(QUINTA, QUINTA.plusDays(31), null));
        assertBadRequest(() -> service.compromissos(QUINTA, QUINTA.minusDays(1), null));
        assertBadRequest(() -> service.horariosLivres(new CriteriosDisponibilidade(QUINTA, QUINTA,
                LocalTime.of(18, 0), LocalTime.of(8, 0), 60, false), null));
        assertBadRequest(() -> service.horariosLivres(new CriteriosDisponibilidade(QUINTA, QUINTA,
                LocalTime.of(8, 0), LocalTime.of(18, 0), 0, false), null));
    }

    private static void assertBadRequest(Runnable chamada) {
        var erro = assertThrows(ResponseStatusException.class, chamada::run);
        assertEquals(HttpStatus.BAD_REQUEST, erro.getStatusCode());
    }

    private static Evento evento(Calendario calendario, Usuario criador, String titulo, Visibilidade visibilidade) {
        Evento evento = Evento.criar(calendario, criador);
        evento.atualizar(titulo, null, null, null, QUINTA, LocalTime.of(10, 0), LocalTime.of(11, 0), false,
                visibilidade, Set.of());
        return evento;
    }

    private static Usuario usuario(Long id) {
        Usuario usuario = mock(Usuario.class);
        when(usuario.getId()).thenReturn(id);
        return usuario;
    }

    private static Calendario calendario(Long id, String nome) {
        Calendario calendario = mock(Calendario.class);
        when(calendario.getId()).thenReturn(id);
        when(calendario.getNome()).thenReturn(nome);
        return calendario;
    }
}
