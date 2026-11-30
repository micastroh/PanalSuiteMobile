package cl.panalbit.panalsuite.tickets_service.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "history_entries")
public class HistoryEntry {

    @Id
    private String id;
    private String ticketId;
    private String author;
    private String action;
    private String createdAt;

    protected HistoryEntry() {
    }

    public HistoryEntry(String id, String ticketId, String author, String action, String createdAt) {
        this.id = id;
        this.ticketId = ticketId;
        this.author = author;
        this.action = action;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public String getTicketId() { return ticketId; }
    public String getAuthor() { return author; }
    public String getAction() { return action; }
    public String getCreatedAt() { return createdAt; }
}
