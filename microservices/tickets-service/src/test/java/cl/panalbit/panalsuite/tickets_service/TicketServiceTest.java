package cl.panalbit.panalsuite.tickets_service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.panalbit.panalsuite.tickets_service.domain.Priority;
import cl.panalbit.panalsuite.tickets_service.domain.Role;
import cl.panalbit.panalsuite.tickets_service.domain.Status;
import cl.panalbit.panalsuite.tickets_service.dto.CommentRequest;
import cl.panalbit.panalsuite.tickets_service.dto.CreateTicketRequest;
import cl.panalbit.panalsuite.tickets_service.dto.TicketUpdate;
import cl.panalbit.panalsuite.tickets_service.exception.ApiException;
import cl.panalbit.panalsuite.tickets_service.model.HistoryEntry;
import cl.panalbit.panalsuite.tickets_service.model.Ticket;
import cl.panalbit.panalsuite.tickets_service.repository.CommentRepository;
import cl.panalbit.panalsuite.tickets_service.repository.HistoryRepository;
import cl.panalbit.panalsuite.tickets_service.repository.TicketRepository;
import cl.panalbit.panalsuite.tickets_service.security.CurrentUser;
import cl.panalbit.panalsuite.tickets_service.service.TicketService;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    @Mock private TicketRepository tickets;
    @Mock private CommentRepository comments;
    @Mock private HistoryRepository history;

    private TicketService service;

    private final CurrentUser requester = new CurrentUser("u4", "Pedro Díaz", Role.REQUESTER, "Tiendas");
    private final CurrentUser supervisor = new CurrentUser("u2", "Isidora Carreno", Role.SUPERVISOR, "Soporte TI");
    private final CurrentUser admin = new CurrentUser("u5", "Admin Demo", Role.ADMIN, "TI");
    private final CurrentUser management = new CurrentUser("u1", "Millarai Castro", Role.MANAGEMENT, "Gerencia");

    @BeforeEach
    void setUp() {
        service = new TicketService(tickets, comments, history);
    }

    private Ticket existingTicket() {
        Ticket t = new Ticket();
        t.setId("T-001");
        t.setStatus(Status.NEW);
        t.setRequesterId("u4");
        return t;
    }

    private CreateTicketRequest createRequest() {
        return new CreateTicketRequest("Mesa de ayuda", "Falla", Priority.HIGH, "Centro", null,
                "Soporte TI", "Sin red", null, null);
    }

    @Test
    void createUsesCallerAsRequesterAndGeneratesNextId() {
        Ticket last = new Ticket();
        last.setId("T-009");
        when(tickets.findTopByOrderByIdDesc()).thenReturn(Optional.of(last));
        when(tickets.save(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));

        Ticket created = service.create(createRequest(), requester);

        assertEquals("T-010", created.getId());
        assertEquals("u4", created.getRequesterId());
        assertEquals(Status.NEW, created.getStatus());
        verify(history).save(any(HistoryEntry.class));
    }

    @Test
    void createIsForbiddenForSupervisor() {
        ApiException e = assertThrows(ApiException.class, () -> service.create(createRequest(), supervisor));
        assertEquals(403, e.getStatus());
        verify(tickets, never()).save(any(Ticket.class));
    }

    @Test
    void requesterCannotChangeStatus() {
        ApiException e = assertThrows(ApiException.class,
                () -> service.update("T-001", new TicketUpdate(Status.RESOLVED, null, "u4"), requester));
        assertEquals(403, e.getStatus());
    }

    @Test
    void supervisorCanChangeStatusAndHistoryIsRecorded() {
        when(tickets.findById("T-001")).thenReturn(Optional.of(existingTicket()));
        when(tickets.save(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));

        Ticket updated = service.update("T-001", new TicketUpdate(Status.IN_PROGRESS, null, "u2"), supervisor);

        assertEquals(Status.IN_PROGRESS, updated.getStatus());
        verify(history).save(any(HistoryEntry.class));
    }

    @Test
    void updateOfMissingTicketReturns404() {
        when(tickets.findById("T-999")).thenReturn(Optional.empty());
        ApiException e = assertThrows(ApiException.class,
                () -> service.update("T-999", new TicketUpdate(Status.CLOSED, null, "u2"), supervisor));
        assertEquals(404, e.getStatus());
    }

    @Test
    void requesterListOnlyReturnsOwnTickets() {
        when(tickets.findByRequesterIdOrderByCreatedAtDescIdDesc("u4")).thenReturn(List.of(existingTicket()));
        assertEquals(1, service.list(requester).size());
        verify(tickets, never()).findAllByOrderByCreatedAtDescIdDesc();
    }

    @Test
    void supervisorListReturnsAllTickets() {
        when(tickets.findAllByOrderByCreatedAtDescIdDesc()).thenReturn(List.of(existingTicket(), new Ticket()));
        assertEquals(2, service.list(supervisor).size());
    }

    @Test
    void onlyAdminCanDeleteAndRelatedDataIsRemoved() {
        assertThrows(ApiException.class, () -> service.delete("T-001", supervisor));

        Ticket ticket = existingTicket();
        when(tickets.findById("T-001")).thenReturn(Optional.of(ticket));
        service.delete("T-001", admin);

        verify(comments).deleteByTicketId("T-001");
        verify(history).deleteByTicketId("T-001");
        verify(tickets).delete(ticket);
    }

    @Test
    void managementCannotComment() {
        ApiException e = assertThrows(ApiException.class,
                () -> service.addComment("T-001", new CommentRequest("x", "hola"), management));
        assertEquals(403, e.getStatus());
    }
}
