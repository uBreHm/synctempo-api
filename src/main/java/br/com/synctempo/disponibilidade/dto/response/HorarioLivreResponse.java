package br.com.synctempo.disponibilidade.dto.response;

import java.time.LocalDate;
import java.time.LocalTime;

/** Intervalo livre contínuo em um dia. */
public record HorarioLivreResponse(LocalDate data, LocalTime inicio, LocalTime fim) {
}
