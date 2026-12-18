package com.ucucraft.tickets;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.Gson;
import com.ucucraft.tickets.model.Ticket;
import com.ucucraft.tickets.model.TicketType;
import com.ucucraft.tickets.storage.TicketData;
import java.nio.file.Path;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class TypesTest {
    static final Path RES = Path.of("src/main/resources");

    @Test void shippedTypesHaveNamesAndHints() {
        var config = YamlConfiguration.loadConfiguration(RES.resolve("config.yml").toFile());
        var types = TicketType.load(config.getConfigurationSection("types"));
        assertEquals(java.util.List.of("bug", "country", "rules", "report", "appeal", "other"),
                types.stream().map(TicketType::id).toList());
        for (String lang : new String[] {"en", "uk"}) {
            var yaml = YamlConfiguration.loadConfiguration(RES.resolve("lang/" + lang + ".yml").toFile());
            for (TicketType t : types) {
                assertTrue(yaml.isString("type-" + t.id()), lang + " name of " + t.id());
                assertTrue(yaml.isString("type-" + t.id() + "-hint"), lang + " hint of " + t.id());
            }
        }
    }

    @Test void otherAlwaysExistsAndRoutingIsRead() {
        var yaml = new YamlConfiguration();
        yaml.set("types.appeal.chat-id", " -200 ");
        yaml.set("types.appeal.topic-id", 7);
        var types = TicketType.load(yaml.getConfigurationSection("types"));
        assertEquals(new TicketType("appeal", "-200", 7), types.getFirst());
        assertEquals(Ticket.DEFAULT_TYPE, types.getLast().id());
        assertEquals(1, TicketType.load(null).size());
    }

    @Test void ticketsSavedBeforeTypesReadAsOther() {
        String old = "{\"nextId\":2,\"tickets\":[{\"id\":1,\"ownerUuid\":\"u\",\"ownerName\":\"Steve\",\"message\":\"hi\",\"status\":\"OPEN\",\"createdAt\":1}]}";
        Ticket t = new Gson().fromJson(old, TicketData.class).tickets.getFirst();
        assertEquals("other", t.getType());
        assertEquals("game", t.getSource());
        assertNull(t.getTelegramChat());
        assertTrue(t.getAttachments().isEmpty());
    }
}
