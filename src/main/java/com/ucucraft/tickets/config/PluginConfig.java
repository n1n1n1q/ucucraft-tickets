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

    public String chatPrefix() {
        return cfg().getString("prefix.chat", "");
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

    public String telegramChatId() {
        return cfg().getString("telegram.chat-id", "");
    }

    public int telegramPollInterval() {
        return Math.max(1, cfg().getInt("telegram.poll-interval", 3));
    }

    public String telegramPrefix() {
        return cfg().getString("telegram.prefix", "");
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
