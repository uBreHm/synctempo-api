package br.com.synctempo.disponibilidade;

import br.com.synctempo.api.OpenApiConfig;
import br.com.synctempo.api.dto.response.ApiError;
import br.com.synctempo.disponibilidade.dto.response.HorarioLivreResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/disponibilidade")
@Tag(name = "Disponibilidade")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
public class DisponibilidadeController {
    private final DisponibilidadeService service;

    public DisponibilidadeController(DisponibilidadeService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Buscar horários livres",
            description = "Considera os eventos de todos os calendários de que a conta participa "
                    + "(ou só dos informados). Eventos de dia inteiro ocupam o dia todo.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Intervalos livres em ordem cronológica.",
                    content = @Content(array = @ArraySchema(
                            schema = @Schema(implementation = HorarioLivreResponse.class)))),
            @ApiResponse(responseCode = "400", description = "Período, expediente ou duração inválidos; "
                    + "período máximo de 31 dias.",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "401", description = "Autenticação obrigatória.",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public List<HorarioLivreResponse> horariosLivres(
            @Parameter(description = "Primeiro dia (AAAA-MM-DD).", example = "2026-11-26")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @Parameter(description = "Último dia, inclusivo; padrão: o mesmo que início.")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim,
            @Parameter(description = "Duração mínima do intervalo, em minutos.",
                    schema = @Schema(minimum = "5", maximum = "1440", defaultValue = "60"))
            @RequestParam(defaultValue = "60") int duracaoMinutos,
            @Parameter(description = "Início do expediente (HH:mm).", schema = @Schema(defaultValue = "08:00"))
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime horaInicioDia,
            @Parameter(description = "Fim do expediente (HH:mm).", schema = @Schema(defaultValue = "18:00"))
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime horaFimDia,
            @Parameter(description = "Incluir sábado e domingo.")
            @RequestParam(defaultValue = "false") boolean incluirFimDeSemana,
            @Parameter(description = "Restringe a estes calendários; padrão: todos de que a conta participa.")
            @RequestParam(required = false) List<Long> calendarioIds) {
        var criterios = new CriteriosDisponibilidade(inicio, fim == null ? inicio : fim,
                horaInicioDia == null ? CriteriosDisponibilidade.INICIO_DIA_PADRAO : horaInicioDia,
                horaFimDia == null ? CriteriosDisponibilidade.FIM_DIA_PADRAO : horaFimDia,
                duracaoMinutos, incluirFimDeSemana);
        return service.horariosLivres(criterios, calendarioIds);
    }
}
