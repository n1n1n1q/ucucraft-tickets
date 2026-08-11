package com.ucucraft.tickets.listener;

import com.ucucraft.tickets.config.Messages;
import com.ucucraft.tickets.config.PluginConfig;
import com.ucucraft.tickets.manager.TicketManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.Plugin;

/** Alerts admins about open tickets shortly after they join. */
public class AdminJoinListener implements Listener {

    private final Plugin plugin;
    private final PluginConfig config;
    private final Messages messages;
    private final TicketManager tickets;

    public AdminJoinListener(Plugin plugin, PluginConfig config, Messages messages, TicketManager tickets) {
        this.plugin = plugin;
        this.config = config;
        this.messages = messages;
        this.tickets = tickets;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        if (!config.notifyAdminsOnJoin()) {
            return;
        }
        Player player = event.getPlayer();
        if (!player.hasPermission(config.permNotify())) {
            return;
        }
        // Delay so the alert lands after the vanilla join spam.
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline()) {
                return;
            }
            int count = tickets.getOpen().size();
            if (count > 0) {
                Component msg = messages.get("join-open-tickets", "count", String.valueOf(count))
                        .clickEvent(ClickEvent.runCommand("/ticket open"));
                player.sendMessage(msg);
            }
        }, 40L);
    }
}
