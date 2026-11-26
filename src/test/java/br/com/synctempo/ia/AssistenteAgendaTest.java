package br.com.synctempo.ia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.synctempo.disponibilidade.CriteriosDisponibilidade;
import br.com.synctempo.disponibilidade.DisponibilidadeService;
import br.com.synctempo.disponibilidade.dto.response.HorarioLivreResponse;
import br.com.synctempo.ia.config.IaConfig;
import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.agent.tool.ToolSpecification;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.ToolExecutionResultMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/**
 * Exercita a integração com a LangChain4j sem chamar um provedor real: um ChatModel falso pede
 * uma chamada de ferramenta e depois responde com o resultado dela.
 */
class AssistenteAgendaTest {
    private static final LocalDate QUINTA = LocalDate.of(2026, 11, 26);

    private final DisponibilidadeService disponibilidade = mock(DisponibilidadeService.class);
    private final ColetorHorarios coletor = new ColetorHorarios();
    private final ModeloFalso modelo = new ModeloFalso();
    private final AssistenteAgenda assistente =
            IaConfig.criarAssistente(modelo, new FerramentasAgenda(disponibilidade, coletor));

    @Test
    void callsFreeSlotToolWithParsedArgumentsAndAnswersWithItsResult() {
        var livre = new HorarioLivreResponse(QUINTA, LocalTime.of(14, 0), LocalTime.of(18, 0));
        when(disponibilidade.horariosLivres(any(), isNull())).thenReturn(List.of(livre));

        String resposta = assistente.conversar(7L, "Quando estou livre quinta à tarde?");

        var criterios = ArgumentCaptor.forClass(CriteriosDisponibilidade.class);
        verify(disponibilidade).horariosLivres(criterios.capture(), isNull());
        assertEquals(new CriteriosDisponibilidade(QUINTA, QUINTA, LocalTime.of(13, 0), LocalTime.of(18, 0), 60,
                false), criterios.getValue());
        assertEquals("Livre: quinta-feira, 26/11/2026: 14:00–18:00", resposta);
        assertEquals(List.of(livre), coletor.horarios());

        ChatRequest primeira = modelo.requisicoes.getFirst();
        SystemMessage sistema = assertInstanceOf(SystemMessage.class, primeira.messages().getFirst());
        assertTrue(sistema.text().contains("assistente de agenda do SyncTempo"));
        assertEquals(Set.of("listarMeusCalendarios", "buscarHorariosLivres", "listarCompromissos"),
                primeira.toolSpecifications().stream().map(ToolSpecification::name).collect(Collectors.toSet()));
    }

    @Test
    void invalidToolArgumentsAreReportedBackToTheModel() {
        modelo.argumentos = "{\"dataInicio\":\"amanha\",\"dataFim\":\"2026-11-26\"}";

        String resposta = assistente.conversar(7L, "Quando estou livre amanhã?");

        assertTrue(resposta.contains("Erro: datas devem estar no formato AAAA-MM-DD"));
    }

    @Test
    void keepsSeparateMemoryPerUserUntilEvicted() {
        when(disponibilidade.horariosLivres(any(), any())).thenReturn(List.of());

        assistente.conversar(7L, "primeira");
        assistente.conversar(7L, "segunda");
        int mensagensComHistorico = modelo.requisicoes.getLast().messages().size();
        assistente.conversar(8L, "outro usuário");
        int mensagensOutroUsuario = modelo.requisicoes.getLast().messages().size();

        assertTrue(mensagensComHistorico > mensagensOutroUsuario);
        assertTrue(assistente.evictChatMemory(7L));
    }

    /** Pede buscarHorariosLivres na primeira chamada e devolve o resultado da ferramenta na segunda. */
    private static final class ModeloFalso implements ChatModel {
        final List<ChatRequest> requisicoes = new ArrayList<>();
        String argumentos = """
                {"dataInicio":"2026-11-26","dataFim":"2026-11-26","duracaoMinutos":60,"horaInicioDia":"13:00"}""";

        @Override
        public ChatResponse doChat(ChatRequest request) {
            requisicoes.add(request);
            ChatMessage ultima = request.messages().getLast();
            AiMessage resposta = ultima instanceof ToolExecutionResultMessage resultado
                    ? AiMessage.from("Livre: " + resultado.text())
                    : AiMessage.from(ToolExecutionRequest.builder()
                            .id("chamada-1").name("buscarHorariosLivres").arguments(argumentos).build());
            return ChatResponse.builder().aiMessage(resposta).build();
        }
    }
}
