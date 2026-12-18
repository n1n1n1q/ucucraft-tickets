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
    /** Ticket type id from config.yml; tickets saved before types existed read as {@link #DEFAULT_TYPE}. */
    private String type;
    /** Where it was opened: {@code game} or {@code telegram}. */
    private String source;
    /** The owner's Telegram user id, for replies in Telegram; null when they have none. */
    private Long telegramChat;
    /** Telegram file ids of photos sent with the ticket. */
    private List<String> attachments = new ArrayList<>();

    public static final String DEFAULT_TYPE = "other";
    /** Owner id prefix of tickets from Telegram users with no linked Minecraft account. */
    public static final String GUEST_PREFIX = "telegram:";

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

    public String getType() {
        return type == null || type.isBlank() ? DEFAULT_TYPE : type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getSource() {
        return source == null ? "game" : source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public Long getTelegramChat() {
        return telegramChat;
    }

    public void setTelegramChat(Long telegramChat) {
        this.telegramChat = telegramChat;
    }

    public List<String> getAttachments() {
        if (attachments == null) {
            attachments = new ArrayList<>();
        }
        return attachments;
    }

    public boolean isOpen() {
        return status == TicketStatus.OPEN;
    }
}
