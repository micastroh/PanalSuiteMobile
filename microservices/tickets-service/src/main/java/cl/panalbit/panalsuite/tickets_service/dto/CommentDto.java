package cl.panalbit.panalsuite.tickets_service.dto;

import cl.panalbit.panalsuite.tickets_service.model.Comment;

public record CommentDto(String id, String ticketId, String author, String text, String createdAt) {
    public static CommentDto from(Comment c) {
        return new CommentDto(c.getId(), c.getTicketId(), c.getAuthor(), c.getText(), c.getCreatedAt());
    }
}
