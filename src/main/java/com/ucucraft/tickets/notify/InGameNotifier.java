package com.ucucraft.tickets.notify;

import com.ucucraft.tickets.config.Messages;
import com.ucucraft.tickets.config.PluginConfig;
import com.ucucraft.tickets.manager.TicketListener;
import com.ucucraft.tickets.model.AuthorType;
import com.ucucraft.tickets.model.Comment;
import com.ucucraft.tickets.model.Ticket;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.UUID;

/** Delivers ticket events to online players. All Bukkit access runs on the main thread. */
public class InGameNotifier implements TicketListener {

    private final Plugin plugin;
    private final PluginConfig config;
    private final Messages messages;

    public InGameNotifier(Plugin plugin, PluginConfig config, Messages messages) {
        this.plugin = plugin;
        this.config = config;
        this.messages = messages;
    }

    @Override
    public void onTicketCreated(Ticket ticket) {
        String typeKey = "type-" + ticket.getType();
        String type = messages.raw(typeKey).equals(typeKey) ? ticket.getType() : messages.raw(typeKey);
        Component msg = messages.get("notify-new-ticket",
                "id", String.valueOf(ticket.getId()),
                "type", type,
                "source", messages.raw("source-" + ticket.getSource()),
                "owner", ticket.getOwnerName(),
                "message", ticket.getMessage())
                .clickEvent(ClickEvent.runCommand("/ticket view " + ticket.getId()));
        sync(() -> notifyAdmins(msg));
    }

    @Override
    public void onTicketClosed(Ticket ticket, String closedBy) {
        Component msg = messages.get("notify-owner-closed",
                "id", String.valueOf(ticket.getId()), "by", closedBy);
        sync(() -> notifyOwner(ticket, msg));
    }

    @Override
    public void onCommentAdded(Ticket ticket, Comment comment) {
        if (comment.getType() == AuthorType.PLAYER) {
            // Owner replied -> tell staff.
            Component msg = messages.get("notify-admin-comment",
                    "id", String.valueOf(ticket.getId()),
                    "author", comment.getAuthor(),
                    "message", withPhoto(comment))
                    .clickEvent(ClickEvent.runCommand("/ticket view " + ticket.getId()));
            sync(() -> notifyAdmins(msg));
        } else {
            // Staff / Telegram replied -> tell the owner.
            Component msg = messages.get("notify-owner-reply",
                    "id", String.valueOf(ticket.getId()),
                    "author", comment.getAuthor(),
                    "message", withPhoto(comment))
                    .clickEvent(ClickEvent.runCommand("/ticket view " + ticket.getId()));
            sync(() -> notifyOwner(ticket, msg));
        }
    }

    private String withPhoto(Comment comment) {
        return comment.getAttachment() == null ? comment.getText() : comment.getText() + " " + messages.raw("photo-note");
    }

    private void notifyAdmins(Component message) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.hasPermission(config.permNotify())) {
                player.sendMessage(message);
            }
        }
    }

    private void notifyOwner(Ticket ticket, Component message) {
        if (ticket.getOwnerUuid().startsWith(Ticket.GUEST_PREFIX)) {
            return; // A Telegram guest has no Minecraft account to tell.
        }
        Player owner = Bukkit.getPlayer(UUID.fromString(ticket.getOwnerUuid()));
        if (owner != null && owner.isOnline()) {
            owner.sendMessage(message);
        }
    }

    private void sync(Runnable task) {
        if (Bukkit.isPrimaryThread()) {
            task.run();
        } else {
            Bukkit.getScheduler().runTask(plugin, task);
        }
    }
}
