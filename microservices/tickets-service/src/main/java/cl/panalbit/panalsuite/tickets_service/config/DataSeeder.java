package cl.panalbit.panalsuite.tickets_service.config;

import cl.panalbit.panalsuite.tickets_service.domain.Priority;
import cl.panalbit.panalsuite.tickets_service.domain.Status;
import cl.panalbit.panalsuite.tickets_service.model.Comment;
import cl.panalbit.panalsuite.tickets_service.model.HistoryEntry;
import cl.panalbit.panalsuite.tickets_service.model.Ticket;
import cl.panalbit.panalsuite.tickets_service.repository.CommentRepository;
import cl.panalbit.panalsuite.tickets_service.repository.HistoryRepository;
import cl.panalbit.panalsuite.tickets_service.repository.TicketRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/** Loads the demo tickets the first time the service starts. */
@Component
public class DataSeeder implements CommandLineRunner {

    private final TicketRepository tickets;
    private final CommentRepository comments;
    private final HistoryRepository history;

    public DataSeeder(TicketRepository tickets, CommentRepository comments, HistoryRepository history) {
        this.tickets = tickets;
        this.comments = comments;
        this.history = history;
    }

    @Override
    public void run(String... args) {
        if (tickets.count() > 0) {
            return;
        }
        Ticket first = ticket("T-001", "Mesa de ayuda", "Falla de infraestructura", Priority.HIGH, Status.ASSIGNED,
                "2026-10-01T09:00", "2026-10-01T09:30", "Farmacia Centro", "u1", "Soporte TI", "u2",
                "Caja 2 sin conexión a la red.", -33.4489, -70.6693);
        Ticket second = ticket("T-002", "Gastos", "Soporte interno", Priority.MEDIUM, Status.NEW,
                "2026-10-02T11:15", "2026-10-02T11:15", "Tienda Alameda", "u1", "Soporte TI", null,
                "Error al registrar una rendición.", null, null);
        tickets.save(first);
        tickets.save(second);

        comments.save(new Comment("c1", "T-001", "Isidora Carreno", "Revisando el router de la sucursal.", "2026-10-01T10:00"));

        history.save(new HistoryEntry("h1", "T-001", "Millarai Castro", "Solicitud creada", "2026-10-01T09:00"));
        history.save(new HistoryEntry("h2", "T-001", "Marta Vega", "Asignada a Isidora Carreno", "2026-10-01T09:30"));
        history.save(new HistoryEntry("h3", "T-002", "Millarai Castro", "Solicitud creada", "2026-10-02T11:15"));
    }

    private Ticket ticket(String id, String flowType, String category, Priority priority, Status status,
                          String createdAt, String updatedAt, String branch, String requesterId,
                          String resolverTeam, String assigneeId, String description,
                          Double latitude, Double longitude) {
        Ticket t = new Ticket();
        t.setId(id);
        t.setFlowType(flowType);
        t.setCategory(category);
        t.setPriority(priority);
        t.setStatus(status);
        t.setCreatedAt(createdAt);
        t.setUpdatedAt(updatedAt);
        t.setBranch(branch);
        t.setRequesterId(requesterId);
        t.setResolverTeam(resolverTeam);
        t.setAssigneeId(assigneeId);
        t.setDescription(description);
        t.setLatitude(latitude);
        t.setLongitude(longitude);
        return t;
    }
}
