package cl.panalbit.panalsuite.tickets_service.dto;

import cl.panalbit.panalsuite.tickets_service.model.HistoryEntry;

public record HistoryEntryDto(String id, String ticketId, String author, String action, String createdAt) {
    public static HistoryEntryDto from(HistoryEntry h) {
        return new HistoryEntryDto(h.getId(), h.getTicketId(), h.getAuthor(), h.getAction(), h.getCreatedAt());
    }
}
