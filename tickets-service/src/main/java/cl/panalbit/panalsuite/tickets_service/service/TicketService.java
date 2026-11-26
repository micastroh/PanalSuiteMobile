package cl.panalbit.panalsuite.tickets_service.service;

import cl.panalbit.panalsuite.tickets_service.domain.Permissions;
import cl.panalbit.panalsuite.tickets_service.domain.Role;
import cl.panalbit.panalsuite.tickets_service.domain.Status;
import cl.panalbit.panalsuite.tickets_service.dto.CommentRequest;
import cl.panalbit.panalsuite.tickets_service.dto.CreateTicketRequest;
import cl.panalbit.panalsuite.tickets_service.dto.TicketUpdate;
import cl.panalbit.panalsuite.tickets_service.exception.ApiException;
import cl.panalbit.panalsuite.tickets_service.model.Comment;
import cl.panalbit.panalsuite.tickets_service.model.HistoryEntry;
import cl.panalbit.panalsuite.tickets_service.model.Ticket;
import cl.panalbit.panalsuite.tickets_service.repository.CommentRepository;
import cl.panalbit.panalsuite.tickets_service.repository.HistoryRepository;
import cl.panalbit.panalsuite.tickets_service.repository.TicketRepository;
import cl.panalbit.panalsuite.tickets_service.security.CurrentUser;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class TicketService {

    private final TicketRepository tickets;
    private final CommentRepository comments;
    private final HistoryRepository history;

    public TicketService(TicketRepository tickets, CommentRepository comments, HistoryRepository history) {
        this.tickets = tickets;
        this.comments = comments;
        this.history = history;
    }

    /** Requesters only see their own tickets; every other role sees all of them. */
    @Transactional(readOnly = true)
    public List<Ticket> list(CurrentUser user) {
        if (user.role() == Role.REQUESTER) {
            return tickets.findByRequesterIdOrderByCreatedAtDescIdDesc(user.id());
        }
        return tickets.findAllByOrderByCreatedAtDescIdDesc();
    }

    @Transactional(readOnly = true)
    public Ticket get(String id) {
        return find(id);
    }

    public synchronized Ticket create(CreateTicketRequest body, CurrentUser user) {
        if (!Permissions.canCreate(user.role())) {
            throw new ApiException(403, "Sin permiso para crear solicitudes");
        }
        String now = now();
        Ticket ticket = new Ticket();
        ticket.setId(nextId());
        ticket.setFlowType(body.flowType());
        ticket.setCategory(body.category());
        ticket.setPriority(body.priority());
        ticket.setStatus(Status.NEW);
        ticket.setCreatedAt(now);
        ticket.setUpdatedAt(now);
        ticket.setBranch(body.branch());
        ticket.setRequesterId(user.id());
        ticket.setResolverTeam(body.resolverTeam());
        ticket.setDescription(body.description());
        ticket.setLatitude(body.latitude());
        ticket.setLongitude(body.longitude());
        Ticket saved = tickets.save(ticket);
        addHistory(saved.getId(), user.name(), "Solicitud creada", now);
        return saved;
    }

    public Ticket update(String id, TicketUpdate body, CurrentUser user) {
        if (body.status() != null && !Permissions.canResolve(user.role())) {
            throw new ApiException(403, "Sin permiso para cambiar el estado");
        }
        if (body.assigneeId() != null && !Permissions.canAssign(user.role())) {
            throw new ApiException(403, "Sin permiso para asignar");
        }
        Ticket ticket = find(id);
        String now = now();
        if (body.status() != null) {
            ticket.setStatus(body.status());
            addHistory(id, user.name(), "Estado cambiado a " + body.status(), now);
        }
        if (body.assigneeId() != null) {
            ticket.setAssigneeId(body.assigneeId());
            addHistory(id, user.name(), "Asignada a " + body.assigneeId(), now);
        }
        ticket.setUpdatedAt(now);
        return tickets.save(ticket);
    }

    public void delete(String id, CurrentUser user) {
        if (!Permissions.canDelete(user.role())) {
            throw new ApiException(403, "Sin permiso para eliminar solicitudes");
        }
        Ticket ticket = find(id);
        comments.deleteByTicketId(id);
        history.deleteByTicketId(id);
        tickets.delete(ticket);
    }

    @Transactional(readOnly = true)
    public List<Comment> commentsOf(String ticketId) {
        find(ticketId);
        return comments.findByTicketIdOrderByCreatedAtAsc(ticketId);
    }

    public Comment addComment(String ticketId, CommentRequest body, CurrentUser user) {
        if (!Permissions.canComment(user.role())) {
            throw new ApiException(403, "Sin permiso para comentar");
        }
        find(ticketId);
        Comment comment = new Comment(UUID.randomUUID().toString(), ticketId, user.name(), body.text(), now());
        return comments.save(comment);
    }

    @Transactional(readOnly = true)
    public List<HistoryEntry> historyOf(String ticketId) {
        find(ticketId);
        return history.findByTicketIdOrderByCreatedAtAsc(ticketId);
    }

    private Ticket find(String id) {
        return tickets.findById(id).orElseThrow(() -> new ApiException(404, "Solicitud no encontrada"));
    }

    private String nextId() {
        int next = tickets.findTopByOrderByIdDesc()
                .map(t -> Integer.parseInt(t.getId().substring(2)) + 1)
                .orElse(1);
        return String.format("T-%03d", next);
    }

    private void addHistory(String ticketId, String author, String action, String createdAt) {
        history.save(new HistoryEntry(UUID.randomUUID().toString(), ticketId, author, action, createdAt));
    }

    private String now() {
        return LocalDateTime.now().toString().substring(0, 16);
    }
}
