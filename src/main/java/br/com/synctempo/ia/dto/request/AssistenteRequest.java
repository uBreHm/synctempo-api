package br.com.synctempo.ia.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AssistenteRequest(
        @Schema(example = "Quando estou livre amanhã à tarde por 1 hora?")
        @NotBlank @Size(max = 500) String mensagem,
        @Schema(description = "true para esquecer a conversa anterior antes de responder.", defaultValue = "false")
        Boolean novaConversa) {
}
