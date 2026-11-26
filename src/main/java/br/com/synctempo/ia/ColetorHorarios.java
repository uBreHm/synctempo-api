package br.com.synctempo.ia;

import br.com.synctempo.disponibilidade.dto.response.HorarioLivreResponse;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.RequestScope;

/**
 * Guarda, durante uma requisição, os horários livres que as ferramentas devolveram ao modelo,
 * para a API responder também com dados estruturados (que a tela transforma em botões).
 */
@Component
@RequestScope
public class ColetorHorarios {
    static final int MAXIMO = 10;

    private final Set<HorarioLivreResponse> horarios = new LinkedHashSet<>();

    public void registrar(List<HorarioLivreResponse> encontrados) {
        horarios.addAll(encontrados);
    }

    public List<HorarioLivreResponse> horarios() {
        return horarios.stream().limit(MAXIMO).toList();
    }
}
