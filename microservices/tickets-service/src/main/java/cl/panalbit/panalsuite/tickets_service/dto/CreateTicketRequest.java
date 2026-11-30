package cl.panalbit.panalsuite.tickets_service.dto;

import cl.panalbit.panalsuite.tickets_service.domain.Priority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** The requester is taken from the session token, so requesterId sent by the client is ignored. */
public record CreateTicketRequest(
        @NotBlank String flowType,
        @NotBlank String category,
        @NotNull Priority priority,
        @NotBlank String branch,
        String requesterId,
        @NotBlank String resolverTeam,
        @NotBlank @Size(max = 500) String description,
        Double latitude,
        Double longitude
) {
}
