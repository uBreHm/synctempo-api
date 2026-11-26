package br.com.synctempo.ia.config;

import br.com.synctempo.ia.AssistenteAgenda;
import br.com.synctempo.ia.FerramentasAgenda;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.service.AiServices;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;

/**
 * Integração com o modelo de linguagem. Só é ativada quando {@code OPENAI_API_KEY} está definida;
 * sem ela a API sobe normalmente e o assistente responde 503.
 *
 * <p>Qualquer servidor compatível com a API da OpenAI funciona trocando {@code IA_BASE_URL} e
 * {@code IA_MODEL}, por exemplo o Ollama local ({@code http://localhost:11434/v1}).
 */
@Configuration
@ConditionalOnExpression("!'${app.ia.api-key:}'.isBlank()")
public class IaConfig {
    static final String PROMPT_SISTEMA = "prompts/assistente-agenda.txt";
    static final int MENSAGENS_EM_MEMORIA = 20;

    @Bean
    ChatModel chatModel(@Value("${app.ia.api-key}") String apiKey,
            @Value("${app.ia.base-url:https://api.openai.com/v1}") String baseUrl,
            @Value("${app.ia.model:gpt-4o-mini}") String modelo,
            @Value("${app.ia.log-requests:false}") boolean logRequests) {
        return OpenAiChatModel.builder()
                .apiKey(apiKey)
                .baseUrl(baseUrl)
                .modelName(modelo)
                .temperature(0.2)
                .timeout(Duration.ofSeconds(60))
                .maxRetries(1)
                .logRequests(logRequests)
                .logResponses(logRequests)
                .build();
    }

    @Bean
    AssistenteAgenda assistenteAgenda(ChatModel chatModel, FerramentasAgenda ferramentas) {
        return criarAssistente(chatModel, ferramentas);
    }

    /** Também usado nos testes, com um ChatModel falso. */
    public static AssistenteAgenda criarAssistente(ChatModel chatModel, Object ferramentas) {
        String promptSistema = lerPromptSistema();
        return AiServices.builder(AssistenteAgenda.class)
                .chatModel(chatModel)
                .tools(ferramentas)
                .systemMessageProvider(memoriaId -> promptSistema)
                .chatMemoryProvider(memoriaId -> MessageWindowChatMemory.withMaxMessages(MENSAGENS_EM_MEMORIA))
                .build();
    }

    private static String lerPromptSistema() {
        try {
            return new ClassPathResource(PROMPT_SISTEMA).getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new UncheckedIOException("Prompt do assistente nao encontrado: " + PROMPT_SISTEMA, ex);
        }
    }
}
