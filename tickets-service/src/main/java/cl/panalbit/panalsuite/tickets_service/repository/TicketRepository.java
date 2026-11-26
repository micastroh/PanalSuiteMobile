package cl.panalbit.panalsuite.tickets_service.repository;

import cl.panalbit.panalsuite.tickets_service.model.Ticket;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TicketRepository extends JpaRepository<Ticket, String> {
    List<Ticket> findAllByOrderByCreatedAtDescIdDesc();

    List<Ticket> findByRequesterIdOrderByCreatedAtDescIdDesc(String requesterId);

    Optional<Ticket> findTopByOrderByIdDesc();
}
