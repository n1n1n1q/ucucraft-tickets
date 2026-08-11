package com.ucucraft.tickets.manager;

import com.ucucraft.tickets.model.Comment;
import com.ucucraft.tickets.model.Ticket;

/** Observer for ticket lifecycle events. Implementations may be called off the main thread. */
public interface TicketListener {

    default void onTicketCreated(Ticket ticket) {
    }

    default void onTicketClosed(Ticket ticket, String closedBy) {
    }

    default void onTicketReopened(Ticket ticket) {
    }

    default void onCommentAdded(Ticket ticket, Comment comment) {
    }
}
