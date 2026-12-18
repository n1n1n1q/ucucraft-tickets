package com.ucucraft.tickets;

import com.ucucraft.tickets.command.TicketCommand;
import com.ucucraft.tickets.config.Messages;
import com.ucucraft.tickets.config.PluginConfig;
import com.ucucraft.tickets.identity.Identity;
import com.ucucraft.tickets.listener.AdminJoinListener;
import com.ucucraft.tickets.manager.TicketManager;
import com.ucucraft.tickets.notify.InGameNotifier;
import com.ucucraft.tickets.storage.TicketStorage;
import com.ucucraft.tickets.telegram.TelegramBot;
import com.ucucraft.tickets.telegram.TelegramClient;
import com.ucucraft.tickets.telegram.TelegramNotifier;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Objects;

public final class TicketsPlugin extends JavaPlugin {

    private PluginConfig config;
    private Messages messages;
    private TicketManager ticketManager;

    private TelegramNotifier telegramNotifier;
    private TelegramBot telegramBot;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.config = new PluginConfig(this);
        this.messages = new Messages(this, config.language());

        this.ticketManager = new TicketManager(new TicketStorage(this));
        this.ticketManager.addListener(new InGameNotifier(this, config, messages));

        setupTelegram();

        TicketCommand command = new TicketCommand(this);
        Objects.requireNonNull(getCommand("ticket")).setExecutor(command);
        Objects.requireNonNull(getCommand("ticket")).setTabCompleter(command);

        getServer().getPluginManager().registerEvents(
                new AdminJoinListener(this, config, messages, ticketManager), this);

        getLogger().info("UCUCraft Tickets enabled.");
    }

    @Override
    public void onDisable() {
        teardownTelegram();
        if (ticketManager != null) {
            ticketManager.save();
        }
        getLogger().info("UCUCraft Tickets disabled.");
    }

    /** Re-reads config.yml and the language file, and restarts the Telegram bot. */
    public void reload() {
        reloadConfig();
        messages.reload(this, config.language());
        teardownTelegram();
        setupTelegram();
    }

    private void setupTelegram() {
        if (!config.telegramEnabled()) {
            return;
        }
        if (config.telegramToken().isBlank() || config.telegramToken().startsWith("PUT-")) {
            getLogger().warning("Telegram is enabled but bot-token is missing; skipping.");
            return;
        }
        if (config.staffChats().isEmpty()) {
            getLogger().warning("No telegram.chat-id is set: staff won't get ticket notifications in Telegram.");
        }
        TelegramClient client = new TelegramClient(config.telegramApiUrl(), config.telegramToken(), getLogger());
        this.telegramBot = new TelegramBot(config, messages, ticketManager, client, getLogger(), this::identity);
        this.telegramNotifier = new TelegramNotifier(config, messages, client, telegramBot);
        ticketManager.addListener(telegramNotifier);
        telegramBot.start();
    }

    private void teardownTelegram() {
        if (telegramBot != null) {
            telegramBot.stop();
            telegramBot = null;
        }
        if (telegramNotifier != null) {
            ticketManager.removeListener(telegramNotifier);
            telegramNotifier = null;
        }
    }

    public PluginConfig pluginConfig() {
        return config;
    }

    public Messages messages() {
        return messages;
    }

    public TicketManager ticketManager() {
        return ticketManager;
    }

    private volatile Identity identity;

    /**
     * Telegram links from UcucraftAuth when it is installed and enabled. Looked up lazily, so the
     * load order of the two plugins does not matter.
     */
    public Identity identity() {
        Identity current = identity;
        if (current == null || !current.available()) {
            current = getServer().getPluginManager().isPluginEnabled("UcucraftAuth")
                    ? com.ucucraft.tickets.identity.AuthIdentity.create() : Identity.NONE;
            identity = current;
        }
        return current;
    }
}
