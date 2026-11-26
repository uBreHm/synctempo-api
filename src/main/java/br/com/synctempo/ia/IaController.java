package br.com.synctempo.ia;

import br.com.synctempo.api.OpenApiConfig;
import br.com.synctempo.api.dto.response.ApiError;
import br.com.synctempo.ia.dto.request.AssistenteRequest;
import br.com.synctempo.ia.dto.response.AssistenteResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/ia/assistente")
@Tag(name = "Assistente de IA")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
public class IaController {
    private final IaService service;

    public IaController(IaService service) {
        this.service = service;
    }

    @PostMapping
    @Operation(summary = "Perguntar ao assistente de agenda",
            description = "Pergunta em linguagem natural sobre horários livres ou compromissos. "
                    + "A conversa é lembrada (últimas 20 mensagens) até ser limpa.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Resposta do assistente e horários livres encontrados.",
                    content = @Content(schema = @Schema(implementation = AssistenteResponse.class))),
            @ApiResponse(responseCode = "400", description = "Mensagem vazia ou com mais de 500 caracteres.",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "401", description = "Autenticação obrigatória.",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "503", description = "IA não configurada, indisponível ou sem cota.",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public AssistenteResponse conversar(@Valid @RequestBody AssistenteRequest request) {
        return service.conversar(request.mensagem(), Boolean.TRUE.equals(request.novaConversa()));
    }

    @DeleteMapping("/conversa")
    @Operation(summary = "Limpar a conversa com o assistente")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Conversa apagada."),
            @ApiResponse(responseCode = "401", description = "Autenticação obrigatória.",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "503", description = "IA não configurada.",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public ResponseEntity<Void> limparConversa() {
        service.limparConversa();
        return ResponseEntity.noContent().build();
    }
}
