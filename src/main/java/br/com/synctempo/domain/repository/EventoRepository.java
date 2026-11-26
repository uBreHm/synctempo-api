package br.com.synctempo.domain.repository;

import br.com.synctempo.domain.entity.Evento;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EventoRepository extends JpaRepository<Evento, Long> {
    Page<Evento> findAllByCalendario_Id(Long calendarioId, Pageable pageable);

    Optional<Evento> findByIdAndCalendario_Id(Long id, Long calendarioId);

    /** Eventos de vários calendários num período (datas inclusivas); usa idx_evento_calendario_data. */
    @EntityGraph(attributePaths = {"calendario", "criadoPor"})
    List<Evento> findAllByCalendario_IdInAndDataEventoBetween(Collection<Long> calendarioIds,
            LocalDate inicio, LocalDate fim, Sort sort);
}
