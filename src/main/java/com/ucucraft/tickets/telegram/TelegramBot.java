package com.ucucraft.tickets.telegram;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.ucucraft.tickets.config.Messages;
import com.ucucraft.tickets.config.PluginConfig;
import com.ucucraft.tickets.identity.Identity;
import com.ucucraft.tickets.manager.TicketManager;
import com.ucucraft.tickets.model.AuthorType;
import com.ucucraft.tickets.model.Comment;
import com.ucucraft.tickets.model.Ticket;
import com.ucucraft.tickets.model.TicketType;
import com.ucucraft.tickets.telegram.TelegramClient.Button;
import com.ucucraft.tickets.util.TimeFormat;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Long-polls Telegram on a daemon thread. Two audiences share the bot:
 * <ul>
 *   <li>Staff chats ({@code telegram.chat-id} and each type's own chat): commands, the Close and
 *       Reopen buttons under notifications, and replies to a bot message about a ticket, which
 *       become staff comments.</li>
 *   <li>Players, in a private chat: pick a ticket type, write it (a photo may come along), follow
 *       their tickets, reply and close. Auth's Telegram links say which Minecraft account they are.</li>
 * </ul>
 * Everything runs on the polling thread; {@link TicketManager} is thread-safe and the in-game
 * notifier hops to the main thread itself.
 */
public class TelegramBot {

    private static final Pattern TICKET_REF = Pattern.compile("#(\\d+)");
    private static final long DRAFT_MILLIS = 30 * 60_000L;
    private static final int LIST_LIMIT = 20;

    private enum Stage { ACCOUNT, TEXT, REPLY }

    /** What a player is in the middle of in their private chat. */
    private static final class Draft {
        Stage stage;
        String type;
        Identity.Account account;
        int ticket;
        long at = System.currentTimeMillis();
    }

    /** The parts of an incoming message the bot looks at. */
    private record Incoming(String chat, int topic, String chatType, long from, String fromName,
                            String text, String photo, String repliedTo) {
    }

    private final PluginConfig config;
    private final Messages messages;
    private final TicketManager tickets;
    private final TelegramClient client;
    private final Logger logger;
    private final Supplier<Identity> identity;
    private final Map<Long, Draft> drafts = new ConcurrentHashMap<>();

    private volatile boolean running;
    private Thread thread;
    private volatile long offset;

    public TelegramBot(PluginConfig config, Messages messages, TicketManager tickets,
                       TelegramClient client, Logger logger, Supplier<Identity> identity) {
        this.config = config;
        this.messages = messages;
        this.tickets = tickets;
        this.client = client;
        this.logger = logger;
        this.identity = identity;
    }

    public void start() {
        running = true;
        thread = new Thread(this::loop, "UcucraftTickets-Telegram");
        thread.setDaemon(true);
        thread.start();
    }

    public void stop() {
        running = false;
        if (thread != null) {
            thread.interrupt();
        }
        // Telegram counts updates as read only when asked for the next ones. Ask once more, so the
        // last batch is not delivered again after a restart and opens no ticket twice.
        long confirm = offset;
        if (confirm > 0) {
            Thread ack = new Thread(() -> {
                try {
                    client.getUpdates(confirm, 0);
                } catch (Exception ignored) {
                    // Offline: the batch may come again, which is all that can be done.
                }
            }, "UcucraftTickets-Telegram-ack");
            ack.setDaemon(true);
            ack.start();
            try {
                ack.join(3000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private void loop() {
        int failures = 0;
        boolean announced = false;
        while (running) {
            try {
                if (!announced) {
                    logger.info("Telegram bot @" + client.username() + " started.");
                    announced = true;
                }
                JsonArray updates = client.getUpdates(offset, config.telegramPollInterval());
                failures = 0;
                for (JsonElement element : updates) {
                    JsonObject update = element.getAsJsonObject();
                    offset = Math.max(offset, update.get("update_id").getAsLong() + 1);
                    try {
                        handleUpdate(update);
                    } catch (RuntimeException e) {
                        logger.warning("Skipped a Telegram update: " + e);
                    }
                }
            } catch (InterruptedException e) {
                return;
            } catch (Exception e) {
                if (!running) {
                    return;
                }
                failures++;
                if (failures == 1 || failures % 20 == 0) {
                    logger.warning("Telegram polling error (" + failures + "): " + e.getMessage());
                }
                try {
                    Thread.sleep(Math.min(60_000L, 2_000L * failures));
                } catch (InterruptedException ie) {
                    return;
                }
            }
        }
    }

    private void handleUpdate(JsonObject update) {
        if (update.has("callback_query")) {
            JsonObject q = update.getAsJsonObject("callback_query");
            if (!q.has("message") || !q.has("data")) {
                return;
            }
            JsonObject m = q.getAsJsonObject("message");
            JsonObject chat = m.getAsJsonObject("chat");
            String chatId = chat.get("id").getAsString();
            String data = q.get("data").getAsString();
            String callback = q.get("id").getAsString();
            long messageId = m.get("message_id").getAsLong();
            int topic = m.has("message_thread_id") ? m.get("message_thread_id").getAsInt() : 0;
            JsonObject from = q.getAsJsonObject("from");
            if (data.startsWith("s:") && config.staffChats().contains(chatId)) {
                staffButton(chatId, topic, name(from), callback, data.substring(2));
            } else if (data.startsWith("p:") && "private".equals(str(chat, "type")) && config.telegramPlayers()) {
                playerButton(chatId, from.get("id").getAsLong(), messageId, callback, data.substring(2));
            } else {
                client.answer(callback, null);
            }
            return;
        }
        if (!update.has("message")) {
            return;
        }
        JsonObject m = update.getAsJsonObject("message");
        JsonObject chat = m.getAsJsonObject("chat");
        JsonObject from = m.has("from") ? m.getAsJsonObject("from") : new JsonObject();
        String photo = null;
        if (m.has("photo")) {
            JsonArray sizes = m.getAsJsonArray("photo");
            photo = sizes.get(sizes.size() - 1).getAsJsonObject().get("file_id").getAsString();
        }
        String text = m.has("text") ? str(m, "text") : str(m, "caption");
        String replied = null;
        if (m.has("reply_to_message")) {
            JsonObject r = m.getAsJsonObject("reply_to_message");
            replied = r.has("text") ? str(r, "text") : str(r, "caption");
        }
        Incoming in = new Incoming(chat.get("id").getAsString(),
                m.has("message_thread_id") && m.has("is_topic_message") ? m.get("message_thread_id").getAsInt() : 0,
                str(chat, "type"), from.has("id") ? from.get("id").getAsLong() : 0, name(from),
                text == null ? "" : text.strip(), photo, replied);
        if (config.staffChats().contains(in.chat())) {
            staffMessage(in);
        } else if ("private".equals(in.chatType()) && config.telegramPlayers()) {
            playerMessage(in);
        }
    }

    // ------------------------------------------------------------------ staff

    private void staffMessage(Incoming in) {
        if (in.text().startsWith("/")) {
            staffCommand(in);
            return;
        }
        Integer id = reference(in.repliedTo());
        if (id == null || (in.text().isEmpty() && in.photo() == null)) {
            return;
        }
        String text = in.text().isEmpty() ? messages.raw("photo-only") : in.text();
        if (tickets.addComment(id, in.fromName(), AuthorType.TELEGRAM, text, in.photo()) != null) {
            reply(in, messages.raw("tg-reply-ok", "id", String.valueOf(id)));
        } else {
            reply(in, messages.raw("tg-not-found", "id", String.valueOf(id)));
        }
    }

    private void staffCommand(Incoming in) {
        String[] parts = in.text().split("\\s+", 3);
        String command = parts[0].toLowerCase();
        int at = command.indexOf('@');
        if (at > 0) {
            command = command.substring(0, at);
        }
        switch (command) {
            case "/start", "/help" -> reply(in, messages.raw("tg-help"));
            case "/types" -> reply(in, typeList());
            case "/list" -> staffList(in, parts.length > 1 ? parts[1] : null);
            case "/view" -> {
                Ticket t = ticket(in, parts);
                if (t != null) {
                    send(in.chat(), in.topic(), detail(t), staffButtons(t));
                }
            }
            case "/close" -> {
                Ticket t = ticket(in, parts);
                if (t != null) {
                    reply(in, messages.raw(tickets.closeTicket(t.getId(), in.fromName()) ? "tg-closed-ok" : "tg-already-closed",
                            "id", String.valueOf(t.getId())));
                }
            }
            case "/reopen" -> {
                Ticket t = ticket(in, parts);
                if (t != null) {
                    reply(in, messages.raw(tickets.reopenTicket(t.getId()) ? "tg-reopened-ok" : "tg-already-open",
                            "id", String.valueOf(t.getId())));
                }
            }
            case "/reply" -> {
                Ticket t = ticket(in, parts);
                if (t != null && parts.length >= 3) {
                    tickets.addComment(t.getId(), in.fromName(), AuthorType.TELEGRAM, parts[2]);
                    reply(in, messages.raw("tg-reply-ok", "id", String.valueOf(t.getId())));
                }
            }
            default -> { /* not ours */ }
        }
    }

    private void staffList(Incoming in, String typeFilter) {
        TicketType filter = typeFilter == null ? null : config.type(typeFilter);
        if (typeFilter != null && filter == null) {
            reply(in, typeList());
            return;
        }
        List<Ticket> open = tickets.getOpen().stream()
                .filter(t -> filter == null || t.getType().equals(filter.id())).toList();
        if (open.isEmpty()) {
            reply(in, messages.raw("tg-list-empty"));
            return;
        }
        StringBuilder sb = new StringBuilder();
        open.stream().limit(LIST_LIMIT).forEach(t -> sb.append(messages.raw("tg-list-entry",
                "id", String.valueOf(t.getId()), "type", typeName(t.getType()),
                "owner", t.getOwnerName(), "message", preview(t.getMessage()))).append('\n'));
        if (open.size() > LIST_LIMIT) {
            sb.append(messages.raw("tg-list-more", "count", String.valueOf(open.size() - LIST_LIMIT)));
        }
        reply(in, sb.toString().strip());
    }

    private void staffButton(String chat, int topic, String who, String callback, String data) {
        String[] parts = data.split(":", 2);
        Integer id = parts.length == 2 ? parseInt(parts[1]) : null;
        Ticket t = id == null ? null : tickets.get(id);
        if (t == null) {
            client.answer(callback, messages.raw("tg-not-found", "id", String.valueOf(id)));
            return;
        }
        switch (parts[0]) {
            case "close" -> {
                boolean done = tickets.closeTicket(id, who);
                client.answer(callback, messages.raw(done ? "tg-closed-ok" : "tg-already-closed", "id", String.valueOf(id)));
            }
            case "reopen" -> {
                boolean done = tickets.reopenTicket(id);
                client.answer(callback, messages.raw(done ? "tg-reopened-ok" : "tg-already-open", "id", String.valueOf(id)));
            }
            default -> client.answer(callback, null);
        }
    }

    /** Close or Reopen, for messages about a ticket in a staff chat. */
    public List<List<Button>> staffButtons(Ticket t) {
        return List.of(List.of(t.isOpen()
                ? new Button(messages.raw("tg-button-close"), "s:close:" + t.getId())
                : new Button(messages.raw("tg-button-reopen"), "s:reopen:" + t.getId())));
    }

    // ------------------------------------------------------------------ players

    private void playerMessage(Incoming in) {
        long user = in.from();
        String text = in.text();
        String command = text.startsWith("/") ? text.split("\\s+", 2)[0].toLowerCase() : "";
        switch (command) {
            case "/cancel" -> {
                drafts.remove(user);
                send(in.chat(), 0, messages.raw("tg-p-cancelled"), menu());
                return;
            }
            case "/start", "/help", "/menu" -> {
                drafts.remove(user);
                send(in.chat(), 0, messages.raw("tg-p-menu"), menu());
                return;
            }
            case "/new" -> {
                drafts.remove(user);
                chooseType(in.chat());
                return;
            }
            case "/tickets", "/mine" -> {
                mine(in.chat(), user);
                return;
            }
            default -> { }
        }
        Draft draft = drafts.get(user);
        if (draft != null && System.currentTimeMillis() - draft.at > DRAFT_MILLIS) {
            drafts.remove(user);
            draft = null;
        }
        // A reply to one of the bot's messages about a ticket is a comment on that ticket.
        Integer replyTo = reference(in.repliedTo());
        if (draft == null && replyTo != null && command.isEmpty()) {
            draft = new Draft();
            draft.stage = Stage.REPLY;
            draft.ticket = replyTo;
        }
        if (draft == null || draft.stage == Stage.ACCOUNT || (text.isEmpty() && in.photo() == null) || !command.isEmpty()) {
            send(in.chat(), 0, messages.raw("tg-p-menu"), menu());
            return;
        }
        if (text.length() > config.maxMessageLength()) {
            send(in.chat(), 0, messages.raw("tg-p-too-long", "max", String.valueOf(config.maxMessageLength())), List.of());
            return;
        }
        String body = text.isEmpty() ? messages.raw("photo-only") : text;
        if (draft.stage == Stage.TEXT) {
            create(in, draft, body);
            return;
        }
        drafts.remove(user);
        Ticket t = tickets.get(draft.ticket);
        if (t == null || !owns(user, t)) {
            send(in.chat(), 0, messages.raw("tg-p-not-yours"), menu());
            return;
        }
        if (!t.isOpen()) {
            tickets.reopenTicket(t.getId());
        }
        tickets.addComment(t.getId(), authorFor(in.fromName(), t), AuthorType.PLAYER, body, in.photo());
        send(in.chat(), 0, messages.raw("tg-p-reply-ok", "id", String.valueOf(t.getId())), viewButtons(tickets.get(t.getId())));
    }

    private void create(Incoming in, Draft draft, String body) {
        long user = in.from();
        String owner = draft.account != null ? draft.account.uuid().toString() : Ticket.GUEST_PREFIX + user;
        String ownerName = draft.account != null ? draft.account.name() : guestName(in.fromName());
        drafts.remove(user);
        int max = config.maxOpenPerUser();
        if (max > 0 && tickets.countOpenByOwner(owner) >= max) {
            send(in.chat(), 0, messages.raw("tg-p-max-open", "max", String.valueOf(max)), menu());
            return;
        }
        Ticket t = tickets.createTicket(owner, ownerName, body, draft.type, "telegram", user,
                in.photo() == null ? List.of() : List.of(in.photo()));
        send(in.chat(), 0, messages.raw("tg-p-created", "id", String.valueOf(t.getId()), "type", typeName(t.getType())),
                viewButtons(t));
    }

    private void playerButton(String chat, long user, long messageId, String callback, String data) {
        String[] parts = data.split(":", 2);
        String arg = parts.length > 1 ? parts[1] : "";
        client.answer(callback, null);
        switch (parts[0]) {
            case "new" -> {
                drafts.remove(user);
                chooseType(chat);
            }
            case "mine" -> mine(chat, user);
            case "type" -> {
                TicketType type = config.type(arg);
                if (type == null) {
                    chooseType(chat);
                    return;
                }
                client.clearButtons(chat, messageId);
                List<Identity.Account> accounts = identity.get().accountsOf(user);
                if (accounts.isEmpty() && !config.telegramGuests()) {
                    send(chat, 0, messages.raw(identity.get().available() ? "tg-p-not-linked" : "tg-p-no-guests"), List.of());
                    return;
                }
                Draft d = new Draft();
                d.type = type.id();
                drafts.put(user, d);
                if (accounts.size() > 1) {
                    d.stage = Stage.ACCOUNT;
                    List<List<Button>> rows = new ArrayList<>();
                    for (int i = 0; i < accounts.size(); i++) {
                        rows.add(List.of(new Button(accounts.get(i).name(), "p:acct:" + i)));
                    }
                    send(chat, 0, messages.raw("tg-p-choose-account"), rows);
                    return;
                }
                d.account = accounts.isEmpty() ? null : accounts.getFirst();
                askText(chat, d);
            }
            case "acct" -> {
                Draft d = drafts.get(user);
                Integer i = parseInt(arg);
                List<Identity.Account> accounts = identity.get().accountsOf(user);
                if (d == null || d.stage != Stage.ACCOUNT || i == null || i < 0 || i >= accounts.size()) {
                    send(chat, 0, messages.raw("tg-p-menu"), menu());
                    return;
                }
                client.clearButtons(chat, messageId);
                d.account = accounts.get(i);
                askText(chat, d);
            }
            case "view" -> {
                Ticket t = ownTicket(chat, user, arg);
                if (t != null) {
                    send(chat, 0, detail(t), viewButtons(t));
                }
            }
            case "reply" -> {
                Ticket t = ownTicket(chat, user, arg);
                if (t != null) {
                    Draft d = new Draft();
                    d.stage = Stage.REPLY;
                    d.ticket = t.getId();
                    drafts.put(user, d);
                    send(chat, 0, messages.raw("tg-p-reply-prompt", "id", String.valueOf(t.getId())), List.of());
                }
            }
            case "close" -> {
                Ticket t = ownTicket(chat, user, arg);
                if (t == null) {
                    return;
                }
                if (!config.allowUserClose()) {
                    send(chat, 0, messages.raw("tg-p-close-not-allowed"), List.of());
                    return;
                }
                client.clearButtons(chat, messageId);
                tickets.closeTicket(t.getId(), t.getOwnerName());
                send(chat, 0, messages.raw("tg-p-closed-ok", "id", String.valueOf(t.getId())), menu());
            }
            default -> send(chat, 0, messages.raw("tg-p-menu"), menu());
        }
    }

    private void askText(String chat, Draft d) {
        d.stage = Stage.TEXT;
        d.at = System.currentTimeMillis();
        String as = d.account == null ? messages.raw("tg-p-as-guest") : messages.raw("tg-p-as", "name", d.account.name());
        send(chat, 0, messages.raw("tg-p-write", "type", typeName(d.type), "hint", typeHint(d.type), "as", as), List.of());
    }

    private void chooseType(String chat) {
        List<List<Button>> rows = new ArrayList<>();
        for (TicketType t : config.types()) {
            rows.add(List.of(new Button(typeName(t.id()), "p:type:" + t.id())));
        }
        send(chat, 0, messages.raw("tg-p-choose-type"), rows);
    }

    private void mine(String chat, long user) {
        List<Ticket> mine = tickets.getByOwners(ownerIds(user)).stream()
                .sorted((a, b) -> Boolean.compare(b.isOpen(), a.isOpen())).limit(10).toList();
        if (mine.isEmpty()) {
            send(chat, 0, messages.raw("tg-p-mine-empty"), menu());
            return;
        }
        List<List<Button>> rows = new ArrayList<>();
        for (Ticket t : mine) {
            rows.add(List.of(new Button(messages.raw("tg-p-mine-entry", "id", String.valueOf(t.getId()),
                    "type", typeName(t.getType()), "status", status(t)), "p:view:" + t.getId())));
        }
        rows.add(List.of(new Button(messages.raw("tg-p-button-new"), "p:new")));
        send(chat, 0, messages.raw("tg-p-mine-header"), rows);
    }

    private List<List<Button>> menu() {
        return List.of(List.of(new Button(messages.raw("tg-p-button-new"), "p:new"),
                new Button(messages.raw("tg-p-button-mine"), "p:mine")));
    }

    /** Reply, plus Close on an open ticket, for the player's own chat. Replying reopens a closed ticket. */
    public List<List<Button>> viewButtons(Ticket t) {
        List<Button> row = new ArrayList<>();
        row.add(new Button(messages.raw("tg-p-button-reply"), "p:reply:" + t.getId()));
        if (t.isOpen() && config.allowUserClose()) {
            row.add(new Button(messages.raw("tg-p-button-close"), "p:close:" + t.getId()));
        }
        return List.of(row);
    }

    private Ticket ownTicket(String chat, long user, String idText) {
        Integer id = parseInt(idText);
        Ticket t = id == null ? null : tickets.get(id);
        if (t == null || !owns(user, t)) {
            send(chat, 0, messages.raw("tg-p-not-yours"), menu());
            return null;
        }
        return t;
    }

    private Set<String> ownerIds(long user) {
        Set<String> ids = new HashSet<>();
        ids.add(Ticket.GUEST_PREFIX + user);
        for (Identity.Account a : identity.get().accountsOf(user)) {
            ids.add(a.uuid().toString());
        }
        return ids;
    }

    private boolean owns(long user, Ticket t) {
        return (t.getTelegramChat() != null && t.getTelegramChat() == user) || ownerIds(user).contains(t.getOwnerUuid());
    }

    private String authorFor(String fromName, Ticket t) {
        return t.getOwnerUuid().startsWith(Ticket.GUEST_PREFIX) ? guestName(fromName) : t.getOwnerName();
    }

    private String guestName(String fromName) {
        return fromName == null || fromName.isBlank() ? messages.raw("tg-p-guest") : fromName;
    }

    // ------------------------------------------------------------------ shared text

    /** The full ticket as plain text: header, message and comments. */
    public String detail(Ticket t) {
        StringBuilder sb = new StringBuilder(messages.raw("tg-view",
                "id", String.valueOf(t.getId()), "type", typeName(t.getType()), "status", status(t),
                "owner", t.getOwnerName(), "date", TimeFormat.format(t.getCreatedAt()),
                "source", messages.raw("source-" + t.getSource()), "message", t.getMessage()));
        if (!t.getAttachments().isEmpty()) {
            sb.append('\n').append(messages.raw("tg-view-photos", "count", String.valueOf(t.getAttachments().size())));
        }
        for (Comment c : t.getComments()) {
            sb.append("\n\n").append(messages.raw("tg-view-comment", "author", c.getAuthor(),
                    "date", TimeFormat.format(c.getTimestamp()), "message", c.getText()));
        }
        return sb.toString();
    }

    public String typeName(String id) {
        String key = "type-" + id;
        String name = messages.raw(key);
        return name.equals(key) ? id : name;
    }

    public String typeHint(String id) {
        String key = "type-" + id + "-hint";
        String hint = messages.raw(key);
        return hint.equals(key) ? messages.raw("type-other-hint") : hint;
    }

    private String typeList() {
        StringBuilder sb = new StringBuilder(messages.raw("tg-types-header"));
        for (TicketType t : config.types()) {
            sb.append('\n').append(messages.raw("tg-types-entry", "id", t.id(), "type", typeName(t.id())));
        }
        return sb.toString();
    }

    private String status(Ticket t) {
        return messages.raw(t.isOpen() ? "tg-status-open" : "tg-status-closed");
    }

    private static String preview(String message) {
        return message.length() > 60 ? message.substring(0, 60) + "…" : message;
    }

    private void reply(Incoming in, String text) {
        send(in.chat(), in.topic(), text, List.of());
    }

    private void send(String chat, int topic, String text, List<List<Button>> rows) {
        client.send(chat, topic, config.telegramPrefix() + text, rows);
    }

    private Ticket ticket(Incoming in, String[] parts) {
        Integer id = parts.length > 1 ? parseInt(parts[1].replace("#", "")) : null;
        if (id == null) {
            reply(in, messages.raw("tg-help"));
            return null;
        }
        Ticket t = tickets.get(id);
        if (t == null) {
            reply(in, messages.raw("tg-not-found", "id", String.valueOf(id)));
        }
        return t;
    }

    /** The ticket a replied-to bot message is about: its first #number. */
    static Integer reference(String repliedTo) {
        if (repliedTo == null) {
            return null;
        }
        Matcher m = TICKET_REF.matcher(repliedTo);
        return m.find() ? parseInt(m.group(1)) : null;
    }

    private static Integer parseInt(String s) {
        try {
            return Integer.parseInt(s.strip());
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static String str(JsonObject o, String key) {
        return o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsString() : null;
    }

    private static String name(JsonObject from) {
        if (from.has("username")) {
            return "@" + from.get("username").getAsString();
        }
        return from.has("first_name") ? from.get("first_name").getAsString() : "Telegram";
    }
}
