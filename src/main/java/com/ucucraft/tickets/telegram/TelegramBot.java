package com.ucucraft.tickets.telegram;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.ucucraft.tickets.config.Messages;
import com.ucucraft.tickets.config.PluginConfig;
import com.ucucraft.tickets.manager.TicketManager;
import com.ucucraft.tickets.model.AuthorType;
import com.ucucraft.tickets.model.Ticket;
import com.ucucraft.tickets.util.TimeFormat;

import java.util.List;
import java.util.logging.Logger;

/**
 * Long-polls Telegram on a daemon thread and lets staff manage tickets remotely.
 * Only messages from the configured chat id are accepted.
 */
public class TelegramBot {

    private final PluginConfig config;
    private final Messages messages;
    private final TicketManager tickets;
    private final TelegramClient client;
    private final Logger logger;

    private volatile boolean running;
    private Thread thread;
    private long offset;

    public TelegramBot(PluginConfig config, Messages messages, TicketManager tickets,
                       TelegramClient client, Logger logger) {
        this.config = config;
        this.messages = messages;
        this.tickets = tickets;
        this.client = client;
        this.logger = logger;
    }

    public void start() {
        running = true;
        thread = new Thread(this::loop, "UcucraftTickets-Telegram");
        thread.setDaemon(true);
        thread.start();
        logger.info("Telegram bot started.");
    }

    public void stop() {
        running = false;
        if (thread != null) {
            thread.interrupt();
        }
    }

    private void loop() {
        while (running) {
            try {
                JsonArray updates = client.getUpdates(offset, config.telegramPollInterval());
                for (JsonElement element : updates) {
                    handleUpdate(element.getAsJsonObject());
                }
            } catch (Exception e) {
                if (running) {
                    logger.warning("Telegram polling error: " + e.getMessage());
                    sleep(5000);
                }
            }
        }
    }

    private void handleUpdate(JsonObject update) {
        offset = update.get("update_id").getAsLong() + 1;
        if (!update.has("message")) {
            return;
        }
        JsonObject message = update.getAsJsonObject("message");
        if (!message.has("text") || !message.has("chat")) {
            return;
        }
        String chatId = message.getAsJsonObject("chat").get("id").getAsString();
        if (!chatId.equals(config.telegramChatId())) {
            return; // Ignore anything outside the configured chat.
        }
        handleCommand(message.get("text").getAsString().trim(), senderName(message));
    }

    private String senderName(JsonObject message) {
        if (message.has("from")) {
            JsonObject from = message.getAsJsonObject("from");
            if (from.has("username")) {
                return "@" + from.get("username").getAsString();
            }
            if (from.has("first_name")) {
                return from.get("first_name").getAsString();
            }
        }
        return "Telegram";
    }

    private void handleCommand(String text, String sender) {
        String[] parts = text.split("\\s+", 3);
        String command = parts[0].toLowerCase();
        // Strip @BotName suffix Telegram adds in groups.
        int at = command.indexOf('@');
        if (at > 0) {
            command = command.substring(0, at);
        }

        switch (command) {
            case "/start", "/help" -> reply(messages.raw("tg-help"));
            case "/list" -> handleList();
            case "/view" -> handleView(parts);
            case "/close" -> handleClose(parts);
            case "/reopen" -> handleReopen(parts);
            case "/reply" -> handleReply(parts, sender);
            default -> { /* ignore non-commands */ }
        }
    }

    private void handleList() {
        List<Ticket> open = tickets.getOpen();
        if (open.isEmpty()) {
            reply(messages.raw("tg-list-empty"));
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (Ticket t : open) {
            sb.append("#").append(t.getId()).append(" ")
                    .append(t.getOwnerName()).append(": ")
                    .append(t.getMessage()).append('\n');
        }
        reply(sb.toString().trim());
    }

    private void handleView(String[] parts) {
        Integer id = parseId(parts);
        if (id == null) {
            return;
        }
        Ticket t = tickets.get(id);
        if (t == null) {
            reply(messages.raw("tg-not-found", "id", String.valueOf(id)));
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Ticket #").append(t.getId()).append(" [").append(t.getStatus()).append("]\n");
        sb.append("Owner: ").append(t.getOwnerName()).append('\n');
        sb.append("Created: ").append(TimeFormat.format(t.getCreatedAt())).append('\n');
        sb.append("Message: ").append(t.getMessage());
        if (!t.getComments().isEmpty()) {
            sb.append("\nComments:");
            t.getComments().forEach(c -> sb.append("\n - ").append(c.getAuthor())
                    .append(": ").append(c.getText()));
        }
        reply(sb.toString());
    }

    private void handleClose(String[] parts) {
        Integer id = parseId(parts);
        if (id == null) {
            return;
        }
        if (tickets.closeTicket(id, "Telegram")) {
            reply(messages.raw("tg-closed-ok", "id", String.valueOf(id)));
        } else {
            reply(messages.raw("tg-not-found", "id", String.valueOf(id)));
        }
    }

    private void handleReopen(String[] parts) {
        Integer id = parseId(parts);
        if (id == null) {
            return;
        }
        if (tickets.reopenTicket(id)) {
            reply(messages.raw("tg-reopened-ok", "id", String.valueOf(id)));
        } else {
            reply(messages.raw("tg-not-found", "id", String.valueOf(id)));
        }
    }

    private void handleReply(String[] parts, String sender) {
        Integer id = parseId(parts);
        if (id == null || parts.length < 3) {
            return;
        }
        if (tickets.addComment(id, sender, AuthorType.TELEGRAM, parts[2]) != null) {
            reply(messages.raw("tg-reply-ok", "id", String.valueOf(id)));
        } else {
            reply(messages.raw("tg-not-found", "id", String.valueOf(id)));
        }
    }

    private Integer parseId(String[] parts) {
        if (parts.length < 2) {
            return null;
        }
        try {
            return Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void reply(String text) {
        client.sendMessageAsync(config.telegramChatId(), config.telegramPrefix() + text);
    }

    private void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
