package br.com.synctempo.ia;

import br.com.synctempo.disponibilidade.DisponibilidadeService;
import br.com.synctempo.ia.dto.response.AssistenteResponse;
import br.com.synctempo.security.authorization.CalendarioAuthorizationService;
import dev.langchain4j.exception.RateLimitException;
import java.time.format.DateTimeFormatter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class IaService {
    private static final Logger log = LoggerFactory.getLogger(IaService.class);
    private static final DateTimeFormatter AGORA =
            DateTimeFormatter.ofPattern("EEEE, dd/MM/yyyy HH:mm", FerramentasAgenda.PT_BR);

    private final ObjectProvider<AssistenteAgenda> assistente;
    private final DisponibilidadeService disponibilidade;
    private final CalendarioAuthorizationService autorizacao;
    private final ColetorHorarios coletor;

    public IaService(ObjectProvider<AssistenteAgenda> assistente, DisponibilidadeService disponibilidade,
            CalendarioAuthorizationService autorizacao, ColetorHorarios coletor) {
        this.assistente = assistente;
        this.disponibilidade = disponibilidade;
        this.autorizacao = autorizacao;
        this.coletor = coletor;
    }

    public AssistenteResponse conversar(String mensagem, boolean novaConversa) {
        AssistenteAgenda modelo = exigirAssistente();
        Long usuarioId = autorizacao.usuarioAtualId();
        if (novaConversa) modelo.evictChatMemory(usuarioId);
        // O modelo não sabe que dia é hoje; sem isto "amanhã" e "quinta" não têm como ser resolvidos.
        String comContexto = "[Agora: " + disponibilidade.agora().format(AGORA) + ", horário de Brasília]\n"
                + mensagem.strip();
        try {
            String resposta = modelo.conversar(usuarioId, comContexto);
            return new AssistenteResponse(resposta, coletor.horarios());
        } catch (RateLimitException ex) {
            log.warn("Provedor de IA recusou por limite de uso ou cota: {}", ex.getMessage());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Limite de uso do provedor de IA excedido");
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            log.warn("Falha ao consultar o provedor de IA", ex);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Assistente de IA indisponivel");
        }
    }

    public void limparConversa() {
        AssistenteAgenda modelo = exigirAssistente();
        modelo.evictChatMemory(autorizacao.usuarioAtualId());
    }

    private AssistenteAgenda exigirAssistente() {
        AssistenteAgenda modelo = assistente.getIfAvailable();
        if (modelo == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Assistente de IA nao configurado");
        }
        return modelo;
    }
}
