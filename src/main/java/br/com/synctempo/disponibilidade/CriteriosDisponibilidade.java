package br.com.synctempo.disponibilidade;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * O que procurar: lacunas de pelo menos {@code duracaoMinutos} entre {@code inicioDia} e {@code fimDia},
 * em cada dia de {@code inicio} a {@code fim} (inclusivos).
 */
public record CriteriosDisponibilidade(LocalDate inicio, LocalDate fim, LocalTime inicioDia, LocalTime fimDia,
        int duracaoMinutos, boolean incluirFimDeSemana) {
    public static final LocalTime INICIO_DIA_PADRAO = LocalTime.of(8, 0);
    public static final LocalTime FIM_DIA_PADRAO = LocalTime.of(18, 0);
    public static final int DURACAO_PADRAO = 60;
}
