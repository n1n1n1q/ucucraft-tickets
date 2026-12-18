package com.ucucraft.tickets.telegram;

import com.ucucraft.tickets.config.Messages;
import com.ucucraft.tickets.config.PluginConfig;
import com.ucucraft.tickets.manager.TicketListener;
import com.ucucraft.tickets.model.AuthorType;
import com.ucucraft.tickets.model.Comment;
import com.ucucraft.tickets.model.Ticket;
import com.ucucraft.tickets.model.TicketType;
import com.ucucraft.tickets.telegram.TelegramClient.Button;

import java.util.List;

/**
 * Sends ticket events to Telegram: to the staff chat (and forum topic) of the ticket's type, and
 * staff replies and closes to the owner's own Telegram when the ticket has one.
 */
public class TelegramNotifier implements TicketListener {

    private final PluginConfig config;
    private final Messages messages;
    private final TelegramClient client;
    private final TelegramBot bot;

    public TelegramNotifier(PluginConfig config, Messages messages, TelegramClient client, TelegramBot bot) {
        this.config = config;
        this.messages = messages;
        this.client = client;
        this.bot = bot;
    }

    /** Sends to the default staff chat. */
    public void send(String text) {
        client.sendMessageAsync(config.telegramChatId(), config.telegramPrefix() + text);
    }

    private void toStaff(Ticket ticket, String text, List<List<Button>> rows, String photo) {
        TicketType type = config.type(ticket.getType());
        String chat = config.staffChat(type);
        if (chat == null || chat.isBlank()) {
            return;
        }
        int topic = type == null ? 0 : type.topicId();
        client.send(chat, topic, config.telegramPrefix() + text, rows);
        if (photo != null) {
            client.sendPhoto(chat, topic, photo, "#" + ticket.getId(), List.of());
        }
    }

    private void toOwner(Ticket ticket, String text, List<List<Button>> rows, String photo) {
        if (ticket.getTelegramChat() == null || !config.telegramPlayers()) {
            return;
        }
        String chat = String.valueOf(ticket.getTelegramChat());
        client.send(chat, 0, config.telegramPrefix() + text, rows);
        if (photo != null) {
            client.sendPhoto(chat, 0, photo, "#" + ticket.getId(), List.of());
        }
    }

    @Override
    public void onTicketCreated(Ticket ticket) {
        if (!config.telegramNotifyNewTicket()) {
            return;
        }
        toStaff(ticket, messages.raw("tg-new-ticket",
                "id", String.valueOf(ticket.getId()),
                "type", bot.typeName(ticket.getType()),
                "owner", ticket.getOwnerName(),
                "source", messages.raw("source-" + ticket.getSource()),
                "message", ticket.getMessage()), bot.staffButtons(ticket), null);
        for (String photo : ticket.getAttachments()) {
            toStaff(ticket, messages.raw("tg-photo-of", "id", String.valueOf(ticket.getId())), List.of(), photo);
        }
    }

    @Override
    public void onTicketClosed(Ticket ticket, String closedBy) {
        if (config.telegramNotifyClosed()) {
            toStaff(ticket, messages.raw("tg-closed",
                    "id", String.valueOf(ticket.getId()), "type", bot.typeName(ticket.getType()), "by", closedBy),
                    bot.staffButtons(ticket), null);
        }
        if (!closedBy.equals(ticket.getOwnerName())) {
            toOwner(ticket, messages.raw("tg-p-closed-by-staff",
                    "id", String.valueOf(ticket.getId()), "type", bot.typeName(ticket.getType()), "by", closedBy),
                    bot.viewButtons(ticket), null);
        }
    }

    @Override
    public void onCommentAdded(Ticket ticket, Comment comment) {
        String id = String.valueOf(ticket.getId());
        String type = bot.typeName(ticket.getType());
        if (comment.getType() == AuthorType.PLAYER) {
            if (config.telegramNotifyComment()) {
                toStaff(ticket, messages.raw("tg-comment", "id", id, "type", type,
                        "author", comment.getAuthor(), "message", comment.getText()),
                        bot.staffButtons(ticket), comment.getAttachment());
            }
            return;
        }
        // Staff wrote: the owner hears it in Telegram, and staff chats hear what in-game staff said.
        toOwner(ticket, messages.raw("tg-p-staff-reply", "id", id, "type", type,
                "author", comment.getAuthor(), "message", comment.getText()),
                bot.viewButtons(ticket), comment.getAttachment());
        if (comment.getType() == AuthorType.ADMIN && config.telegramNotifyComment()) {
            toStaff(ticket, messages.raw("tg-comment", "id", id, "type", type,
                    "author", comment.getAuthor(), "message", comment.getText()), List.of(), null);
        }
    }
}
