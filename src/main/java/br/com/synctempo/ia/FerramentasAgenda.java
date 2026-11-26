package br.com.synctempo.ia;

import br.com.synctempo.disponibilidade.CriteriosDisponibilidade;
import br.com.synctempo.disponibilidade.DisponibilidadeService;
import br.com.synctempo.disponibilidade.dto.response.CompromissoResponse;
import br.com.synctempo.disponibilidade.dto.response.HorarioLivreResponse;
import br.com.synctempo.membro.dto.response.ParticipacaoResponse;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/**
 * Ferramentas que o modelo pode chamar. Todas só leem dados e rodam na thread da requisição,
 * então valem as mesmas permissões da API (usuário do JWT, só calendários de que participa).
 * O retorno é texto simples, que o modelo lê com facilidade.
 */
@Component
public class FerramentasAgenda {
    static final Locale PT_BR = Locale.forLanguageTag("pt-BR");
    static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("EEEE, dd/MM/yyyy", PT_BR);
    static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    private final DisponibilidadeService disponibilidade;
    private final ColetorHorarios coletor;

    public FerramentasAgenda(DisponibilidadeService disponibilidade, ColetorHorarios coletor) {
        this.disponibilidade = disponibilidade;
        this.coletor = coletor;
    }

    @Tool("Lista os calendários de que o usuário participa, com id, nome e papel.")
    public String listarMeusCalendarios() {
        return executar(() -> {
            List<ParticipacaoResponse> calendarios = disponibilidade.meusCalendarios();
            if (calendarios.isEmpty()) return "O usuário não participa de nenhum calendário.";
            return calendarios.stream()
                    .map(c -> "id=" + c.calendarioId() + " | " + c.nome() + " | papel " + c.papel())
                    .collect(Collectors.joining("\n"));
        });
    }

    @Tool("""
            Busca intervalos livres na agenda do usuário, considerando os eventos de todos os calendários \
            de que ele participa. Use sempre que o usuário perguntar quando está livre ou quando tem tempo \
            para algo. Período máximo: 31 dias.""")
    public String buscarHorariosLivres(
            @P("Primeiro dia da busca, no formato AAAA-MM-DD") String dataInicio,
            @P("Último dia da busca (inclusivo), no formato AAAA-MM-DD") String dataFim,
            @P(value = "Duração mínima em minutos; padrão 60", required = false) Integer duracaoMinutos,
            @P(value = "Início da janela em cada dia, HH:mm; padrão 08:00", required = false) String horaInicioDia,
            @P(value = "Fim da janela em cada dia, HH:mm; padrão 18:00", required = false) String horaFimDia,
            @P(value = "true para incluir sábado e domingo; padrão false", required = false)
            Boolean incluirFimDeSemana,
            @P(value = "Ids dos calendários a considerar; vazio para todos", required = false)
            List<Long> calendarioIds) {
        return executar(() -> {
            var criterios = new CriteriosDisponibilidade(
                    data(dataInicio), data(dataFim),
                    horaOuPadrao(horaInicioDia, CriteriosDisponibilidade.INICIO_DIA_PADRAO),
                    horaOuPadrao(horaFimDia, CriteriosDisponibilidade.FIM_DIA_PADRAO),
                    duracaoMinutos == null ? CriteriosDisponibilidade.DURACAO_PADRAO : duracaoMinutos,
                    Boolean.TRUE.equals(incluirFimDeSemana));
            List<HorarioLivreResponse> livres = disponibilidade.horariosLivres(criterios, calendarioIds);
            coletor.registrar(livres);
            return formatarLivres(livres);
        });
    }

    @Tool("Lista os compromissos (eventos) do usuário em um período de no máximo 31 dias.")
    public String listarCompromissos(
            @P("Primeiro dia, no formato AAAA-MM-DD") String dataInicio,
            @P("Último dia (inclusivo), no formato AAAA-MM-DD") String dataFim,
            @P(value = "Ids dos calendários a considerar; vazio para todos", required = false)
            List<Long> calendarioIds) {
        return executar(() -> formatarCompromissos(disponibilidade.compromissos(
                data(dataInicio), data(dataFim), calendarioIds)));
    }

    /** Erros de entrada voltam como texto para o modelo corrigir a chamada em vez de derrubar a conversa. */
    private String executar(Supplier<String> acao) {
        try {
            return acao.get();
        } catch (DateTimeException | IllegalArgumentException ex) {
            return "Erro: datas devem estar no formato AAAA-MM-DD e horas no formato HH:mm.";
        } catch (ResponseStatusException ex) {
            return "Erro: " + ex.getReason();
        }
    }

    private static LocalDate data(String valor) {
        if (valor == null || valor.isBlank()) throw new IllegalArgumentException("Data obrigatoria");
        return LocalDate.parse(valor.strip());
    }

    private static LocalTime horaOuPadrao(String valor, LocalTime padrao) {
        return valor == null || valor.isBlank() ? padrao : LocalTime.parse(valor.strip());
    }

    static String formatarLivres(List<HorarioLivreResponse> livres) {
        if (livres.isEmpty()) return "Nenhum horário livre encontrado com esses critérios.";
        Map<LocalDate, List<HorarioLivreResponse>> porDia = livres.stream()
                .collect(Collectors.groupingBy(HorarioLivreResponse::data, LinkedHashMap::new, Collectors.toList()));
        return porDia.entrySet().stream()
                .map(dia -> dia.getKey().format(DIA) + ": " + dia.getValue().stream()
                        .map(h -> h.inicio().format(HORA) + "–" + h.fim().format(HORA))
                        .collect(Collectors.joining(", ")))
                .collect(Collectors.joining("\n"));
    }

    static String formatarCompromissos(List<CompromissoResponse> compromissos) {
        if (compromissos.isEmpty()) return "Nenhum compromisso no período.";
        return compromissos.stream()
                .map(c -> c.data().format(DIA) + " | "
                        + (c.diaInteiro() ? "dia inteiro" : c.inicio().format(HORA) + "–" + c.fim().format(HORA))
                        + " | " + c.titulo() + " | calendário " + c.calendario())
                .collect(Collectors.joining("\n"));
    }
}
