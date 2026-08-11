package com.ucucraft.tickets.model;

import java.util.ArrayList;
import java.util.List;

public class Ticket {

    private int id;
    private String ownerUuid;
    private String ownerName;
    private String message;
    private TicketStatus status;
    private long createdAt;
    private long closedAt;
    private String closedBy;
    private String assignee;
    private List<Comment> comments = new ArrayList<>();

    public Ticket() {
    }

    public Ticket(int id, String ownerUuid, String ownerName, String message, long createdAt) {
        this.id = id;
        this.ownerUuid = ownerUuid;
        this.ownerName = ownerName;
        this.message = message;
        this.status = TicketStatus.OPEN;
        this.createdAt = createdAt;
    }

    public int getId() {
        return id;
    }

    public String getOwnerUuid() {
        return ownerUuid;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public String getMessage() {
        return message;
    }

    public TicketStatus getStatus() {
        return status;
    }

    public void setStatus(TicketStatus status) {
        this.status = status;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public long getClosedAt() {
        return closedAt;
    }

    public void setClosedAt(long closedAt) {
        this.closedAt = closedAt;
    }

    public String getClosedBy() {
        return closedBy;
    }

    public void setClosedBy(String closedBy) {
        this.closedBy = closedBy;
    }

    public String getAssignee() {
        return assignee;
    }

    public void setAssignee(String assignee) {
        this.assignee = assignee;
    }

    public List<Comment> getComments() {
        if (comments == null) {
            comments = new ArrayList<>();
        }
        return comments;
    }

    public boolean isOpen() {
        return status == TicketStatus.OPEN;
    }
}
