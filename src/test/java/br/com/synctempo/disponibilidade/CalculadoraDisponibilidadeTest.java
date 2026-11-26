package br.com.synctempo.disponibilidade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.synctempo.disponibilidade.CalculadoraDisponibilidade.Ocupacao;
import br.com.synctempo.disponibilidade.dto.response.HorarioLivreResponse;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class CalculadoraDisponibilidadeTest {
    // 2026-11-26 é uma quinta-feira; 2026-11-28 e 29 são sábado e domingo.
    private static final LocalDate QUINTA = LocalDate.of(2026, 11, 26);
    private static final LocalDate SEXTA = QUINTA.plusDays(1);
    private static final LocalDateTime ONTEM = QUINTA.minusDays(1).atTime(10, 0);

    @Test
    void mergesOverlappingEventsAndReturnsGaps() {
        var ocupacoes = List.of(
                evento(QUINTA, "09:00", "10:00"),
                evento(QUINTA, "09:30", "11:00"),
                evento(QUINTA, "14:00", "15:00"));

        var livres = CalculadoraDisponibilidade.calcular(criterios(QUINTA, QUINTA, 60), ocupacoes, ONTEM);

        assertEquals(List.of(
                livre(QUINTA, "08:00", "09:00"),
                livre(QUINTA, "11:00", "14:00"),
                livre(QUINTA, "15:00", "18:00")), livres);
    }

    @Test
    void ignoresGapsShorterThanDuration() {
        var ocupacoes = List.of(evento(QUINTA, "08:30", "12:00"), evento(QUINTA, "12:45", "18:00"));

        var livres = CalculadoraDisponibilidade.calcular(criterios(QUINTA, QUINTA, 60), ocupacoes, ONTEM);

        assertTrue(livres.isEmpty());
    }

    @Test
    void allDayEventBlocksTheWholeDay() {
        var ocupacoes = List.of(new Ocupacao(QUINTA, null, null, true));

        var livres = CalculadoraDisponibilidade.calcular(criterios(QUINTA, SEXTA, 60), ocupacoes, ONTEM);

        assertEquals(List.of(livre(SEXTA, "08:00", "18:00")), livres);
    }

    @Test
    void eventsOutsideTheWindowAreClipped() {
        var ocupacoes = List.of(evento(QUINTA, "07:00", "08:30"), evento(QUINTA, "17:30", "20:00"));

        var livres = CalculadoraDisponibilidade.calcular(criterios(QUINTA, QUINTA, 60), ocupacoes, ONTEM);

        assertEquals(List.of(livre(QUINTA, "08:30", "17:30")), livres);
    }

    @Test
    void todayStartsAtNextQuarterHourAndPastDaysAreSkipped() {
        LocalDateTime agora = QUINTA.atTime(13, 7, 30);

        var livres = CalculadoraDisponibilidade.calcular(
                criterios(QUINTA.minusDays(1), QUINTA, 30), List.of(), agora);

        assertEquals(List.of(livre(QUINTA, "13:15", "18:00")), livres);
    }

    @Test
    void lateNightLeavesNoTimeToday() {
        LocalDateTime agora = QUINTA.atTime(23, 55);
        var criterios = new CriteriosDisponibilidade(QUINTA, QUINTA, LocalTime.of(8, 0), LocalTime.of(23, 59),
                5, false);

        assertTrue(CalculadoraDisponibilidade.calcular(criterios, List.of(), agora).isEmpty());
    }

    @Test
    void weekendOnlyWhenRequested() {
        LocalDate sabado = LocalDate.of(2026, 11, 28);
        LocalDate domingo = sabado.plusDays(1);

        var semFimDeSemana = CalculadoraDisponibilidade.calcular(criterios(sabado, domingo, 60), List.of(), ONTEM);
        var comFimDeSemana = CalculadoraDisponibilidade.calcular(
                new CriteriosDisponibilidade(sabado, domingo, LocalTime.of(8, 0), LocalTime.of(18, 0), 60, true),
                List.of(), ONTEM);

        assertTrue(semFimDeSemana.isEmpty());
        assertEquals(2, comFimDeSemana.size());
    }

    private static CriteriosDisponibilidade criterios(LocalDate inicio, LocalDate fim, int duracao) {
        return new CriteriosDisponibilidade(inicio, fim, LocalTime.of(8, 0), LocalTime.of(18, 0), duracao, false);
    }

    private static Ocupacao evento(LocalDate dia, String inicio, String fim) {
        return new Ocupacao(dia, LocalTime.parse(inicio), LocalTime.parse(fim), false);
    }

    private static HorarioLivreResponse livre(LocalDate dia, String inicio, String fim) {
        return new HorarioLivreResponse(dia, LocalTime.parse(inicio), LocalTime.parse(fim));
    }
}
