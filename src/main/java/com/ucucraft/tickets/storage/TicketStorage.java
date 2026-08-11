package com.ucucraft.tickets.storage;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.bukkit.plugin.Plugin;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Loads and saves tickets as pretty-printed JSON in the plugin data folder. */
public class TicketStorage {

    private final Plugin plugin;
    private final Path file;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    public TicketStorage(Plugin plugin) {
        this.plugin = plugin;
        this.file = plugin.getDataFolder().toPath().resolve("tickets.json");
    }

    public TicketData load() {
        if (!Files.exists(file)) {
            return new TicketData();
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            TicketData data = gson.fromJson(reader, TicketData.class);
            return data != null ? data : new TicketData();
        } catch (IOException | RuntimeException e) {
            plugin.getLogger().severe("Failed to load tickets.json: " + e.getMessage());
            return new TicketData();
        }
    }

    public void save(TicketData data) {
        try {
            Files.createDirectories(file.getParent());
            try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                gson.toJson(data, writer);
            }
        } catch (IOException e) {
            plugin.getLogger().severe("Failed to save tickets.json: " + e.getMessage());
        }
    }
}
