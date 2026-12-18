package com.ucucraft.tickets.model;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.configuration.ConfigurationSection;

/**
 * A kind of ticket from config.yml {@code types}. Its name and the hint shown when writing one come
 * from the language file ({@code type-<id>}, {@code type-<id>-hint}). Staff notifications go to its
 * own chat and forum topic when set, otherwise to {@code telegram.chat-id}.
 */
public record TicketType(String id, String chatId, int topicId) {

    public static List<TicketType> load(ConfigurationSection section) {
        List<TicketType> out = new ArrayList<>();
        if (section != null) {
            for (String id : section.getKeys(false)) {
                ConfigurationSection t = section.getConfigurationSection(id);
                out.add(new TicketType(id.toLowerCase(java.util.Locale.ROOT),
                        t == null ? "" : t.getString("chat-id", "").strip(),
                        t == null ? 0 : t.getInt("topic-id", 0)));
            }
        }
        if (out.stream().noneMatch(t -> t.id().equals(Ticket.DEFAULT_TYPE))) {
            out.add(new TicketType(Ticket.DEFAULT_TYPE, "", 0));
        }
        return out;
    }
}
