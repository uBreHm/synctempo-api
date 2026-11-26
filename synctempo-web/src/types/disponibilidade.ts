import type { LocalDate, LocalTime } from './comum'

/** disponibilidade/dto/response/HorarioLivreResponse */
export interface HorarioLivreResponse {
  data: LocalDate
  inicio: LocalTime
  fim: LocalTime
}
