package cl.panalbit.panalsuite.tickets_service.dto;

import cl.panalbit.panalsuite.tickets_service.domain.Status;

public record TicketUpdate(Status status, String assigneeId, String updatedBy) {
}
