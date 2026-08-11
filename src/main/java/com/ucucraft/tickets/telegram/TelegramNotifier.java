package com.ucucraft.tickets.telegram;

import com.ucucraft.tickets.config.Messages;
import com.ucucraft.tickets.config.PluginConfig;
import com.ucucraft.tickets.manager.TicketListener;
import com.ucucraft.tickets.model.AuthorType;
import com.ucucraft.tickets.model.Comment;
import com.ucucraft.tickets.model.Ticket;

/** Pushes ticket events to the configured Telegram chat. */
public class TelegramNotifier implements TicketListener {

    private final PluginConfig config;
    private final Messages messages;
    private final TelegramClient client;

    public TelegramNotifier(PluginConfig config, Messages messages, TelegramClient client) {
        this.config = config;
        this.messages = messages;
        this.client = client;
    }

    public void send(String text) {
        client.sendMessageAsync(config.telegramChatId(), config.telegramPrefix() + text);
    }

    @Override
    public void onTicketCreated(Ticket ticket) {
        if (config.telegramNotifyNewTicket()) {
            send(messages.raw("tg-new-ticket",
                    "id", String.valueOf(ticket.getId()),
                    "owner", ticket.getOwnerName(),
                    "message", ticket.getMessage()));
        }
    }

    @Override
    public void onTicketClosed(Ticket ticket, String closedBy) {
        if (config.telegramNotifyClosed()) {
            send(messages.raw("tg-closed",
                    "id", String.valueOf(ticket.getId()), "by", closedBy));
        }
    }

    @Override
    public void onCommentAdded(Ticket ticket, Comment comment) {
        // Avoid echoing comments that originated from Telegram itself.
        if (config.telegramNotifyComment() && comment.getType() != AuthorType.TELEGRAM) {
            send(messages.raw("tg-comment",
                    "id", String.valueOf(ticket.getId()),
                    "author", comment.getAuthor(),
                    "message", comment.getText()));
        }
    }
}
