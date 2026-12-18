package com.ucucraft.tickets.telegram;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ReferenceTest {
    @Test void replyFindsTheTicketNumber() {
        assertEquals(12, TelegramBot.reference("🎫 Ticket #12 (Bug) · @staff replied:\nhello #3"));
        assertNull(TelegramBot.reference("no number here"));
        assertNull(TelegramBot.reference(null));
    }
}
