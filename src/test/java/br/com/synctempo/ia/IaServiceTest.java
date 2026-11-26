package br.com.synctempo.ia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.synctempo.disponibilidade.DisponibilidadeService;
import br.com.synctempo.security.authorization.CalendarioAuthorizationService;
import dev.langchain4j.exception.RateLimitException;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class IaServiceTest {
    private final AssistenteAgenda assistente = mock(AssistenteAgenda.class);
    @SuppressWarnings("unchecked")
    private final ObjectProvider<AssistenteAgenda> provedor = mock(ObjectProvider.class);
    private final DisponibilidadeService disponibilidade = mock(DisponibilidadeService.class);
    private final CalendarioAuthorizationService autorizacao = mock(CalendarioAuthorizationService.class);
    private final IaService service = new IaService(provedor, disponibilidade, autorizacao, new ColetorHorarios());

    @BeforeEach
    void setUp() {
        when(autorizacao.usuarioAtualId()).thenReturn(7L);
        when(disponibilidade.agora()).thenReturn(LocalDateTime.of(2026, 11, 26, 13, 0));
    }

    @Test
    void prefixesCurrentDateSoTheModelCanResolveRelativeDays() {
        when(provedor.getIfAvailable()).thenReturn(assistente);
        when(assistente.conversar(anyLong(), anyString())).thenReturn("ok");

        service.conversar("  quando estou livre amanhã?  ", false);

        verify(assistente).conversar(eq(7L),
                eq("[Agora: quinta-feira, 26/11/2026 13:00, horário de Brasília]\nquando estou livre amanhã?"));
    }

    @Test
    void newConversationForgetsPreviousMessages() {
        when(provedor.getIfAvailable()).thenReturn(assistente);
        when(assistente.conversar(anyLong(), anyString())).thenReturn("ok");

        service.conversar("oi", true);

        verify(assistente).evictChatMemory(7L);
    }

    @Test
    void returns503WhenNotConfigured() {
        var erro = assertThrows(ResponseStatusException.class, () -> service.conversar("oi", false));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, erro.getStatusCode());
        assertEquals("Assistente de IA nao configurado", erro.getReason());
    }

    @Test
    void returns503WhenProviderQuotaIsExceeded() {
        when(provedor.getIfAvailable()).thenReturn(assistente);
        when(assistente.conversar(anyLong(), anyString())).thenThrow(new RateLimitException("quota"));

        var erro = assertThrows(ResponseStatusException.class, () -> service.conversar("oi", false));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, erro.getStatusCode());
        assertEquals("Limite de uso do provedor de IA excedido", erro.getReason());
    }
}
