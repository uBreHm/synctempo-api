package br.com.synctempo.ia;

import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.memory.ChatMemoryAccess;

/**
 * Assistente de agenda (AI Service da LangChain4j), implementado em tempo de execução por
 * {@code AiServices} em {@link br.com.synctempo.ia.config.IaConfig}.
 * O prompt de sistema fica em {@code resources/prompts/assistente-agenda.txt} e as ferramentas
 * em {@link FerramentasAgenda}. A memória da conversa é separada por usuário.
 */
public interface AssistenteAgenda extends ChatMemoryAccess {
    String conversar(@MemoryId Long usuarioId, @UserMessage String mensagem);
}
