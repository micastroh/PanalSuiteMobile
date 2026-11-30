package cl.panalbit.panalsuite.tickets_service.repository;

import cl.panalbit.panalsuite.tickets_service.model.HistoryEntry;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HistoryRepository extends JpaRepository<HistoryEntry, String> {
    List<HistoryEntry> findByTicketIdOrderByCreatedAtAsc(String ticketId);

    void deleteByTicketId(String ticketId);
}
