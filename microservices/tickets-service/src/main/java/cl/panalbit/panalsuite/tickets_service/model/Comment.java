package cl.panalbit.panalsuite.tickets_service.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "comments")
public class Comment {

    @Id
    private String id;
    private String ticketId;
    private String author;

    @Column(length = 500)
    private String text;

    private String createdAt;

    protected Comment() {
    }

    public Comment(String id, String ticketId, String author, String text, String createdAt) {
        this.id = id;
        this.ticketId = ticketId;
        this.author = author;
        this.text = text;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public String getTicketId() { return ticketId; }
    public String getAuthor() { return author; }
    public String getText() { return text; }
    public String getCreatedAt() { return createdAt; }
}
