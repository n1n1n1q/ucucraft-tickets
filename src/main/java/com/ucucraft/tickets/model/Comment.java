package com.ucucraft.tickets.model;

public class Comment {

    private String author;
    private AuthorType type;
    private String text;
    private long timestamp;
    /** Telegram file id of a photo sent with the comment, or null. */
    private String attachment;

    public Comment() {
    }

    public Comment(String author, AuthorType type, String text, long timestamp) {
        this.author = author;
        this.type = type;
        this.text = text;
        this.timestamp = timestamp;
    }

    public String getAuthor() {
        return author;
    }

    public AuthorType getType() {
        return type;
    }

    public String getText() {
        return text;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public String getAttachment() {
        return attachment;
    }

    public void setAttachment(String attachment) {
        this.attachment = attachment;
    }
}
