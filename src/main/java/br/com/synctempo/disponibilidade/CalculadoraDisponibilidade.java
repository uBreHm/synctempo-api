package br.com.synctempo.disponibilidade;

import br.com.synctempo.disponibilidade.dto.response.HorarioLivreResponse;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Cálculo determinístico de horários livres, sem acesso a banco nem a IA.
 *
 * <p>Regras: um evento de dia inteiro ocupa o dia todo; eventos que se sobrepõem são unidos;
 * dias passados são ignorados e, no dia de hoje, a busca começa no próximo múltiplo de 15 minutos;
 * sábado e domingo só entram se {@code incluirFimDeSemana} for verdadeiro.
 */
public final class CalculadoraDisponibilidade {
    static final int ARREDONDAMENTO_MINUTOS = 15;
    private static final int MINUTOS_NO_DIA = 24 * 60;

    /** Um período ocupado; {@code inicio} e {@code fim} são nulos quando {@code diaInteiro}. */
    public record Ocupacao(LocalDate data, LocalTime inicio, LocalTime fim, boolean diaInteiro) {
    }

    private CalculadoraDisponibilidade() {
    }

    public static List<HorarioLivreResponse> calcular(CriteriosDisponibilidade criterios, List<Ocupacao> ocupacoes,
            LocalDateTime agora) {
        Map<LocalDate, List<Ocupacao>> porDia = ocupacoes.stream()
                .collect(Collectors.groupingBy(Ocupacao::data));
        List<HorarioLivreResponse> livres = new ArrayList<>();
        for (LocalDate dia = criterios.inicio(); !dia.isAfter(criterios.fim()); dia = dia.plusDays(1)) {
            if (dia.isBefore(agora.toLocalDate())) continue;
            if (!criterios.incluirFimDeSemana() && fimDeSemana(dia)) continue;
            livres.addAll(livresNoDia(dia, criterios, porDia.getOrDefault(dia, List.of()), agora));
        }
        return livres;
    }

    private static List<HorarioLivreResponse> livresNoDia(LocalDate dia, CriteriosDisponibilidade criterios,
            List<Ocupacao> ocupacoes, LocalDateTime agora) {
        if (ocupacoes.stream().anyMatch(Ocupacao::diaInteiro)) return List.of();

        int inicioJanela = minutos(criterios.inicioDia());
        int fimJanela = minutos(criterios.fimDia());
        if (dia.equals(agora.toLocalDate())) {
            inicioJanela = Math.max(inicioJanela, proximoMultiplo(agora.toLocalTime()));
        }

        List<Ocupacao> ordenadas = ocupacoes.stream()
                .filter(ocupacao -> ocupacao.inicio() != null && ocupacao.fim() != null)
                .sorted(Comparator.comparing(Ocupacao::inicio))
                .toList();

        List<HorarioLivreResponse> livres = new ArrayList<>();
        int cursor = inicioJanela;
        for (Ocupacao ocupacao : ordenadas) {
            int inicio = minutos(ocupacao.inicio());
            int fim = minutos(ocupacao.fim());
            if (fim <= cursor) continue;
            if (inicio >= fimJanela) break;
            adicionarSeCouber(livres, dia, cursor, inicio, criterios.duracaoMinutos());
            cursor = Math.max(cursor, fim);
        }
        adicionarSeCouber(livres, dia, cursor, fimJanela, criterios.duracaoMinutos());
        return livres;
    }

    private static void adicionarSeCouber(List<HorarioLivreResponse> livres, LocalDate dia, int inicio, int fim,
            int duracao) {
        if (fim - inicio >= duracao) {
            livres.add(new HorarioLivreResponse(dia, hora(inicio), hora(fim)));
        }
    }

    private static boolean fimDeSemana(LocalDate dia) {
        return dia.getDayOfWeek() == DayOfWeek.SATURDAY || dia.getDayOfWeek() == DayOfWeek.SUNDAY;
    }

    private static int minutos(LocalTime hora) {
        return hora.getHour() * 60 + hora.getMinute();
    }

    /** Próximo múltiplo de 15 min a partir de agora; passa do fim do dia quando já não sobra horário. */
    private static int proximoMultiplo(LocalTime agora) {
        int minutosAgora = (agora.toSecondOfDay() + 59) / 60;
        int arredondado = (minutosAgora + ARREDONDAMENTO_MINUTOS - 1) / ARREDONDAMENTO_MINUTOS * ARREDONDAMENTO_MINUTOS;
        return Math.min(arredondado, MINUTOS_NO_DIA);
    }

    private static LocalTime hora(int minutos) {
        return LocalTime.of(minutos / 60, minutos % 60);
    }
}
