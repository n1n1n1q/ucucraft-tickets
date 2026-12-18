package com.ucucraft.tickets.model;

public enum AuthorType {
    /** The ticket owner, in game or from their Telegram. */
    PLAYER,
    /** Staff in game or on the console. */
    ADMIN,
    /** Staff from a Telegram staff chat. */
    TELEGRAM,
    SYSTEM
}
