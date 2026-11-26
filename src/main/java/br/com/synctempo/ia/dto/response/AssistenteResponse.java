package br.com.synctempo.ia.dto.response;

import br.com.synctempo.disponibilidade.dto.response.HorarioLivreResponse;
import java.util.List;

/**
 * Resposta do assistente: o texto gerado pelo modelo e os horários livres que as ferramentas
 * encontraram nesta pergunta (no máximo 10), para a tela oferecer "criar evento neste horário".
 */
public record AssistenteResponse(String resposta, List<HorarioLivreResponse> horarios) {
}
