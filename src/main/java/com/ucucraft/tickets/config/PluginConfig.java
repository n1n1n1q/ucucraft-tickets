package com.ucucraft.tickets.config;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.Plugin;

/** Typed, read-only view over config.yml. Reads live so it survives reloads. */
public class PluginConfig {

    private final Plugin plugin;

    public PluginConfig(Plugin plugin) {
        this.plugin = plugin;
    }

    private FileConfiguration cfg() {
        return plugin.getConfig();
    }

    public String language() {
        return cfg().getString("language", "en");
    }


    public String permUse() {
        return cfg().getString("permissions.use", "ucucraft.tickets.use");
    }

    public String permAdmin() {
        return cfg().getString("permissions.admin", "ucucraft.tickets.admin");
    }

    public String permNotify() {
        return cfg().getString("permissions.notify", "ucucraft.tickets.notify");
    }

    public boolean notifyAdminsOnJoin() {
        return cfg().getBoolean("tickets.notify-admins-on-join", true);
    }

    public boolean allowUserClose() {
        return cfg().getBoolean("tickets.allow-user-close", true);
    }

    public int maxOpenPerUser() {
        return cfg().getInt("tickets.max-open-per-user", 5);
    }

    public boolean telegramEnabled() {
        return cfg().getBoolean("telegram.enabled", false);
    }

    public String telegramToken() {
        return cfg().getString("telegram.bot-token", "");
    }

    /** The default staff chat, or "" when unset (the shipped placeholder counts as unset). */
    public String telegramChatId() {
        String id = cfg().getString("telegram.chat-id", "").strip();
        return id.startsWith("PUT-") ? "" : id;
    }

    public int telegramPollInterval() {
        return Math.max(1, cfg().getInt("telegram.poll-interval", 3));
    }

    public String telegramPrefix() {
        return cfg().getString("telegram.prefix", "");
    }

    public String telegramApiUrl() {
        return cfg().getString("telegram.api-url", "https://api.telegram.org");
    }

    /** Players may open and follow tickets in a private chat with the bot. */
    public boolean telegramPlayers() {
        return cfg().getBoolean("telegram.players.enabled", true);
    }

    /** Telegram users with no linked Minecraft account may open tickets too (for example ban appeals). */
    public boolean telegramGuests() {
        return cfg().getBoolean("telegram.players.allow-guests", true);
    }

    /** Staff replies to in-game tickets also reach the owner's linked Telegram. */
    public boolean telegramNotifyLinked() {
        return cfg().getBoolean("telegram.players.notify-linked", true);
    }

    /** Ticket types in config order; "other" is always there. */
    public java.util.List<com.ucucraft.tickets.model.TicketType> types() {
        return com.ucucraft.tickets.model.TicketType.load(cfg().getConfigurationSection("types"));
    }

    /** The type with this id, or null. */
    public com.ucucraft.tickets.model.TicketType type(String id) {
        if (id == null) {
            return null;
        }
        for (var t : types()) {
            if (t.id().equalsIgnoreCase(id)) {
                return t;
            }
        }
        return null;
    }

    /** The staff chat for a type: its own chat-id, else telegram.chat-id. */
    public String staffChat(com.ucucraft.tickets.model.TicketType type) {
        return type != null && !type.chatId().isEmpty() ? type.chatId() : telegramChatId();
    }

    /** Every chat whose members count as staff: telegram.chat-id and each type's own chat. */
    public java.util.Set<String> staffChats() {
        var out = new java.util.LinkedHashSet<String>();
        if (!telegramChatId().isBlank()) {
            out.add(telegramChatId().strip());
        }
        for (var t : types()) {
            if (!t.chatId().isEmpty()) {
                out.add(t.chatId());
            }
        }
        return out;
    }

    public int maxMessageLength() {
        return Math.max(50, cfg().getInt("tickets.max-message-length", 2000));
    }

    public boolean telegramNotifyNewTicket() {
        return cfg().getBoolean("telegram.notify.new-ticket", true);
    }

    public boolean telegramNotifyClosed() {
        return cfg().getBoolean("telegram.notify.ticket-closed", true);
    }

    public boolean telegramNotifyComment() {
        return cfg().getBoolean("telegram.notify.new-comment", true);
    }
}
