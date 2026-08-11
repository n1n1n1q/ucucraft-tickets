package com.ucucraft.tickets.storage;

import com.ucucraft.tickets.model.Ticket;

import java.util.ArrayList;
import java.util.List;

/** Serialized container for the whole ticket store. */
public class TicketData {
    public int nextId = 1;
    public List<Ticket> tickets = new ArrayList<>();
}
