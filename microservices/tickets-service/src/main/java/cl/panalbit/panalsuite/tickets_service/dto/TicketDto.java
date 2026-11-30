package cl.panalbit.panalsuite.tickets_service.dto;

import cl.panalbit.panalsuite.tickets_service.domain.Priority;
import cl.panalbit.panalsuite.tickets_service.domain.Status;
import cl.panalbit.panalsuite.tickets_service.model.Ticket;
import java.util.List;

public record TicketDto(
        String id,
        String flowType,
        String category,
        Priority priority,
        Status status,
        String createdAt,
        String updatedAt,
        String branch,
        String requesterId,
        String resolverTeam,
        String assigneeId,
        String description,
        Double latitude,
        Double longitude,
        List<String> attachments
) {
    public static TicketDto from(Ticket t) {
        return new TicketDto(t.getId(), t.getFlowType(), t.getCategory(), t.getPriority(), t.getStatus(),
                t.getCreatedAt(), t.getUpdatedAt(), t.getBranch(), t.getRequesterId(), t.getResolverTeam(),
                t.getAssigneeId(), t.getDescription(), t.getLatitude(), t.getLongitude(), List.of());
    }
}
